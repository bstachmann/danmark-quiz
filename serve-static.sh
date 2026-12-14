#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SITE_DIR="$ROOT_DIR/build/static-site"
PORT="${PORT:-4000}"
FORCE_BUILD=false

for arg in "$@"; do
  case "$arg" in
    --build|-b)
      FORCE_BUILD=true
      ;;
    --help|-h)
      echo "Usage: $0 [--build]"
      echo "Hosts the generated static Danmark Quiz site locally on http://localhost:${PORT}."
      echo "Options:"
      echo "  --build, -b   Rebuild the static site with Gradle before serving."
      echo "Environment:"
      echo "  PORT          Override the listening port (default: 4000)."
      exit 0
      ;;
    *)
      echo "Unknown option: $arg" >&2
      exit 1
      ;;
  esac
done

if [[ "$FORCE_BUILD" == "true" || ! -f "$SITE_DIR/index.html" ]]; then
  echo "Generating static site with Gradle..."
  "$ROOT_DIR/gradlew" -p "$ROOT_DIR" generateStaticSite
fi

echo "Serving Danmark Quiz static site from $SITE_DIR"
echo "  Quiz:    http://localhost:${PORT}/"
echo "  Credits: http://localhost:${PORT}/credits.html"
echo "Press Ctrl+C to stop."

if command -v jwebserver >/dev/null 2>&1; then
  exec jwebserver -b 0.0.0.0 -p "$PORT" -d "$SITE_DIR"
elif command -v python3 >/dev/null 2>&1 && python3 -c "import http.server" >/dev/null 2>&1; then
  exec python3 -m http.server "$PORT" --bind 0.0.0.0 --directory "$SITE_DIR"
else
  echo "Error: neither jwebserver (JDK 18+) nor python3 with http.server was found." >&2
  exit 1
fi
