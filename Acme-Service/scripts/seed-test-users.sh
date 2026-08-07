#!/usr/bin/env bash
# Creates one test login per non-admin role via the real /api/users endpoint, so passwords
# get BCrypt-hashed correctly by the app itself (no raw SQL/DB access needed).
#
# Usage:
#   BASE_URL=http://localhost:8081 ./seed-test-users.sh
#   BASE_URL=https://your-server:8081 ADMIN_EMAIL=admin@rcpl.in ADMIN_PASSWORD=admin123 ./seed-test-users.sh
#
# Safe to re-run: the API returns a 409/validation error for an email that already exists,
# which this script just prints and moves past.

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8081}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@rcpl.in}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-admin123}"

TOKEN=$(curl -s -X POST "$BASE_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" \
  | sed -n 's/.*"accessToken":"\([^"]*\)".*/\1/p')

if [ -z "$TOKEN" ]; then
  echo "Login failed against $BASE_URL — check ADMIN_EMAIL/ADMIN_PASSWORD." >&2
  exit 1
fi

create_user() {
  local name="$1" email="$2" role="$3" password="$4" region="$5"
  echo "Creating $email ($role)..."
  curl -s -X POST "$BASE_URL/api/users" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d "{\"name\":\"$name\",\"email\":\"$email\",\"roleCode\":\"$role\",\"region\":\"$region\",\"password\":\"$password\",\"isActive\":true}"
  echo
}

create_user "R. Malhotra"    "r.malhotra@rcpl.in"    "ase_asm"     "Rcpl@2026" "HQ"
create_user "S. Iyer"        "s.iyer@rcpl.in"        "finance"     "Rcpl@2026" "HQ"
create_user "A. Deshpande"   "a.deshpande@rcpl.in"   "channel_dev" "Rcpl@2026" "HQ"
create_user "P. Nair"        "p.nair@rcpl.in"        "mdm"         "Rcpl@2026" "HQ"
create_user "Atishay Jain"   "atishay.jain@rcpl.in"  "leadership"  "Rcpl@2026" "HQ"

# Bring the bootstrap admin's password in line with the rest (defaults to admin123 on first boot).
echo "Updating admin password..."
curl -s -X PATCH "$BASE_URL/api/users/u-admin" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"password":"Rcpl@2026"}'
echo
