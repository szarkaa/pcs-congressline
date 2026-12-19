"""Configuration, read from a file on the host - never from tool arguments or the repository.

The file holds the DB password, so it must be readable by its owner only (0600).
"""
import os
import stat
import tomllib
from dataclasses import dataclass, field
from pathlib import Path

DEFAULT_PATH = "~/.config/pcs-db-mcp/config.toml"


@dataclass(frozen=True)
class Config:
    host: str = "127.0.0.1"
    port: int = 13306
    unix_socket: str | None = None
    database: str = "pcs"
    user: str = ""
    password: str = field(default="", repr=False)
    connect_timeout: int = 10
    max_rows: int = 500
    max_bytes: int = 1_000_000
    statement_timeout_s: float = 20
    min_interval_s: float = 0.5
    denied_tables: frozenset[str] = frozenset()
    denied_columns: frozenset[str] = frozenset()
    denied_columns_tables: frozenset[str] = frozenset()
    audit_path: Path = Path("~/.local/state/pcs-db-mcp/audit.jsonl")
    # streamable-HTTP transport only (see http_app.py)
    http_host: str = "127.0.0.1"
    http_port: int = 8765
    http_token: str = field(default="", repr=False)
    http_allowed_hosts: frozenset[str] = frozenset()  # extra Host header values, e.g. "host.docker.internal:8765"
    http_allow_non_loopback: bool = False


def _lower_set(values) -> frozenset[str]:
    return frozenset(str(v).lower() for v in values or [])


def parse(raw: dict) -> Config:
    c, lim, pol, aud, http = (raw.get(k) or {} for k in ("connection", "limits", "policy", "audit", "http"))
    cfg = Config(
        host=c.get("host", "127.0.0.1"),
        port=int(c.get("port", 13306)),
        unix_socket=c.get("unix_socket"),
        database=c["database"],
        user=c["user"],
        password=c["password"],
        connect_timeout=int(c.get("connect_timeout", 10)),
        max_rows=int(lim.get("max_rows", 500)),
        max_bytes=int(lim.get("max_bytes", 1_000_000)),
        statement_timeout_s=float(lim.get("statement_timeout_s", 20)),
        min_interval_s=float(lim.get("min_interval_s", 0.5)),
        denied_tables=_lower_set(pol.get("denied_tables")),
        denied_columns=_lower_set(pol.get("denied_columns")),
        denied_columns_tables=_lower_set(pol.get("denied_columns_tables")),
        audit_path=Path(aud.get("path", "~/.local/state/pcs-db-mcp/audit.jsonl")).expanduser(),
        http_host=http.get("host", "127.0.0.1"),
        http_port=int(http.get("port", 8765)),
        http_token=http.get("token", ""),
        http_allowed_hosts=_lower_set(http.get("allowed_hosts")),
        http_allow_non_loopback=bool(http.get("allow_non_loopback", False)),
    )
    if cfg.max_rows < 1 or cfg.max_rows > 10_000:
        raise RuntimeError("limits.max_rows must be between 1 and 10000")
    if cfg.statement_timeout_s <= 0:
        raise RuntimeError("limits.statement_timeout_s must be positive")
    return cfg


def load() -> Config:
    path = Path(os.environ.get("PCS_DB_CONFIG") or DEFAULT_PATH).expanduser()
    if not path.is_file():
        raise RuntimeError(f"Config file not found: {path} (see config.example.toml)")
    if path.stat().st_mode & (stat.S_IRWXG | stat.S_IRWXO):
        raise RuntimeError(f"Config file {path} must not be accessible by group/others (chmod 600)")
    with path.open("rb") as fh:
        try:
            raw = tomllib.load(fh)
        except tomllib.TOMLDecodeError as ex:
            raise RuntimeError(f"Invalid TOML in {path}: {ex}") from ex
    try:
        return parse(raw)
    except KeyError as ex:
        raise RuntimeError(f"Missing config key {ex} in {path}") from ex
