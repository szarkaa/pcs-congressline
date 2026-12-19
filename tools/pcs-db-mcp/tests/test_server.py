import asyncio
import json

from pcs_db_mcp import audit, server


def test_tool_schemas_do_not_expose_cfg():
    tools = {t.name: t for t in asyncio.run(server.mcp.list_tools())}
    assert set(tools) == {"pcs_list_tables", "pcs_describe_table", "pcs_query"}
    for tool in tools.values():
        assert "cfg" not in tool.inputSchema.get("properties", {})
    assert set(tools["pcs_query"].inputSchema["properties"]) == {"sql"}


def test_rejected_query_is_audited_and_never_reaches_db(tmp_path, monkeypatch):
    log = tmp_path / "state" / "audit.jsonl"
    cfg_file = tmp_path / "config.toml"
    cfg_file.write_text(f'[connection]\ndatabase="pcs"\nuser="u"\npassword="p"\n[audit]\npath="{log}"\n')
    cfg_file.chmod(0o600)
    monkeypatch.setenv("PCS_DB_CONFIG", str(cfg_file))
    monkeypatch.setattr(server.db, "connect", lambda cfg: (_ for _ in ()).throw(AssertionError("DB touched")))

    out = server.pcs_query(sql="DROP TABLE congress")
    assert out.startswith("REJECTED")
    records = [json.loads(line) for line in log.read_text().splitlines()]
    assert [r["status"] for r in records] == ["start", "rejected"]
    assert oct(log.stat().st_mode & 0o777) == "0o600"


def test_unwritable_audit_log_blocks_the_call(tmp_path, monkeypatch):
    blocker = tmp_path / "file"
    blocker.write_text("x")  # a file where the audit directory should be
    cfg_file = tmp_path / "config.toml"
    cfg_file.write_text(f'[connection]\ndatabase="pcs"\nuser="u"\npassword="p"\n[audit]\npath="{blocker}/a.jsonl"\n')
    cfg_file.chmod(0o600)
    monkeypatch.setenv("PCS_DB_CONFIG", str(cfg_file))
    monkeypatch.setattr(server.db, "connect", lambda cfg: (_ for _ in ()).throw(AssertionError("DB touched")))
    assert server.pcs_query(sql="SELECT 1").startswith("ERROR")
