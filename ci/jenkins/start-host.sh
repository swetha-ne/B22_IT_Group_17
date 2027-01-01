#!/usr/bin/env bash
set -euo pipefail
cd /opt/group17
install -d -m 0750 secrets agent-connect
if ! id qa-agent >/dev/null 2>&1; then
    useradd --create-home --shell /bin/bash qa-agent
fi
usermod -aG docker qa-agent
install -d -o qa-agent -g qa-agent /opt/group17/agent
chown 1000:1000 secrets agent-connect
chmod 0700 secrets agent-connect
if [[ ! -f secrets/accounts.json ]]; then
    python3 - <<'PY'
import json, os, secrets
names = ["admin", "224002L", "224134R", "224222K", "224168A", "224007G", "224047D"]
fd = os.open("secrets/accounts.json", os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
with os.fdopen(fd, "w") as f:
    json.dump({name: secrets.token_urlsafe(24) for name in names}, f)
PY
    chown 1000:1000 secrets/accounts.json
fi

if [[ ! -x allure/bin/allure ]]; then
    curl -fsSL https://repo.maven.apache.org/maven2/io/qameta/allure/allure-commandline/2.29.0/allure-commandline-2.29.0.tgz -o /tmp/group17-allure.tgz
    tar -xzf /tmp/group17-allure.tgz -C /opt/group17
    mv allure-2.29.0 allure
    rm /tmp/group17-allure.tgz
fi

docker build -t group17-jenkins:1 -f ci/jenkins/controller.Dockerfile ci/jenkins
if ! docker container inspect group17-jenkins >/dev/null 2>&1; then
    infra_sha=$(cat /opt/group17/infra-ref.txt)
    [[ "$infra_sha" =~ ^[0-9a-f]{40}$ ]]
    docker run -d --name group17-jenkins --restart unless-stopped \
      -p 127.0.0.1:8080:8080 \
      -v group17-jenkins-home:/var/jenkins_home \
      -v /opt/group17/secrets/accounts.json:/run/group17/accounts.json:ro \
      -v /opt/group17/agent-connect:/run/group17-agent \
      -e GROUP17_INFRA_REF="$infra_sha" \
      group17-jenkins:1
fi

for attempt in $(seq 1 120); do
    if [[ -s agent-connect/secret ]] && curl -fsS http://127.0.0.1:8080/jnlpJars/agent.jar -o agent/agent.jar; then
        break
    fi
    sleep 3
done
test -s agent-connect/secret
test -s agent/agent.jar
install -m 0600 -o qa-agent -g qa-agent agent-connect/secret agent/secret
chown qa-agent:qa-agent agent/agent.jar
cat > /etc/systemd/system/group17-agent.service <<'UNIT'
[Unit]
Description=Group 17 Jenkins Linux build agent
After=docker.service
Requires=docker.service

[Service]
User=qa-agent
Group=qa-agent
SupplementaryGroups=docker
WorkingDirectory=/opt/group17/agent
ExecStart=/usr/bin/java -Xmx192m -jar /opt/group17/agent/agent.jar -url http://127.0.0.1:8080/ -name qa-linux -secret @/opt/group17/agent/secret -webSocket -workDir /opt/group17/agent
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
UNIT
systemctl daemon-reload
systemctl enable --now group17-agent
