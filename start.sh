#!/usr/bin/env bash
set -euo pipefail

# Always run from the project root (works when double-clicked from Finder/File Manager)
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=========================================="
echo "  CricAuction Backbone — One-Click Start"
echo "=========================================="
echo ""

# 1. Create .env from .env.example on first run
if [ ! -f ".env" ] && [ -f ".env.example" ]; then
  cp ".env.example" ".env"
  if command -v openssl >/dev/null 2>&1; then
    GENERATED_SECRET="$(openssl rand -hex 32)"
    awk -v secret="$GENERATED_SECRET" '
      /^JWT_SECRET=/ { print "JWT_SECRET=" secret; next }
      { print }
    ' ".env" > ".env.tmp" && mv ".env.tmp" ".env"
  fi
  echo "[OK] Created .env from .env.example"
fi

# 2. Ensure Docker CLI is installed
if ! command -v docker >/dev/null 2>&1; then
  echo "[ERROR] Docker is not installed."
  echo "Install Docker Desktop from: https://www.docker.com/products/docker-desktop/"
  exit 1
fi

# 3. Ensure Docker daemon is running (auto-launch Docker Desktop on macOS if available)
if ! docker info >/dev/null 2>&1; then
  if [ "$(uname -s)" = "Darwin" ] && [ -d "/Applications/Docker.app" ]; then
    echo "[INFO] Starting Docker Desktop..."
    open -a Docker
    for _ in $(seq 1 45); do
      if docker info >/dev/null 2>&1; then
        break
      fi
      sleep 2
    done
  fi
fi

if ! docker info >/dev/null 2>&1; then
  echo "[ERROR] Docker daemon is not running. Please start Docker Desktop and try again."
  exit 1
fi

# 4. Select Docker Compose command (v2 preferred, v1 fallback)
if docker compose version >/dev/null 2>&1; then
  COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  COMPOSE=(docker-compose)
else
  echo "[ERROR] Docker Compose is not available. Please update Docker Desktop."
  exit 1
fi

# 5. Read APP_PORT from .env (default 8080) without executing .env
APP_PORT="8080"
if [ -f ".env" ]; then
  ENV_PORT="$(grep -E '^APP_PORT=' .env | tail -n 1 | cut -d '=' -f2- | tr -d '[:space:]"'\''' || true)"
  if [ -n "$ENV_PORT" ]; then
    APP_PORT="$ENV_PORT"
  fi
fi

# 6. Build and start containers
echo "[INFO] Building and starting PostgreSQL + CricAuction API..."
"${COMPOSE[@]}" up --build -d

# 7. Wait for application health endpoint
HEALTH_URL="http://localhost:${APP_PORT}/swagger-ui/index.html"
SWAGGER_URL="http://localhost:${APP_PORT}/swagger-ui.html"
echo ""
printf "[INFO] Waiting for CricAuction API to become ready (first run compiles the app & runs migrations)"

READY=0
for _ in $(seq 1 90); do
  if curl -fsS "$HEALTH_URL" >/dev/null 2>&1; then
    READY=1
    break
  fi
  printf "."
  sleep 2
done
echo ""

if [ "$READY" -ne 1 ]; then
  echo ""
  echo "[WARN] API did not respond within 180 seconds. Recent logs:"
  "${COMPOSE[@]}" logs --tail=40 app || true
  exit 1
fi

echo ""
echo "=========================================="
echo "  CricAuction Backbone is LIVE!"
echo "=========================================="
echo "  API Base     : http://localhost:${APP_PORT}/api/v1"
echo "  Swagger UI   : ${SWAGGER_URL}"
echo "  OpenAPI JSON : http://localhost:${APP_PORT}/v3/api-docs"
echo "  WS Auction   : ws://localhost:${APP_PORT}/ws/v1/auction"
echo "  WS Matches   : ws://localhost:${APP_PORT}/ws/v1/matches"
echo ""
echo "  Stop         : ${COMPOSE[*]} down"
echo "  Logs         : ${COMPOSE[*]} logs -f app"
echo "=========================================="

# 8. Open Swagger UI in the default browser
if [ "$(uname -s)" = "Darwin" ] && command -v open >/dev/null 2>&1; then
  open "$SWAGGER_URL" || true
elif command -v xdg-open >/dev/null 2>&1; then
  xdg-open "$SWAGGER_URL" >/dev/null 2>&1 || true
fi
