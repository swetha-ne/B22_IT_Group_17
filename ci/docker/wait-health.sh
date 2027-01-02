#!/bin/sh
set -eu
for attempt in $(seq 1 90); do
    if response=$(curl -fsS --max-time 5 http://qa-app:8080/api/health) &&
       printf '%s' "$response" |
       jq -e '.data.status == "UP" and .data.database == "UP"' >/dev/null; then
        exit 0
    fi
    sleep 2
done
exit 1
