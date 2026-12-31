#!/usr/bin/env bash
set -euo pipefail
export DEBIAN_FRONTEND=noninteractive

# The instance's shutdown behavior is set to terminate. Set the deadline first.
cat > /etc/systemd/system/group17-expire.service <<'UNIT'
[Unit]
Description=End the Group 17 temporary AWS lab
[Service]
Type=oneshot
ExecStart=/sbin/shutdown -h now
UNIT
cat > /etc/systemd/system/group17-expire.timer <<'UNIT'
[Unit]
Description=Group 17 48-hour expiry
[Timer]
OnCalendar=__EXPIRY__
Persistent=true
Unit=group17-expire.service
[Install]
WantedBy=timers.target
UNIT
systemctl daemon-reload
systemctl enable --now group17-expire.timer

apt-get update
apt-get install -y docker.io docker-compose-v2 openjdk-21-jre-headless python3 git curl jq
systemctl enable --now docker
if ! snap list amazon-ssm-agent >/dev/null 2>&1; then
    snap install amazon-ssm-agent --classic
fi
snap start --enable amazon-ssm-agent
if [[ ! -f /swapfile ]]; then
    fallocate -l 2G /swapfile
    chmod 600 /swapfile
    mkswap /swapfile
    swapon /swapfile
    echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi

cat > /etc/systemd/system/group17-imds-block.service <<'UNIT'
[Unit]
Description=Block EC2 metadata access from Docker containers
After=docker.service
Requires=docker.service
[Service]
Type=oneshot
ExecStart=/usr/sbin/iptables -I DOCKER-USER -d 169.254.169.254 -j DROP
RemainAfterExit=yes
[Install]
WantedBy=multi-user.target
UNIT
systemctl daemon-reload
systemctl enable --now group17-imds-block.service
install -d -m 0755 /opt/group17
curl -fsSL '__PACKAGE_URL__' -o /tmp/group17-package.tgz
echo '__PACKAGE_SHA__  /tmp/group17-package.tgz' | sha256sum --check
tar -xzf /tmp/group17-package.tgz -C /opt/group17
rm /tmp/group17-package.tgz
chmod 0755 /opt/group17/ci/jenkins/start-host.sh
/opt/group17/ci/jenkins/start-host.sh
