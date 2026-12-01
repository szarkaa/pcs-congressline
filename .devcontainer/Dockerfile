FROM mcr.microsoft.com/devcontainers/java:21-jdk-bookworm

RUN apt-get update \
 && apt-get install -y --no-install-recommends iptables ipset iproute2 dnsutils jq aggregate \
 && rm -rf /var/lib/apt/lists/*

# Shared libs required to run Playwright-managed headless Chromium
RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      libnspr4 libnss3 \
      libatk1.0-0 libatk-bridge2.0-0 libdbus-1-3 libcups2 \
      libxcb1 libxkbcommon0 libasound2 libgbm1 \
      libx11-6 libxext6 libcairo2 libpango-1.0-0 \
      libxcomposite1 libxdamage1 libxfixes3 libxrandr2 libatspi2.0-0 \
 && rm -rf /var/lib/apt/lists/*

# Root-owned, so the agent can't loosen its own permissions
COPY managed-settings.json /etc/claude-code/managed-settings.json

# Root-owned firewall script
COPY pcs-firewall.sh /usr/local/bin/pcs-firewall.sh
RUN chmod 755 /usr/local/bin/pcs-firewall.sh

RUN rm -f /etc/sudoers.d/vscode \
 && echo 'vscode ALL=(root) NOPASSWD: /usr/local/bin/pcs-firewall.sh' > /etc/sudoers.d/vscode-firewall \
 && chmod 440 /etc/sudoers.d/vscode-firewall

# Pre-create mount targets with the right owner so the named volumes aren't root-owned
RUN mkdir -p /home/vscode/.claude /home/vscode/.m2 \
 && chown -R vscode:vscode /home/vscode/.claude /home/vscode/.m2
