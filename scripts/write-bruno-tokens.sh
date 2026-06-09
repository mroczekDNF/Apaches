#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"
sed -i 's/\r$//' scripts/fetch-bruno-tokens.sh
# shellcheck disable=SC1091
source scripts/fetch-bruno-tokens.sh
printf '%s' "${BRUNO_ALL_ROLES_TOKEN}" > "${ROOT_DIR}/.bruno-all.token"
printf '%s' "${BRUNO_NO_ROLES_TOKEN}" > "${ROOT_DIR}/.bruno-none.token"
