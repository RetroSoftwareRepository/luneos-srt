#!/usr/bin/env bash
# Extracts the Open Surface RT 6.4 kernel/modules archive into ./prebuilt
# Usage:
#   ./scripts/extract-prebuilt.sh /path/to/surface-rt-6.4-kernel-inc-modules.zip

set -euo pipefail

ZIP_PATH="${1:-}"
DEST="$(cd "$(dirname "$0")/.." && pwd)/prebuilt"

if [ -z "$ZIP_PATH" ] || [ ! -f "$ZIP_PATH" ]; then
  echo "Usage: $0 /path/to/surface-rt-6.4-kernel-inc-modules.zip" >&2
  exit 1
fi

mkdir -p "$DEST"
unzip -o "$ZIP_PATH" -d "$DEST"

echo "Extracted to: $DEST"
ls -lh "$DEST"
