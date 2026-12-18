#!/usr/bin/env sh
# Zero-Node local launcher for macOS, Linux, and Android Termux.
# Prefers localhost HTTP if Python or BusyBox is present (unlocks File System Access handles & OAuth),
# and falls back to opening offline/ExamSet-Standalone.html directly in browser.

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
REPO_ROOT="$(CDPATH= cd -- "$SCRIPT_DIR/.." && pwd)"
STANDALONE="$SCRIPT_DIR/ExamSet-Standalone.html"
PORT=4173

# [DEPRECATED 2026-12-12] Reason: Checking dist/ before ExamSet-Standalone.html caused launch-local.sh to serve dev dist/ instead of standalone offline HTML after build:all. Restore if: serving dist/ by default is required.
# if [ -d "$REPO_ROOT/dist" ]; then
#   SERVE_DIR="$REPO_ROOT/dist"
#   ENTRY_URL="http://127.0.0.1:$PORT/"
# else
#   SERVE_DIR="$SCRIPT_DIR"
#   ENTRY_URL="http://127.0.0.1:$PORT/ExamSet-Standalone.html"
# fi
if [ "${1:-}" = "--dist" ] && [ -d "$REPO_ROOT/dist" ]; then
  SERVE_DIR="$REPO_ROOT/dist"
  ENTRY_URL="http://127.0.0.1:$PORT/"
  ENTRY_PATH="/"
elif [ -f "$STANDALONE" ]; then
  SERVE_DIR="$SCRIPT_DIR"
  ENTRY_URL="http://127.0.0.1:$PORT/ExamSet-Standalone.html"
  ENTRY_PATH="/ExamSet-Standalone.html"
elif [ -d "$REPO_ROOT/dist" ]; then
  SERVE_DIR="$REPO_ROOT/dist"
  ENTRY_URL="http://127.0.0.1:$PORT/"
  ENTRY_PATH="/"
else
  echo "Missing $STANDALONE. Run 'npm run build:offline' first." >&2
  exit 1
fi

BIND_HOST="${HOST:-0.0.0.0}"

if command -v python3 >/dev/null 2>&1; then
  echo "Serving ExamSet on $ENTRY_URL (bound to $BIND_HOST:$PORT; Press Ctrl+C to stop)"
  if command -v hostname >/dev/null 2>&1; then
    LAN_IP="$(hostname -I 2>/dev/null | awk '{print $1}')"
    if [ -n "$LAN_IP" ]; then
      echo "Android Wi-Fi URL: http://$LAN_IP:$PORT$ENTRY_PATH"
    fi
  fi
  if command -v termux-open-url >/dev/null 2>&1; then
    (sleep 1 && termux-open-url "$ENTRY_URL") &
  elif command -v am >/dev/null 2>&1; then
    (sleep 1 && am start -a android.intent.action.VIEW -d "$ENTRY_URL" >/dev/null 2>&1) &
  elif command -v xdg-open >/dev/null 2>&1; then
    (sleep 1 && xdg-open "$ENTRY_URL") &
  elif command -v open >/dev/null 2>&1; then
    (sleep 1 && open "$ENTRY_URL") &
  fi
  exec python3 -m http.server "$PORT" --bind "$BIND_HOST" --directory "$SERVE_DIR"
elif command -v busybox >/dev/null 2>&1; then
  echo "Serving ExamSet via BusyBox on $ENTRY_URL (bound to $BIND_HOST:$PORT)"
  exec busybox httpd -f -p "$BIND_HOST:$PORT" -h "$SERVE_DIR"
elif command -v node >/dev/null 2>&1 && [ -f "$REPO_ROOT/scripts/offline-server.mjs" ]; then
  exec node "$REPO_ROOT/scripts/offline-server.mjs"
else
  echo "Open this standalone offline file in any browser:"
  echo "$STANDALONE"
fi
