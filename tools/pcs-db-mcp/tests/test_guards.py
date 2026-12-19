import pytest

from pcs_db_mcp import config as config_module, guards
from pcs_db_mcp.guards import RejectedQuery, validate

CFG = config_module.parse({
    "connection": {"database": "pcs", "user": "ro", "password": "x"},
    "policy": {
        "denied_tables": ["jhi_user", "jhi_persistent_token"],
        "denied_columns": ["password_hash"],
        "denied_columns_tables": ["jhi_user"],
    },
})


@pytest.mark.parametrize("sql", [
    "SELECT 1",
    "SELECT * FROM registration LIMIT 10",
    "select id, name from congress where id = 3;",
    "SELECT COUNT(*) FROM registration",
    "SELECT r.id, c.name FROM registration r JOIN congress c ON c.id = r.congress_id WHERE r.id > 5",
    "SELECT a FROM (SELECT id AS a FROM congress) t",
    "WITH x AS (SELECT id FROM congress) SELECT * FROM x",
    "SELECT id FROM congress UNION SELECT id FROM hotel",
    "SELECT pcs.congress.id FROM pcs.congress",
    "SELECT IFNULL(name, '') FROM congress -- trailing comment",
])
def test_allowed(sql):
    assert validate(CFG, sql) == sql


@pytest.mark.parametrize("sql", [
    "",
    "   ",
    "INSERT INTO congress (name) VALUES ('x')",
    "UPDATE congress SET name = 'x'",
    "DELETE FROM congress",
    "DROP TABLE congress",
    "CREATE TABLE t (a int)",
    "TRUNCATE congress",
    "GRANT ALL ON *.* TO 'a'@'%'",
    "SET @a = 1",
    "SET SESSION TRANSACTION READ WRITE",
    "SHOW TABLES",
    "USE mysql",
    "CALL some_proc()",
    "SELECT 1; SELECT 2",
    "SELECT 1; DROP TABLE congress",
    "SELECT * FROM congress INTO OUTFILE '/tmp/x'",
    "SELECT * FROM congress INTO DUMPFILE '/tmp/x'",
    "SELECT id INTO @v FROM congress",
    "SELECT * FROM congress FOR UPDATE",
    "SELECT * FROM congress LOCK IN SHARE MODE",
    "SELECT LOAD_FILE('/etc/passwd')",
    "SELECT SLEEP(10)",
    "SELECT BENCHMARK(100000000, MD5('a'))",
    "SELECT GET_LOCK('a', 10)",
    "SELECT @@version",
    "SELECT @a := 1",
    "SELECT /*!50000 SLEEP(10) */ 1",
    "SELECT /*M!100000 SLEEP(10) */ 1",
    "SELECT unknown_function(1)",
    "SELECT * FROM information_schema.tables",
    "SELECT * FROM mysql.user",
    "SELECT * FROM other_db.congress",
    "SELECT * FROM jhi_user",
    "select * from `JHI_USER`",
    "SELECT * FROM pcs.jhi_persistent_token",
    "SELECT t.* FROM (SELECT login FROM jhi_user) t",
    "SELECT login, password_hash FROM congress",
    "SELECT a.password_hash FROM x a",
    "SELECT SELECT FROM",
])
def test_rejected(sql):
    with pytest.raises(RejectedQuery):
        validate(CFG, sql)


def test_star_on_restricted_table_is_rejected_even_via_subquery_alias():
    with pytest.raises(RejectedQuery):
        validate(CFG, "SELECT * FROM (SELECT * FROM jhi_user) u")


@pytest.mark.parametrize("name", ["registration", "jhi_user_authority", "a$b", "T1"])
def test_identifier_ok(name):
    assert guards.check_identifier(name) == name


@pytest.mark.parametrize("name", ["", "a b", "a;b", "a`b", "x" * 65, "pcs.congress", "a-b", None, 5])
def test_identifier_rejected(name):
    with pytest.raises(RejectedQuery):
        guards.check_identifier(name)


def test_denied_table_check():
    with pytest.raises(RejectedQuery):
        guards.check_table_allowed(CFG, "JHI_USER")
    guards.check_table_allowed(CFG, "congress")
