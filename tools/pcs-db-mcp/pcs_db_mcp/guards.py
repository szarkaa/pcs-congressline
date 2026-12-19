"""SQL guard: decides whether a statement may be sent to the database at all.

This is defense in depth. The primary boundary is the read-only DB account; the guard exists to fail closed
early, to keep the agent away from denied tables/columns and to stop statements that are legal for a SELECT-only
account but still unwanted (file/lock/sleep functions, session variables, executable comments).

Policy: exactly one statement, a plain SELECT (or UNION/INTERSECT/EXCEPT of SELECTs), parsed with a real SQL
parser. Anything the parser cannot understand is rejected.
"""
import re

import sqlglot
from sqlglot import exp
from sqlglot.errors import SqlglotError

from .config import Config

SET_OPERATION = getattr(exp, "SetOperation", exp.Union)

# Functions that read files, take locks, sleep, or otherwise act on the server instead of just reading rows.
FORBIDDEN_FUNCTIONS = frozenset({
    "load_file", "sleep", "benchmark", "get_lock", "release_lock", "release_all_locks", "is_free_lock",
    "is_used_lock", "master_pos_wait", "sys_exec", "sys_eval", "last_insert_id", "nextval", "setval",
    "lastval", "load_extension", "master_gtid_wait", "wait_for_executed_gtid_set",
})

# Functions sqlglot does not model (parsed as Anonymous) that we still accept. Everything else Anonymous is rejected.
ALLOWED_ANONYMOUS = frozenset({
    "ifnull", "isnull", "found_rows", "curdate", "curtime", "datediff", "timestampdiff", "timestampadd",
    "date_add", "date_sub", "last_day", "dayofweek", "dayofmonth", "dayofyear", "weekday", "yearweek",
    "concat_ws", "group_concat", "char_length", "lpad", "rpad", "format", "elt", "field", "find_in_set",
    "regexp_substr", "regexp_replace", "regexp_instr", "truncate", "sign", "greatest", "least",
})

FORBIDDEN_NODES = tuple(
    getattr(exp, name) for name in
    ("Into", "Lock", "Command", "Set", "SetItem", "Parameter", "SessionParameter", "Kill", "Use", "Copy",
     "LoadData", "Transaction", "Commit", "Rollback", "Alter", "Create", "Drop", "Insert", "Update", "Delete",
     "Merge", "Grant", "Pragma")
    if hasattr(exp, name)
)

IDENTIFIER = re.compile(r"^[A-Za-z0-9_$]{1,64}$")
EXECUTABLE_COMMENT = re.compile(r"/\*\s*!|/\*\s*M!", re.IGNORECASE)


class RejectedQuery(Exception):
    """The statement violates the policy; the message is safe to show to the agent."""


def check_identifier(name: str, what: str = "identifier") -> str:
    if not isinstance(name, str) or not IDENTIFIER.match(name):
        raise RejectedQuery(f"Invalid {what}: only letters, digits, '_' and '$' (max 64 chars) are allowed")
    return name


def check_table_allowed(cfg: Config, table: str) -> None:
    if table.lower() in cfg.denied_tables:
        raise RejectedQuery(f"Table '{table}' is not accessible through this server")


def validate(cfg: Config, sql: str) -> str:
    """Return the statement if it is allowed, raise RejectedQuery otherwise."""
    if not isinstance(sql, str) or not sql.strip():
        raise RejectedQuery("Empty statement")
    if "\x00" in sql:
        raise RejectedQuery("NUL characters are not allowed")
    if EXECUTABLE_COMMENT.search(sql):
        # MariaDB/MySQL execute the body of /*! ... */ and /*M! ... */, but a parser treats it as a comment.
        raise RejectedQuery("Executable comments (/*! ... */) are not allowed")
    try:
        statements = [s for s in sqlglot.parse(sql, read="mysql") if s is not None]
    except SqlglotError as ex:
        raise RejectedQuery(f"Could not parse the statement (rejected, fail closed): {str(ex)[:200]}") from ex
    if len(statements) != 1:
        raise RejectedQuery("Exactly one statement is allowed")
    tree = statements[0]
    if not isinstance(tree, (exp.Select, SET_OPERATION)):
        raise RejectedQuery("Only SELECT statements are allowed (use list_tables / describe_table for metadata)")

    nodes = list(tree.find_all(exp.Expression))
    for node in nodes:
        if isinstance(node, FORBIDDEN_NODES):
            raise RejectedQuery(f"{type(node).__name__} is not allowed in a read-only query")
        if isinstance(node, exp.Select) and (node.args.get("into") or node.args.get("locks")):
            raise RejectedQuery("SELECT ... INTO and locking reads (FOR UPDATE / LOCK IN SHARE MODE) are not allowed")

    _check_functions(nodes)
    touched = _check_tables(cfg, tree, nodes)
    _check_columns(cfg, nodes, touched)
    return sql


def _check_functions(nodes) -> None:
    for node in nodes:
        if not isinstance(node, exp.Func):
            continue
        anonymous = isinstance(node, exp.Anonymous)
        name = (node.name if anonymous else node.sql_name()).lower()
        if name in FORBIDDEN_FUNCTIONS or type(node).__name__.lower() in FORBIDDEN_FUNCTIONS:
            raise RejectedQuery(f"Function {name.upper()}() is not allowed")
        if anonymous and name not in ALLOWED_ANONYMOUS:
            raise RejectedQuery(f"Function {name.upper()}() is not on the allowed list")


def _check_tables(cfg: Config, tree, nodes) -> set[str]:
    cte_names = {cte.alias_or_name.lower() for cte in tree.find_all(exp.CTE)}
    touched: set[str] = set()
    for node in nodes:
        if not isinstance(node, exp.Table):
            continue
        if not isinstance(node.this, exp.Identifier):
            raise RejectedQuery("Table functions are not allowed")
        if node.args.get("catalog"):
            raise RejectedQuery("Catalog-qualified table names are not allowed")
        name, db = node.name.lower(), node.db.lower()
        if db and db != cfg.database.lower():
            raise RejectedQuery(f"Only the '{cfg.database}' schema may be queried")
        if not db and name in cte_names:
            continue
        check_table_allowed(cfg, name)
        touched.add(name)
    return touched


def _check_columns(cfg: Config, nodes, touched: set[str]) -> None:
    for node in nodes:
        if isinstance(node, exp.Column) and node.name.lower() in cfg.denied_columns:
            raise RejectedQuery(f"Column '{node.name}' is not accessible through this server")
    if touched & cfg.denied_columns_tables:
        for node in nodes:
            if isinstance(node, exp.Star) and not isinstance(node.parent, exp.Count):
                raise RejectedQuery("SELECT * is not allowed on a table that has restricted columns; list the columns")
