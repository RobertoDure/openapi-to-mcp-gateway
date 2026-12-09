#!/usr/bin/env bash
# Local-only admin JWT. Never use this script for anything but development.
set -euo pipefail
secret="${GATEWAY_JWT_SECRET:?set GATEWAY_JWT_SECRET first}"
subject="${1:-admin}"
tenant="${2:-00000000-0000-0000-0000-000000000001}"
now=$(date +%s)
exp=$((now + 3600))
b64() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
header=$(printf '{"alg":"HS256","typ":"JWT"}' | b64)
payload=$(printf '{"sub":"%s","tenant_id":"%s","iat":%s,"exp":%s}' "$subject" "$tenant" "$now" "$exp" | b64)
signature=$(printf '%s.%s' "$header" "$payload" | openssl dgst -sha256 -hmac "$secret" -binary | b64)
echo "$header.$payload.$signature"
