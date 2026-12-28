#!/usr/bin/env bash
# Local-only admin JWT. Never use this for anything but development.
#
# Secret resolution order:
#   1. GATEWAY_JWT_SECRET in the environment
#   2. GATEWAY_JWT_SECRET from the running docker compose `gateway` service
#   3. GATEWAY_JWT_SECRET in <repo>/.env.local
#   4. GATEWAY_JWT_SECRET in <repo>/.env
#
# The .env file is parsed for this one key only; it is never sourced.
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "$SCRIPT_DIR/.." && pwd)"

load_secret_from_file() {
  local file="$1" line value
  [[ -f "$file" ]] || return 1
  line="$(grep -E '^(export[[:space:]]+)?GATEWAY_JWT_SECRET=' "$file" | tail -n 1 || true)"
  [[ -n "$line" ]] || return 1
  value="${line#*=}"
  value="${value%$'\r'}"
  if [[ "$value" == \"*\" && "$value" == *\" ]]; then
    value="${value:1:${#value}-2}"
  elif [[ "$value" == \'*\' && "$value" == *\' ]]; then
    value="${value:1:${#value}-2}"
  fi
  [[ -n "$value" ]] || return 1
  GATEWAY_JWT_SECRET="$value"
  export GATEWAY_JWT_SECRET
  echo "Using GATEWAY_JWT_SECRET from $file" >&2
  return 0
}

load_secret_from_container() {
  command -v docker >/dev/null 2>&1 || return 1
  local value
  # The gateway's environment is the source of truth for a running demo.
  [[ -n "$(docker compose --project-directory "$ROOT_DIR" ps --quiet gateway 2>/dev/null || true)" ]] \
    || return 1
  value="$(docker compose --project-directory "$ROOT_DIR" exec -T gateway \
    printenv GATEWAY_JWT_SECRET 2>/dev/null | tr -d '\r\n' || true)"
  [[ -n "$value" ]] || return 1
  GATEWAY_JWT_SECRET="$value"
  export GATEWAY_JWT_SECRET
  echo "Using GATEWAY_JWT_SECRET from the running gateway container" >&2
  return 0
}

if [[ -z "${GATEWAY_JWT_SECRET:-}" ]]; then
  if ! load_secret_from_container; then
    for candidate in "$ROOT_DIR/.env.local" "$ROOT_DIR/.env"; do
      if load_secret_from_file "$candidate"; then
        break
      fi
    done
  fi
fi

if [[ -z "${GATEWAY_JWT_SECRET:-}" ]]; then
  cat >&2 <<'EOF'
GATEWAY_JWT_SECRET is not set.

Checked, in order:
  1. the environment
  2. the running docker compose "gateway" service
  3. <repo>/.env.local
  4. <repo>/.env

Create one at the repository root:
  printf 'GATEWAY_JWT_SECRET=%s\n' "$(openssl rand -base64 48)" >> .env

Then restart the gateway with that .env loaded and rerun:
  ./scripts/dev-jwt.sh
EOF
  exit 1
fi

if (( ${#GATEWAY_JWT_SECRET} < 32 )); then
  echo "GATEWAY_JWT_SECRET must be at least 32 characters (got ${#GATEWAY_JWT_SECRET})." >&2
  exit 1
fi

if [[ "$GATEWAY_JWT_SECRET" == replace-with* || "$GATEWAY_JWT_SECRET" == change-me* ]]; then
  echo "Warning: GATEWAY_JWT_SECRET still looks like the .env.example placeholder." >&2
  echo "         It only works if the gateway uses the same value; replace it for anything beyond local use." >&2
fi

subject="${1:-admin}"
tenant="${2:-00000000-0000-0000-0000-000000000001}"
now=$(date +%s)
exp=$((now + 3600))

b64() {
  openssl base64 -A | tr '+/' '-_' | tr -d '='
}

header=$(printf '{"alg":"HS256","typ":"JWT"}' | b64)
payload=$(printf '{"sub":"%s","tenant_id":"%s","iat":%s,"exp":%s}' \
  "$subject" "$tenant" "$now" "$exp" | b64)
signature=$(printf '%s.%s' "$header" "$payload" \
  | openssl dgst -sha256 -hmac "$GATEWAY_JWT_SECRET" -binary | b64)

printf '%s.%s.%s\n' "$header" "$payload" "$signature"
