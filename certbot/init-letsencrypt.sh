#!/bin/bash
# init-letsencrypt.sh
#
# First-time Let's Encrypt certificate setup.
#
# Problem: nginx needs a certificate to start, but Certbot needs nginx running
# to serve the ACME challenge. We break the chicken-and-egg cycle by:
#   1. Creating a temporary self-signed certificate so nginx can start.
#   2. Starting only the nginx container.
#   3. Running Certbot to obtain the real certificate via the webroot challenge.
#   4. Reloading nginx so it picks up the new certificate.
#
# Run once on a fresh server AFTER the first CI/CD pipeline has completed,
# so that the nginx image exists in the container registry.
# After this, the certbot container in docker-compose handles renewals automatically.
#
# Usage: ./init-letsencrypt.sh

set -e

DOMAIN="artcollection.marianbohm.dev"
EMAIL="bohm.marian71@gmail.com"
LIVE_DIR="./certbot/conf/live/$DOMAIN"

# ── Sanity check ──────────────────────────────────────────────────────────────

if [ ! -f ".env" ]; then
  echo "Error: .env file not found. Run this script from the project root (~app/)."
  exit 1
fi

if [ -d "$LIVE_DIR" ]; then
  echo "Certificate directory already exists at $LIVE_DIR."
  echo "If you want to re-issue, remove it first: rm -rf $LIVE_DIR"
  exit 0
fi

# ── 1. Create temporary self-signed certificate ───────────────────────────────
# nginx refuses to start if ssl_certificate path doesn't exist.
# We put a dummy cert at the same path so nginx can boot.

echo "### Creating temporary self-signed certificate ..."
mkdir -p "$LIVE_DIR"
openssl req -x509 -nodes -newkey rsa:2048 -days 1 \
  -keyout "$LIVE_DIR/privkey.pem" \
  -out    "$LIVE_DIR/fullchain.pem" \
  -subj   "/CN=$DOMAIN"

# ── 2. Start nginx ────────────────────────────────────────────────────────────

echo "### Starting nginx ..."
docker compose up -d nginx

echo "### Waiting for nginx to be ready ..."
sleep 3

# ── 3. Obtain the real certificate ───────────────────────────────────────────

echo "### Requesting certificate from Let's Encrypt ..."
docker compose run --rm --entrypoint certbot certbot certonly \
  --webroot \
  --webroot-path /var/www/certbot \
  --email "$EMAIL" \
  --agree-tos \
  --no-eff-email \
  -d "$DOMAIN"

# ── 4. Reload nginx with the real certificate ─────────────────────────────────

echo "### Reloading nginx ..."
docker compose exec nginx nginx -s reload

echo ""
echo "Done. Certificate issued for $DOMAIN."
echo "The certbot container will renew it automatically every 12 hours."
echo ""
echo "Start the full stack:"
echo "  docker compose up -d"
