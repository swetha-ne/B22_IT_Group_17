#!/bin/sh
set -eu
for attempt in $(seq 1 90); do
    if curl -fsS http://qa-app:8080/api/health |
       jq -e '.data.status == "UP" and .data.database == "UP"' >/dev/null; then
        exit 0
    fi
    sleep 2
done
exit 1
