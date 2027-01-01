#!/usr/bin/env bash
set -euo pipefail

domain=${1:?Usage: public-domain.sh HOSTNAME PUBLIC_IPV4}
ip=${2:?Provide the EC2 public IPv4 address}
python3 - "$domain" "$ip" <<'PY'
import ipaddress
import re
import sys

domain, ip = sys.argv[1:]
if not re.fullmatch(r"(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}", domain):
    raise ValueError("Expected a lowercase public hostname")
if not ipaddress.IPv4Address(ip).is_global:
    raise ValueError("Expected the public IPv4 address of the EC2 host")
PY

resolved_ips=$(getent ahostsv4 "$domain" | awk '{print $1}' | sort -u)
if [[ "$resolved_ips" != "$ip" ]]; then
    echo "DNS must resolve $domain exclusively to $ip before issuing its certificate." >&2
    exit 1
fi

test -f /etc/nginx/snippets/group17-jenkins-proxy.conf
test -f /etc/nginx/conf.d/group17-jenkins-shared.conf
site=/etc/nginx/sites-available/group17-jenkins-domain
webroot=/var/www/group17-acme
cert="/etc/letsencrypt/live/$domain"

write_http_site() {
    cat > "$site" <<NGINX
server {
    listen 80;
    server_name $domain;
    location ^~ /.well-known/acme-challenge/ {
        root $webroot;
        default_type text/plain;
        try_files \$uri =404;
    }
    location / {
        return 308 https://$domain\$request_uri;
    }
}
NGINX
}

install -d -m 0755 "$webroot/.well-known/acme-challenge"
printf '%s\n' 'group17-domain-ready' > "$webroot/.well-known/acme-challenge/group17-domain-probe"
write_http_site
ln -sfn "$site" /etc/nginx/sites-enabled/group17-jenkins-domain
nginx -t
systemctl reload nginx
ready=false
for attempt in $(seq 1 15); do
    if [[ "$(curl -fsS --resolve "$domain:80:127.0.0.1" "http://$domain/.well-known/acme-challenge/group17-domain-probe" || true)" == group17-domain-ready ]]; then
        ready=true
        break
    fi
    sleep 1
done
[[ "$ready" == true ]]

/snap/bin/certbot certonly --non-interactive --agree-tos \
    --register-unsafely-without-email --webroot --webroot-path "$webroot" \
    -d "$domain" --cert-name "$domain"
test -s "$cert/fullchain.pem"
test -s "$cert/privkey.pem"

cat >> "$site" <<NGINX
server {
    listen 443 ssl;
    server_name $domain;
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
nginx -t
systemctl reload nginx
openssl x509 -in "$cert/fullchain.pem" -noout -dates -ext subjectAltName
ready=false
for attempt in $(seq 1 15); do
    if curl --fail --silent --show-error --resolve "$domain:443:127.0.0.1" "https://$domain/login" -o /dev/null; then
        ready=true
        break
    fi
    sleep 1
done
[[ "$ready" == true ]]

# Update Jenkins only after the hostname's HTTPS endpoint is working.
python3 - "$domain" <<'PY'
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
    raise RuntimeError("Jenkins did not confirm its hostname URL")
print(output)
PY
