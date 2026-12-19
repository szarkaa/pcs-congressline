# pcs-db-mcp

Read-only MCP server (stdio or token-protected streamable HTTP) for the Congressline PCS MariaDB. It runs **on the host**, outside the agent's reach,
and talks to the database through an SSH tunnel that is also managed on the host.

Layers (the first one is the real boundary, the others are defense in depth):

1. **DB account** - `SELECT`-only account (`ro_agent`), restricted host, `MAX_USER_CONNECTIONS`, `max_statement_time`.
2. **SSH tunnel** - dedicated key, restricted in `authorized_keys` to forwarding `127.0.0.1:3306` only, no shell.
3. **This server** - one SELECT per call (real SQL parser, fail closed), table/column deny lists, READ ONLY
   transaction, row/byte/time caps, rate limit, audit log that must be writable before a query runs.
4. **Claude Code settings** - deny `mysql`/`ssh` in Bash and `Read` of the host config (see below).

## Tools

| Tool | Purpose |
| --- | --- |
| `pcs_list_tables()` | tables/views with approximate row counts (denied tables hidden) |
| `pcs_describe_table(table)` | columns, keys, foreign keys (denied columns hidden) |
| `pcs_query(sql)` | one SELECT / UNION of SELECTs, capped result |

No tool takes a host, user, password or limit: all of that comes from the host config file.

## Setup (on the host)

1. Install [`uv`](https://docs.astral.sh/uv/).
2. `mkdir -p ~/.config/pcs-db-mcp && cp config.example.toml ~/.config/pcs-db-mcp/config.toml && chmod 600 ~/.config/pcs-db-mcp/config.toml`
   and fill in the tunnel endpoint and the read-only account. The server refuses a group/world-readable file.
   Keep the file, the SSH key and the audit log out of the repo and out of anything mounted into the devcontainer.
3. Database (run once as an admin; adjust names):
   ```sql
   CREATE USER 'ro_agent'@'127.0.0.1' IDENTIFIED BY '...'
     WITH MAX_USER_CONNECTIONS 2 MAX_QUERIES_PER_HOUR 5000;
   GRANT SELECT ON pcs.* TO 'ro_agent'@'127.0.0.1';
   -- better for personal data: grant column-level SELECT or point the account at a schema of views instead
   SHOW GRANTS FOR 'ro_agent'@'127.0.0.1';
   ```
   The tunnel's exit appears to MariaDB as 127.0.0.1 when the forward targets `127.0.0.1:3306` on the DB server.
4. SSH server side, in `~/.ssh/authorized_keys` of the tunnel user (one line):
   ```
   restrict,port-forwarding,permitopen="127.0.0.1:3306",command="/bin/false" ssh-ed25519 AAAA... pcs-db-tunnel
   ```
5. Tunnel on the host (a launchd/systemd unit or `autossh` around this; local end loopback-only):
   ```
   ssh -N -i ~/.ssh/pcs_db_tunnel -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes \
       -o ExitOnForwardFailure=yes -o ServerAliveInterval=30 \
       -L 127.0.0.1:13306:127.0.0.1:3306 tunnel@db-server
   ```
   A 0600 unix-socket forward (`-L /path/db.sock:127.0.0.1:3306`, `unix_socket` in the config) is stricter.
6. Run the tests: `uv run --extra test pytest` in this directory.
7. Register the server for stdio (Claude Code running on the host), e.g. in the user-level MCP config:
   ```json
   {"mcpServers": {"pcs-db": {"command": "uv", "args": ["run", "--directory", "<repo>/tools/pcs-db-mcp", "pcs-db-mcp"]}}}
   ```

## HTTP mode (agent in a devcontainer)

A devcontainer cannot start a process on the host, so run the server on the host as a long-lived process
(launchd/systemd, or a terminal) and let the container connect to it:

1. Put a token into the `[http]` table of the host config: `python3 -c 'import secrets; print(secrets.token_urlsafe(32))'`.
   The server refuses to start with a token shorter than 32 characters or with a non-loopback `host`.
2. Start it on the host: `uv run --directory <repo>/tools/pcs-db-mcp pcs-db-mcp --transport http`
   (listens on `127.0.0.1:8765`, endpoint `/mcp`; restart after changing the token).
3. Register it where the agent runs, with the token taken from an environment variable rather than written to a file:
   ```json
   {"mcpServers": {"pcs-db": {"type": "http", "url": "http://host.docker.internal:8765/mcp",
                              "headers": {"Authorization": "Bearer ${PCS_DB_MCP_TOKEN}"}}}}
   ```
   Docker Desktop (macOS/Windows) forwards `host.docker.internal` to the host's loopback listeners. On a Linux Docker
   engine it points at the bridge gateway instead, so a loopback-bound server is unreachable: bind to that address
   with `allow_non_loopback = true` and firewall the port to the container network.
4. Every request must carry the bearer token (constant-time compare), a `Host` from the allow-list and no `Origin`
   header (browsers always send one). Denied requests are written to the audit log as `http_auth` / `denied`.

The token only unlocks the three read-only tools. It is not the DB password, which never leaves the host.
Plain HTTP is fine on loopback / the Docker host gateway; do not expose the port beyond that.

## Claude Code permissions (user-level or managed settings, so project settings cannot relax them)

```json
{"permissions": {
  "allow": ["mcp__pcs-db__pcs_list_tables", "mcp__pcs-db__pcs_describe_table", "mcp__pcs-db__pcs_query"],
  "deny": ["Bash(mysql:*)", "Bash(mariadb:*)", "Bash(ssh:*)", "Bash(nc:*)",
           "Read(~/.ssh/**)", "Read(~/.config/pcs-db-mcp/**)", "Read(~/.local/state/pcs-db-mcp/**)"]}}
```

## Audit log

`~/.local/state/pcs-db-mcp/audit.jsonl` (0600): a `start` record is written **before** a query runs - if the log is
not writable the call is refused - followed by an `ok` / `rejected` / `error` record with row count and duration.

## Known limits

- The deny lists match names conservatively (a denied column name is rejected in any table). They are not a
  substitute for column-level grants / views in the database.
- Unknown (non-modelled) SQL functions are rejected unless listed in `ALLOWED_ANONYMOUS` in `guards.py`.
- The DB-touching code (`db.py`) is not covered by unit tests; verify it against the real account (checklist in the
  plan: INSERT/DROP fail at the DB level with the guard disabled, `SHOW GRANTS` shows SELECT only).
