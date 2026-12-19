import os

import pytest

from pcs_db_mcp import config as config_module

MINIMAL = '[connection]\ndatabase = "pcs"\nuser = "ro"\npassword = "secret"\n'


def write(tmp_path, text, mode):
    path = tmp_path / "config.toml"
    path.write_text(text)
    os.chmod(path, mode)
    return path


def test_loads_0600_file(tmp_path, monkeypatch):
    monkeypatch.setenv("PCS_DB_CONFIG", str(write(tmp_path, MINIMAL, 0o600)))
    cfg = config_module.load()
    assert cfg.database == "pcs" and cfg.max_rows == 500 and cfg.password == "secret"
    assert "secret" not in repr(cfg)


@pytest.mark.parametrize("mode", [0o640, 0o644, 0o660, 0o604])
def test_refuses_readable_by_others(tmp_path, monkeypatch, mode):
    monkeypatch.setenv("PCS_DB_CONFIG", str(write(tmp_path, MINIMAL, mode)))
    with pytest.raises(RuntimeError, match="chmod 600"):
        config_module.load()


def test_missing_file(tmp_path, monkeypatch):
    monkeypatch.setenv("PCS_DB_CONFIG", str(tmp_path / "nope.toml"))
    with pytest.raises(RuntimeError, match="not found"):
        config_module.load()


def test_missing_key(tmp_path, monkeypatch):
    monkeypatch.setenv("PCS_DB_CONFIG", str(write(tmp_path, '[connection]\ndatabase = "pcs"\n', 0o600)))
    with pytest.raises(RuntimeError, match="Missing config key"):
        config_module.load()


def test_limits_validated():
    base = {"connection": {"database": "pcs", "user": "u", "password": "p"}}
    with pytest.raises(RuntimeError):
        config_module.parse({**base, "limits": {"max_rows": 0}})
    with pytest.raises(RuntimeError):
        config_module.parse({**base, "limits": {"statement_timeout_s": 0}})
