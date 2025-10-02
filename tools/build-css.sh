#!/usr/bin/env sh
# Compiles the Tailwind source into src/main/resources/static/css/app.css.
#
# Uses the Tailwind standalone CLI (a single binary, no Node toolchain). The compiled
# stylesheet is committed, so neither the Docker build nor a plain `mvn package` needs
# this script - run it only after changing src/main/tailwind/app.css or the templates.
#
#   ./tools/build-css.sh          one-off build
#   ./tools/build-css.sh --watch  rebuild as you edit
set -eu
cd "$(dirname "$0")/.."

BIN="tools/tailwindcss"
VERSION="v4.3.3"

if [ ! -x "$BIN" ]; then
  case "$(uname -s)-$(uname -m)" in
    Darwin-arm64)  ASSET=tailwindcss-macos-arm64 ;;
    Darwin-x86_64) ASSET=tailwindcss-macos-x64 ;;
    Linux-aarch64) ASSET=tailwindcss-linux-arm64 ;;
    Linux-x86_64)  ASSET=tailwindcss-linux-x64 ;;
    *) echo "No Tailwind CLI build for $(uname -s)-$(uname -m)." >&2; exit 1 ;;
  esac
  echo "Downloading Tailwind CLI $VERSION ($ASSET)..."
  curl -sSL -o "$BIN" \
    "https://github.com/tailwindlabs/tailwindcss/releases/download/$VERSION/$ASSET"
  chmod +x "$BIN"
fi

exec "$BIN" -i src/main/tailwind/app.css -o src/main/resources/static/css/app.css --minify "$@"
