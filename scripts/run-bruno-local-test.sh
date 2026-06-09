#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

BASE_URL="${BASE_URL:-http://host.docker.internal:8080}"

export USER_ALL_ROLES_NAME="${USER_ALL_ROLES_NAME:-bruno_all_roles}"
export USER_ALL_ROLES_PASSWORD="${USER_ALL_ROLES_PASSWORD:-12345}"
export USER_NO_ROLES_NAME="${USER_NO_ROLES_NAME:-bruno_no_roles}"
export USER_NO_ROLES_PASSWORD="${USER_NO_ROLES_PASSWORD:-12345}"

sed -i 's/\r$//' scripts/fetch-bruno-tokens.sh
# shellcheck disable=SC1091
source scripts/fetch-bruno-tokens.sh

echo "=== Auth smoke checks (${BASE_URL}) ==="
curl -s -o /tmp/bruno-all.json -w "all_roles:%{http_code}\n" \
  -H "Authorization: Bearer ${BRUNO_ALL_ROLES_TOKEN}" \
  "${BASE_URL}/v1/apaches"
curl -s -o /tmp/bruno-none-auth.json -w "no_auth:%{http_code}\n" \
  "${BASE_URL}/v1/apaches"
curl -s -o /tmp/bruno-no-roles.json -w "no_roles:%{http_code}\n" \
  -H "Authorization: Bearer ${BRUNO_NO_ROLES_TOKEN}" \
  "${BASE_URL}/v1/apaches"

if ! command -v bru >/dev/null 2>&1; then
  npm install -g @usebruno/cli
fi

echo "=== Bruno tests ==="
cd src/bruno
bru run --env test --bail \
  --env-var "baseUrl=${BASE_URL}" \
  --env-var "brunoAllRolesToken=${BRUNO_ALL_ROLES_TOKEN}" \
  --env-var "brunoNoRolesToken=${BRUNO_NO_ROLES_TOKEN}"
