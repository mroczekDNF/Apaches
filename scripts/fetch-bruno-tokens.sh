#!/usr/bin/env bash
set -euo pipefail

KEYCLOAK_REALM_URL="${KEYCLOAK_REALM_URL:-https://team5-kc.cyber-parcel.de/realms/cyber-parcel}"
KEYCLOAK_CLIENT_ID="${KEYCLOAK_CLIENT_ID:-team6-app}"
REDIRECT_URI="${REDIRECT_URI:-http://localhost}"

require_env() {
  local name="$1"
  if [[ -z "${!name:-}" ]]; then
    echo "Missing required environment variable: ${name}" >&2
    exit 1
  fi
}

urlencode() {
  python3 -c 'import urllib.parse, sys; print(urllib.parse.quote(sys.argv[1], safe=""))' "$1"
}

extract_access_token() {
  python3 -c 'import json, sys; print(json.load(sys.stdin)["access_token"])'
}

fetch_token() {
  local username="$1"
  local password="$2"
  local cookie_ja
  local login_page
  local action_url
  local response_headers
  local auth_code
  local encoded_redirect

  cookie_jar="$(mktemp)"
  login_page="$(mktemp)"
  encoded_redirect="$(urlencode "${REDIRECT_URI}")"

  curl -s -c "${cookie_jar}" -b "${cookie_jar}" -o "${login_page}" \
    "${KEYCLOAK_REALM_URL}/protocol/openid-connect/auth?client_id=${KEYCLOAK_CLIENT_ID}&redirect_uri=${encoded_redirect}&response_type=code&scope=openid%20email%20profile"

  if grep -q 'login-error' "${login_page}"; then
    echo "Keycloak login page error for user ${username}" >&2
    exit 1
  fi

  action_url="$(grep -o 'action="[^"]*"' "${login_page}" | head -n 1 | cut -d'"' -f2 | sed 's/&amp;/\&/g')"
  if [[ -z "${action_url}" ]]; then
    echo "Could not find Keycloak login form for user ${username}" >&2
    exit 1
  fi

  response_headers="$(curl -s -D - -o /dev/null -c "${cookie_jar}" -b "${cookie_jar}" -X POST "${action_url}" \
    --data-urlencode "username=${username}" \
    --data-urlencode "password=${password}" \
    -d "credentialId=" \
    --max-redirs 0)"

  auth_code="$(echo "${response_headers}" | tr -d '\r' | grep -i '^location:' | head -n 1 | sed -n 's/.*code=\([^&[:space:]]*\).*/\1/p')"
  if [[ -z "${auth_code}" ]]; then
    echo "Could not extract authorization code for user ${username}" >&2
    exit 1
  fi

  curl -s -X POST "${KEYCLOAK_REALM_URL}/protocol/openid-connect/token" \
    -H "Content-Type: application/x-www-form-urlencoded" \
    --data-urlencode "grant_type=authorization_code" \
    --data-urlencode "client_id=${KEYCLOAK_CLIENT_ID}" \
    --data-urlencode "redirect_uri=${REDIRECT_URI}" \
    --data-urlencode "code=${auth_code}" \
    | extract_access_token

  rm -f "${cookie_jar}" "${login_page}"
}

require_env USER_ALL_ROLES_NAME
require_env USER_ALL_ROLES_PASSWORD
require_env USER_NO_ROLES_NAME
require_env USER_NO_ROLES_PASSWORD

echo "Fetching Keycloak token for ${USER_ALL_ROLES_NAME}..." >&2
BRUNO_ALL_ROLES_TOKEN="$(fetch_token "${USER_ALL_ROLES_NAME}" "${USER_ALL_ROLES_PASSWORD}")"
echo "Fetching Keycloak token for ${USER_NO_ROLES_NAME}..." >&2
BRUNO_NO_ROLES_TOKEN="$(fetch_token "${USER_NO_ROLES_NAME}" "${USER_NO_ROLES_PASSWORD}")"

export BRUNO_ALL_ROLES_TOKEN
export BRUNO_NO_ROLES_TOKEN

for env_file in "${GITHUB_ENV:-}" "${GITEA_ENV:-}"; do
  if [[ -n "${env_file}" ]]; then
    {
      echo "BRUNO_ALL_ROLES_TOKEN=${BRUNO_ALL_ROLES_TOKEN}"
      echo "BRUNO_NO_ROLES_TOKEN=${BRUNO_NO_ROLES_TOKEN}"
    } >> "${env_file}"
  fi
done

echo "Bruno tokens ready." >&2
