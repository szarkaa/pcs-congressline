#!/bin/bash
# Egress allowlist: default-deny OUTPUT, allow only listed domains + GitHub ranges.
set -euo pipefail

DOMAINS=(
  api.anthropic.com
  console.anthropic.com
  claude.ai
  sentry.io
  registry.npmjs.org
  nodejs.org
  repo.maven.apache.org
  repo1.maven.org
  registry-1.docker.io
  auth.docker.io
  production.cloudflare.docker.com
  production.cloudfront.docker.com
  cdn.playwright.dev
  playwright.azureedge.net
  playwright-akamai.azureedge.net
  playwright-verizon.azureedge.net
  playwright.download.prss.microsoft.com
)

# Build the allowlist first; rules are applied last, so a failure never leaves a half-applied firewall
# Idempotent: fill a temporary set, then swap it in (a set that a live rule references cannot be destroyed/recreated)
ipset create allowed-domains hash:net -exist
ipset create allowed-domains-new hash:net -exist
ipset flush allowed-domains-new

gh=$(curl -fsS https://api.github.com/meta)
echo "$gh" | jq -e '.web and .api and .git' >/dev/null || { echo "ERROR: bad GitHub meta" >&2; exit 1; }
while read -r cidr; do
  ipset add allowed-domains-new "$cidr" -exist
done < <(echo "$gh" | jq -r '(.web + .api + .git)[]' | grep -v ':' | sort -u)

for d in "${DOMAINS[@]}"; do
  ips=$(dig +short A "$d" | grep -E '^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$' || true)
  [ -n "$ips" ] || { echo "ERROR: cannot resolve $d" >&2; exit 1; }
  while read -r ip; do ipset add allowed-domains-new "$ip" -exist; done <<< "$ips"
done

ipset swap allowed-domains-new allowed-domains
ipset destroy allowed-domains-new

# Apply rules (only INPUT/OUTPUT, so Docker's FORWARD/nat chains are untouched)
iptables -F OUTPUT
iptables -F INPUT
iptables -A INPUT  -i lo -j ACCEPT
iptables -A OUTPUT -o lo -j ACCEPT
iptables -A INPUT  -i docker0 -j ACCEPT
iptables -A OUTPUT -o docker0 -j ACCEPT
iptables -A INPUT  -i br-+ -j ACCEPT
iptables -A OUTPUT -o br-+ -j ACCEPT
iptables -A OUTPUT -p udp --dport 53 -j ACCEPT
iptables -A INPUT  -p udp --sport 53 -j ACCEPT
iptables -A INPUT  -m state --state ESTABLISHED,RELATED -j ACCEPT
iptables -A OUTPUT -m state --state ESTABLISHED,RELATED -j ACCEPT
iptables -A OUTPUT -m set --match-set allowed-domains dst -j ACCEPT
# Host-side read-only DB MCP server (tools/pcs-db-mcp, --transport http): this one TCP port on the Docker host
# gateway only, nothing else on the host. Skipped silently when host.docker.internal does not resolve.
PCS_DB_MCP_PORT=8765
host_ip=$(getent ahostsv4 host.docker.internal 2>/dev/null | awk 'NR==1 {print $1}' || true)
if [[ "$host_ip" =~ ^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  iptables -A OUTPUT -p tcp -d "$host_ip" --dport "$PCS_DB_MCP_PORT" -j ACCEPT
fi
iptables -A OUTPUT -j REJECT --reject-with icmp-admin-prohibited
iptables -P INPUT DROP
iptables -P OUTPUT DROP

# Verify
if curl -s --max-time 5 https://example.com >/dev/null; then
  echo "ERROR: firewall not blocking example.com" >&2; exit 1
fi
curl -fsS --max-time 10 https://api.github.com/zen >/dev/null || { echo "ERROR: GitHub unreachable" >&2; exit 1; }
echo "Firewall active."
