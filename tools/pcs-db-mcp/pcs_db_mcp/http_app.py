"""Streamable-HTTP transport: bearer-token protected, loopback-bound ASGI app around the FastMCP app.

Why HTTP at all: the agent runs in a devcontainer and cannot start a process on the host. The server stays on the
host; the container reaches it at e.g. http://host.docker.internal:8765/mcp with `Authorization: Bearer <token>`.
The token only authorizes the same three read-only tools - it is not a database credential.
"""
import hmac
import ipaddress
import json
import sys

MIN_TOKEN_LENGTH = 32


def is_loopback(host: str) -> bool:
    if host == "localhost":
        return True
    try:
        return ipaddress.ip_address(host).is_loopback
    except ValueError:
        return False


def default_allowed_hosts(port: int) -> frozenset[str]:
    return frozenset({f"127.0.0.1:{port}", f"localhost:{port}", f"[::1]:{port}", f"host.docker.internal:{port}"})


def check_settings(cfg) -> None:
    """Fail at startup (not at the first request) on unsafe or incomplete HTTP settings."""
    if len(cfg.http_token) < MIN_TOKEN_LENGTH:
        raise RuntimeError(
            f"[http] token is missing or shorter than {MIN_TOKEN_LENGTH} characters; generate one with: "
            "python3 -c 'import secrets; print(secrets.token_urlsafe(32))'")
    if not is_loopback(cfg.http_host) and not cfg.http_allow_non_loopback:
        raise RuntimeError(
            f"[http] host '{cfg.http_host}' is not a loopback address; refusing to listen on it "
            "(set allow_non_loopback = true only if the port is firewalled to the devcontainer)")
    if not 1 <= cfg.http_port <= 65535:
        raise RuntimeError("[http] port out of range")


class BearerAuth:
    """Pure ASGI middleware: Host allow-list, no browser Origin, constant-time bearer token check."""

    def __init__(self, app, token: str, allowed_hosts, on_denied=None):
        self.app = app
        self.token = token.encode()
        self.allowed_hosts = frozenset(h.lower() for h in allowed_hosts)
        self.on_denied = on_denied or (lambda reason, scope: None)

    async def __call__(self, scope, receive, send):
        if scope["type"] == "lifespan":  # the MCP session manager starts here - must pass through
            return await self.app(scope, receive, send)
        if scope["type"] != "http":
            return await self._deny(scope, send, 403, "unsupported connection type")
        headers = {k.decode("latin-1").lower(): v.decode("latin-1") for k, v in scope["headers"]}
        if headers.get("host", "").lower() not in self.allowed_hosts:
            return await self._deny(scope, send, 403, "host not allowed")
        if "origin" in headers:  # MCP clients are not browsers; a browser is the DNS-rebinding / CSRF case
            return await self._deny(scope, send, 403, "origin not allowed")
        scheme, _, supplied = headers.get("authorization", "").partition(" ")
        if scheme.lower() != "bearer" or not hmac.compare_digest(supplied.strip().encode(), self.token):
            return await self._deny(scope, send, 401, "unauthorized", {"www-authenticate": "Bearer"})
        return await self.app(scope, receive, send)

    async def _deny(self, scope, send, status: int, reason: str, extra_headers=None):
        self.on_denied(reason, scope)
        body = json.dumps({"error": reason}).encode()
        headers = [(b"content-type", b"application/json"), (b"content-length", str(len(body)).encode())]
        headers += [(k.encode(), v.encode()) for k, v in (extra_headers or {}).items()]
        if scope["type"] == "http":
            await send({"type": "http.response.start", "status": status, "headers": headers})
            await send({"type": "http.response.body", "body": body})


def build_app(mcp, cfg):
    from . import audit  # local import keeps the module importable without the MCP stack in unit tests

    def denied(reason, scope):
        client = scope.get("client") or ("?", 0)
        try:
            audit.log(cfg.audit_path, "http_auth", status="denied", reason=reason, client=client[0])
        except OSError as ex:
            print(f"audit log write failed: {ex}", file=sys.stderr)

    allowed = default_allowed_hosts(cfg.http_port) | cfg.http_allowed_hosts
    return BearerAuth(mcp.streamable_http_app(), cfg.http_token, allowed, denied)


def serve(mcp, cfg) -> None:
    import uvicorn
    check_settings(cfg)
    print(f"pcs-db-mcp listening on http://{cfg.http_host}:{cfg.http_port}/mcp (bearer token required)", file=sys.stderr)
    uvicorn.run(build_app(mcp, cfg), host=cfg.http_host, port=cfg.http_port, log_level="warning",
                access_log=False, server_header=False)
