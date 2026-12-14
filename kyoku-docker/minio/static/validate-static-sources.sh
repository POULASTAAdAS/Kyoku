#!/bin/sh
# Validates that all required static image source directories exist and contain at least one image file.
# Used both as a Docker Compose preflight gate before MinIO starts and inside setup-static-bucket.sh.
set -eu

SOURCE_DIR="${1:-/source}"
REQUIRED_FOLDERS="artistCover genreCover songCover"
ERRORS=""

for folder in $REQUIRED_FOLDERS; do
    dir="$SOURCE_DIR/$folder"
    if [ ! -d "$dir" ]; then
        ERRORS="${ERRORS}  - Missing directory: $dir
"
    elif [ -z "$(find "$dir" -type f ! -name '.DS_Store' ! -name '*.part' | head -n 1)" ]; then
        ERRORS="${ERRORS}  - Empty directory (no files found): $dir
"
    fi
done

if [ -n "$ERRORS" ]; then
    echo "[ERROR] Refusing to start MinIO: required static image source folders are missing or empty." >&2
    printf '%s' "$ERRORS" >&2
    echo "[INFO] Populate artistCover/, genreCover/, and songCover/ inside COMPRESSED_DATA_DIR (configured in kyoku-docker/.env) before starting MinIO." >&2
    exit 1
fi

echo "[OK] Static image source folders validated in $SOURCE_DIR ($REQUIRED_FOLDERS)."
