#!/usr/bin/env bash
set -euo pipefail

phase=${1:?Usage: public-https.sh prepare|enable|refresh-proxy|configure-jenkins PUBLIC_IPV4}
ip=${2:?Provide the EC2 public IPv4 address}
python3 -c 'import ipaddress,sys; a=ipaddress.IPv4Address(sys.argv[1]); assert a.is_global' "$ip"

site=/etc/nginx/sites-available/group17-jenkins
webroot=/var/www/group17-acme
cert="/etc/letsencrypt/live/$ip"

write_http_site() {
    cat > "$site" <<NGINX
server {
    listen 80;
    server_name $ip;
    location ^~ /.well-known/acme-challenge/ {
        root $webroot;
        default_type text/plain;
        try_files \$uri =404;
    }
    location / {
        return 308 https://$ip\$request_uri;
    }
}
NGINX
}

case "$phase" in
prepare)
    curl --fail --silent --show-error http://127.0.0.1:8080/login -o /dev/null
    export DEBIAN_FRONTEND=noninteractive
    apt-get update
    apt-get install -y --no-install-recommends nginx
    if ! snap list certbot >/dev/null 2>&1; then
        snap install --classic certbot
    fi
    /snap/bin/certbot --version
    install -d -m 0755 "$webroot/.well-known/acme-challenge"
    write_http_site
    if [[ -L /etc/nginx/sites-enabled/default && "$(readlink -f /etc/nginx/sites-enabled/default)" == /etc/nginx/sites-available/default ]]; then
        unlink /etc/nginx/sites-enabled/default
    fi
    ln -sfn "$site" /etc/nginx/sites-enabled/group17-jenkins
    nginx -t
    systemctl enable --now nginx
    systemctl reload nginx
    printf '%s\n' 'group17-acme-ready' > "$webroot/.well-known/acme-challenge/group17-probe"
    for attempt in $(seq 1 15); do
        if curl -fsS -H "Host: $ip" http://127.0.0.1/.well-known/acme-challenge/group17-probe; then
            exit 0
        fi
        sleep 1
    done
    echo 'ACME readiness probe failed.' >&2
    exit 1
    ;;
enable|refresh-proxy)
    if [[ "$phase" == enable ]]; then
        /snap/bin/certbot certonly --non-interactive --agree-tos \
            --register-unsafely-without-email --preferred-profile shortlived \
            --webroot --webroot-path "$webroot" --ip-address "$ip" --cert-name "$ip"
    fi
    test -s "$cert/fullchain.pem"
    test -s "$cert/privkey.pem"

    cat > /etc/nginx/conf.d/group17-jenkins-shared.conf <<'NGINX'
map $http_upgrade $group17_connection_upgrade {
    default upgrade;
    '' '';
}
limit_req_zone $binary_remote_addr zone=group17_login:10m rate=10r/m;
NGINX

    cat > /etc/nginx/snippets/group17-jenkins-proxy.conf <<'NGINX'
proxy_pass http://127.0.0.1:8080;
proxy_http_version 1.1;
proxy_set_header Host $http_host;
proxy_set_header X-Forwarded-Host $http_host;
proxy_set_header X-Forwarded-Port $server_port;
proxy_set_header X-Forwarded-Proto $scheme;
proxy_set_header X-Real-IP $remote_addr;
proxy_set_header X-Forwarded-For $remote_addr;
proxy_set_header Upgrade $http_upgrade;
proxy_set_header Connection $group17_connection_upgrade;
proxy_request_buffering off;
proxy_buffering off;
proxy_read_timeout 180s;
proxy_redirect off;
NGINX
    write_http_site
    cat >> "$site" <<NGINX
server {
    listen 443 ssl;
    server_name $ip;
    ssl_certificate $cert/fullchain.pem;
    ssl_certificate_key $cert/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;
    client_max_body_size 20m;

    location ~ ^/(j_acegi_security_check|j_spring_security_check)\$ {
        limit_req zone=group17_login burst=5 nodelay;
        limit_req_status 429;
        include /etc/nginx/snippets/group17-jenkins-proxy.conf;
    }
    location / {
        include /etc/nginx/snippets/group17-jenkins-proxy.conf;
    }
}
NGINX
    install -d /etc/letsencrypt/renewal-hooks/deploy
    cat > /etc/letsencrypt/renewal-hooks/deploy/group17-nginx-reload <<'HOOK'
#!/bin/sh
nginx -t && systemctl reload nginx
HOOK
    chmod 0755 /etc/letsencrypt/renewal-hooks/deploy/group17-nginx-reload
    nginx -t
    systemctl reload nginx
    openssl x509 -in "$cert/fullchain.pem" -noout -dates -ext subjectAltName
    for attempt in $(seq 1 15); do
        if curl --fail --silent --show-error --connect-to "$ip:443:127.0.0.1:443" "https://$ip/login" -o /dev/null; then
            printf 'HTTPS reverse proxy ready for %s\n' "$ip"
            exit 0
        fi
        sleep 1
    done
    echo 'HTTPS readiness probe failed.' >&2
    exit 1
    ;;
configure-jenkins)
    python3 - "$ip" <<'PY'
import base64
import http.cookiejar
import json
from pathlib import Path
import sys
import urllib.parse
import urllib.request

root = "http://127.0.0.1:8080"
public_url = f"https://{sys.argv[1]}/"
password = json.loads(Path("/opt/group17/secrets/accounts.json").read_text())["admin"]
session = urllib.request.build_opener(
    urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
session.addheaders = [("Authorization", "Basic " + base64.b64encode(
    ("admin:" + password).encode()).decode())]
crumb = json.load(session.open(root + "/crumbIssuer/api/json", timeout=30))
script = (
    "def config = jenkins.model.JenkinsLocationConfiguration.get(); "
    "config.setUrl(" + json.dumps(public_url) + "); config.save(); "
    "println('Jenkins URL: ' + config.getUrl())"
)
request = urllib.request.Request(
    root + "/scriptText", data=urllib.parse.urlencode({"script": script}).encode(),
    headers={crumb["crumbRequestField"]: crumb["crumb"]}, method="POST")
output = session.open(request, timeout=45).read().decode().strip()
if output != f"Jenkins URL: {public_url}":
    raise RuntimeError("Jenkins did not confirm its public root URL")
print(output)
PY
    ;;
*)
    echo "Expected prepare, enable, refresh-proxy or configure-jenkins." >&2
    exit 2
    ;;
esac
