"""Database access: one short-lived connection per call, always inside a READ ONLY transaction."""
import json
import threading
import time
from datetime import date, datetime, time as dtime, timedelta
from decimal import Decimal

import pymysql

from .config import Config

_rate_lock = threading.Lock()
_last_call = 0.0


def throttle(cfg: Config) -> None:
    """Crude rate limit: keep at least min_interval_s between two database calls."""
    global _last_call
    with _rate_lock:
        wait = _last_call + cfg.min_interval_s - time.monotonic()
        if wait > 0:
            time.sleep(wait)
        _last_call = time.monotonic()


def connect(cfg: Config):
    kwargs = dict(user=cfg.user, password=cfg.password, database=cfg.database, charset="utf8mb4",
                  connect_timeout=cfg.connect_timeout, read_timeout=cfg.statement_timeout_s + 5,
                  write_timeout=cfg.statement_timeout_s + 5, autocommit=False, local_infile=False)
    if cfg.unix_socket:
        kwargs["unix_socket"] = cfg.unix_socket
    else:
        kwargs.update(host=cfg.host, port=cfg.port)
    conn = pymysql.connect(**kwargs)  # no CLIENT.MULTI_STATEMENTS flag: a second statement is a server error
    try:
        with conn.cursor() as cur:
            cur.execute("SET SESSION TRANSACTION READ ONLY")
            cur.execute("SET SESSION max_statement_time = %s", (cfg.statement_timeout_s,))
            cur.execute("SET SESSION sql_select_limit = %s", (cfg.max_rows + 1,))
    except Exception:
        conn.close()
        raise
    return conn


def _jsonable(value):
    if isinstance(value, (datetime, date, dtime)):
        return value.isoformat()
    if isinstance(value, (Decimal, timedelta)):
        return str(value)
    if isinstance(value, (bytes, bytearray, memoryview)):
        return f"<{len(bytes(value))} bytes>"
    if isinstance(value, (set, frozenset)):
        return sorted(value)
    return value


def run(cfg: Config, sql: str, params=None) -> dict:
    """Execute one statement read-only and return {columns, rows, row_count, truncated}."""
    throttle(cfg)
    conn = connect(cfg)
    try:
        with conn.cursor() as cur:
            cur.execute("START TRANSACTION READ ONLY")
            cur.execute(sql, params)
            columns = [d[0] for d in (cur.description or [])]
            fetched = cur.fetchmany(cfg.max_rows + 1)
        conn.rollback()
    finally:
        conn.close()
    truncated = len(fetched) > cfg.max_rows
    rows, size = [], 0
    for row in fetched[:cfg.max_rows]:
        item = [_jsonable(v) for v in row]
        size += len(json.dumps(item, default=str))
        if size > cfg.max_bytes:
            truncated = True
            break
        rows.append(item)
    return {"columns": columns, "rows": rows, "row_count": len(rows), "truncated": truncated}


def list_tables(cfg: Config) -> dict:
    result = run(cfg, "SELECT table_name, table_type, table_rows FROM information_schema.tables "
                      "WHERE table_schema = %s ORDER BY table_name", (cfg.database,))
    result["rows"] = [r for r in result["rows"] if str(r[0]).lower() not in cfg.denied_tables]
    result["row_count"] = len(result["rows"])
    return result


def describe_table(cfg: Config, table: str) -> dict:
    columns = run(cfg, "SELECT column_name, column_type, is_nullable, column_key, column_default, column_comment "
                       "FROM information_schema.columns WHERE table_schema = %s AND table_name = %s "
                       "ORDER BY ordinal_position", (cfg.database, table))
    columns["rows"] = [r for r in columns["rows"] if str(r[0]).lower() not in cfg.denied_columns]
    columns["row_count"] = len(columns["rows"])
    fks = run(cfg, "SELECT column_name, referenced_table_name, referenced_column_name, constraint_name "
                   "FROM information_schema.key_column_usage WHERE table_schema = %s AND table_name = %s "
                   "AND referenced_table_name IS NOT NULL", (cfg.database, table))
    fks["rows"] = [r for r in fks["rows"]
                   if str(r[0]).lower() not in cfg.denied_columns and str(r[1]).lower() not in cfg.denied_tables]
    fks["row_count"] = len(fks["rows"])
    return {"columns": columns, "foreign_keys": fks}
