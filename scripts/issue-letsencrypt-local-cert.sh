#!/usr/bin/env sh
set -eu

if [ -z "${DOMAIN:-}" ]; then
  echo "DOMAIN is required."
  echo "Example: DOMAIN=dev.example.com EMAIL=you@example.com sh scripts/issue-letsencrypt-local-cert.sh"
  exit 1
fi

if [ -z "${EMAIL:-}" ]; then
  echo "EMAIL is required."
  echo "Example: DOMAIN=dev.example.com EMAIL=you@example.com sh scripts/issue-letsencrypt-local-cert.sh"
  exit 1
fi

ROOT_DIR="$(pwd)"
CERT_DIR="$ROOT_DIR/nginx/ssl"
LE_CONFIG_DIR="$ROOT_DIR/nginx/letsencrypt"
LE_WORK_DIR="$ROOT_DIR/nginx/letsencrypt-work"
LE_LOGS_DIR="$ROOT_DIR/nginx/letsencrypt-logs"

mkdir -p "$CERT_DIR" "$LE_CONFIG_DIR" "$LE_WORK_DIR" "$LE_LOGS_DIR"

docker run --rm -it \
  -v "$LE_CONFIG_DIR:/etc/letsencrypt" \
  -v "$LE_WORK_DIR:/var/lib/letsencrypt" \
  -v "$LE_LOGS_DIR:/var/log/letsencrypt" \
  certbot/certbot:latest certonly \
  --manual \
  --preferred-challenges dns \
  --email "$EMAIL" \
  --agree-tos \
  --no-eff-email \
  -d "$DOMAIN"

cp "$LE_CONFIG_DIR/live/$DOMAIN/fullchain.pem" "$CERT_DIR/localhost.crt"
cp "$LE_CONFIG_DIR/live/$DOMAIN/privkey.pem" "$CERT_DIR/localhost.key"
chmod 600 "$CERT_DIR/localhost.key"

echo "Installed Let's Encrypt certificate for local nginx:"
echo "  $CERT_DIR/localhost.crt"
echo "  $CERT_DIR/localhost.key"
echo
echo "Add this to /etc/hosts if it is not already mapped:"
echo "  127.0.0.1 $DOMAIN"
echo
echo "Use these .env values for local HTTPS:"
echo "  KAKAO_REDIRECT_URI=https://$DOMAIN/login/oauth2/code/kakao"
echo "  FRONTEND_AUTH_SUCCESS_URL=https://$DOMAIN"
echo "  FRONTEND_AUTH_FAILURE_URL=https://$DOMAIN/login?error=oauth"
echo "  JWT_COOKIE_SECURE=true"
