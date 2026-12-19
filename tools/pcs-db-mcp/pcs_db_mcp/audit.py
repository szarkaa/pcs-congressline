"""Append-only audit log (JSON lines). Failing to write the log blocks the query: no audit, no access."""
import json
import os
import time
from pathlib import Path


def log(path: Path, tool: str, **fields) -> None:
    path.parent.mkdir(parents=True, exist_ok=True, mode=0o700)
    record = {"ts": time.strftime("%Y-%m-%dT%H:%M:%S%z"), "tool": tool, **fields}
    fd = os.open(path, os.O_WRONLY | os.O_APPEND | os.O_CREAT, 0o600)
    try:
        os.write(fd, (json.dumps(record, default=str) + "\n").encode())
    finally:
        os.close(fd)
