#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "$0")/../../.." && pwd)"
DOCKER_DIR="$REPO_ROOT/kyoku-docker"

cd "$DOCKER_DIR"
set -a
source .env
set +a

if [ "${SKIP_CLEAN:-0}" != "1" ]; then
  echo "[0/4] Cleaning macOS AppleDouble (._*) metadata files in $COMPRESSED_DATA_DIR..."
  find "$COMPRESSED_DATA_DIR" -name '._*' -delete
fi

echo "[1/4] Starting kyoku-file-minio (data: $MINIO_DATA_DIR/file)..."
docker compose up -d --force-recreate --wait kyoku-file-minio

echo "[2/4] Running kyoku-static-setup (source: $COMPRESSED_DATA_DIR -> bucket: ${STATIC_BUCKET:-cdn})..."
docker compose run --rm kyoku-static-setup

if [ -d "$REPO_ROOT/file/src/main/resources/static" ]; then
  echo "[3/4] Uploading static HTML/logos to ${STATIC_BUCKET:-cdn}/static/..."
  docker run --rm --network host \
    -v "$REPO_ROOT/file/src/main/resources/static:/src:ro" \
    -e U="$MINIO_FILE_ROOT_USER" \
    -e PW="$MINIO_FILE_ROOT_PASSWORD" \
    -e BUCKET="${STATIC_BUCKET:-cdn}" \
    --entrypoint /bin/sh cgr.dev/chainguard/minio-client:latest-dev -c '
      mc alias set k http://localhost:1080 "$U" "$PW" >/dev/null
      for f in /src/*; do
        [ -f "$f" ] || continue
        case "$f" in
          *.html) t="text/html; charset=UTF-8" ;;
          *.png)  t="image/png" ;;
          *.webp) t="image/webp" ;;
          *)      t="application/octet-stream" ;;
        esac
        mc cp --attr "Content-Type=$t" "$f" "k/$BUCKET/static/" >/dev/null
      done
    '
else
  echo "[3/4] Skipping static HTML/logos (file/src/main/resources/static not found)"
fi

echo "[4/4] Starting kyoku-static-nginx (cache: $NGINX_CACHE_DIR)..."
docker compose up -d --force-recreate kyoku-static-nginx

echo ""
echo "=== Verification ==="
printf "MinIO live        : %s\n" "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:1080/minio/health/live)"
printf "MinIO public obj  : %s\n" "$(curl -s -o /dev/null -w '%{http_code}' "http://localhost:1080/${STATIC_BUCKET:-cdn}/genre/Jazz/Jazz_1.webp")"
printf "MinIO list denied : %s\n" "$(curl -s -o /dev/null -w '%{http_code}' "http://localhost:1080/${STATIC_BUCKET:-cdn}/")"
printf "Nginx 1st req     : %s\n" "$(curl -sI http://localhost:1084/genre/Jazz/Jazz_1.webp | grep -iE '^(HTTP/|X-Cache-Status:)' | tr '\r\n' ' ')"
printf "Nginx 2nd req     : %s\n" "$(curl -sI http://localhost:1084/genre/Jazz/Jazz_1.webp | grep -iE '^(HTTP/|X-Cache-Status:)' | tr '\r\n' ' ')"
echo "[DONE]"
