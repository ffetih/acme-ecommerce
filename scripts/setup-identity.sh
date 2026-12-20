#!/usr/bin/env bash
# Sprint 2: register acme-ecommerce as an OIDC client of identity-provider and give dealers the
# ecommerce roles in tenant "acme" — through the Tenant API only, never by talking to Keycloak
# directly. Safe to re-run.
#
#   client  acme-ecommerce   PUBLIC_PKCE (no secret), redirect http://localhost:8085/swagger-ui/oauth2-redirect.html
#   roles   ecommerce.dnn    ecommerce.nst
#   users   dnn-34-0012, dnn-06-0003 -> ecommerce.dnn
#           nst-35-0004, nst-01-0002 -> ecommerce.nst
#           ops-editor               -> ecommerce.dnn (a role but not a dealer name: shows the 403)
#
# The users may already exist from acme-reporting; then they keep their password and only get the
# new role. New users get a temporary password and must change it at the first login.
set -euo pipefail

cd "$(dirname "$0")/.."
[[ -f .env ]] && set -a && . ./.env && set +a

: "${ACME_MANAGEMENT_SECRET:?Set ACME_MANAGEMENT_SECRET, the management secret of tenant acme, e.g. from ~/dev/acme-portal/.env}"

IDENTITY_PROVIDER_URL=${IDENTITY_PROVIDER_URL:-http://id.localtest.me:8080}
ACME_ISSUER_URI=${ACME_ISSUER_URI:-http://id.localtest.me:8080/realms/acme}
TENANT_ID=${TENANT_ID:-acme}
ECOMMERCE_PUBLIC_URL=${ECOMMERCE_PUBLIC_URL:-http://localhost:8085}
CLIENT_ID=acme-ecommerce
DEALER_TEMP_PASSWORD=${DEALER_TEMP_PASSWORD:-TempDealerPass1!}
OPS_TEMP_PASSWORD=${OPS_TEMP_PASSWORD:-TempOpsPass1!}

command -v jq >/dev/null || { echo "jq is required: sudo apt install jq" >&2; exit 1; }

TENANT_API="${IDENTITY_PROVIDER_URL%/}/v1/tenants/${TENANT_ID}"
RESP=$(mktemp)
trap 'rm -f "$RESP"' EXIT

echo "1/4 Tenant-management token from ${ACME_ISSUER_URI} ..."
TOKEN=$(curl -fsS -X POST "${ACME_ISSUER_URI%/}/protocol/openid-connect/token" \
  -d grant_type=client_credentials -d client_id=tenant-management \
  --data-urlencode "client_secret=${ACME_MANAGEMENT_SECRET}" | jq -r '.access_token')
[[ -n $TOKEN && $TOKEN != null ]] || { echo "Could not get a tenant-management token" >&2; exit 1; }
AUTH=(-H "Authorization: Bearer ${TOKEN}")

echo "2/4 Client '${CLIENT_ID}' (PUBLIC_PKCE) ..."
REDIRECT_URI="${ECOMMERCE_PUBLIC_URL%/}/swagger-ui/oauth2-redirect.html"
status=$(curl -sS -o "$RESP" -w '%{http_code}' -X POST "${TENANT_API}/clients" "${AUTH[@]}" \
  -H 'Content-Type: application/json' \
  -d "$(jq -nc --arg id "$CLIENT_ID" --arg r "$REDIRECT_URI" \
        '{clientId: $id, displayName: "Acme E-commerce (Swagger UI)", type: "PUBLIC_PKCE",
          redirectUris: [$r], postLogoutRedirectUris: []}')")
case $status in
  201) echo "    created" ;;
  # An update re-sends the whole client, so a client created before identity-provider gave public
  # clients Web Origins gets them now.
  409) curl -fsS -o /dev/null -X PUT "${TENANT_API}/clients/${CLIENT_ID}" "${AUTH[@]}" \
         -H 'Content-Type: application/json' \
         -d "$(jq -nc --arg r "$REDIRECT_URI" \
               '{displayName: "Acme E-commerce (Swagger UI)", enabled: true,
                 redirectUris: [$r], postLogoutRedirectUris: []}')"
       echo "    existed: redirect URI updated" ;;
  *)   echo "Unexpected HTTP $status creating the client:" >&2; cat "$RESP" >&2; exit 1 ;;
esac

echo "3/4 Roles ..."
ensure_role() {
  local s
  s=$(curl -sS -o "$RESP" -w '%{http_code}' -X POST "${TENANT_API}/roles" "${AUTH[@]}" \
        -H 'Content-Type: application/json' \
        -d "$(jq -nc --arg n "$1" --arg d "$2" '{name: $n, description: $d}')")
  case $s in 201) echo "    + $1" ;; 409) echo "    = $1" ;;
             *) echo "Unexpected HTTP $s creating role $1:" >&2; cat "$RESP" >&2; exit 1 ;; esac
}
ensure_role ecommerce.dnn "Orders in Acme E-commerce as a dealer of customer DNN"
ensure_role ecommerce.nst "Orders in Acme E-commerce as a dealer of customer NST"

echo "4/4 Users ..."
# ensure_user USERNAME FIRST LAST TEMP_PASSWORD -> prints the user id
ensure_user() {
  local s id
  s=$(curl -sS -o "$RESP" -w '%{http_code}' -X POST "${TENANT_API}/users" "${AUTH[@]}" \
        -H 'Content-Type: application/json' \
        -d "$(jq -nc --arg u "$1" --arg f "$2" --arg l "$3" --arg p "$4" \
              '{username: $u, email: ($u + "@acme.test"), firstName: $f, lastName: $l, temporaryPassword: $p}')")
  case $s in
    201) id=$(jq -r '.id' "$RESP"); echo "    + $1 (temporary password)" >&2 ;;
    409) id=$(curl -fsS "${TENANT_API}/users?search=$1" "${AUTH[@]}" \
               | jq -r --arg u "$1" '.users[] | select(.username == $u) | .id' | head -n1)
         [[ -n $id ]] || { echo "User $1 exists (409) but was not found by username" >&2; exit 1; }
         echo "    = $1 (existing password kept)" >&2 ;;
    *)   echo "Unexpected HTTP $s creating user $1:" >&2; cat "$RESP" >&2; exit 1 ;;
  esac
  printf '%s' "$id"
}
assign() { curl -fsS -o /dev/null -X PUT "${TENANT_API}/users/$1/roles/$2" "${AUTH[@]}"; }

assign "$(ensure_user dnn-34-0012 DNN  "Dealer İstanbul 12" "$DEALER_TEMP_PASSWORD")" ecommerce.dnn
assign "$(ensure_user dnn-06-0003 DNN  "Dealer Ankara 3"    "$DEALER_TEMP_PASSWORD")" ecommerce.dnn
assign "$(ensure_user nst-35-0004 NST  "Dealer İzmir 4"     "$DEALER_TEMP_PASSWORD")" ecommerce.nst
assign "$(ensure_user nst-01-0002 NST  "Dealer Adana 2"     "$DEALER_TEMP_PASSWORD")" ecommerce.nst
assign "$(ensure_user ops-editor  Acme Ops                  "$OPS_TEMP_PASSWORD")"    ecommerce.dnn

cat <<EOF

Done. Next:
  ./mvnw spring-boot:run
  open ${ECOMMERCE_PUBLIC_URL}/swagger-ui.html  ->  Authorize  ->  log in as dnn-34-0012
EOF
