#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

cleanup() {
  echo "Stopping backend and frontend..."
  kill "${BACKEND_PID:-}" "${FRONTEND_PID:-}" 2>/dev/null || true
}
trap cleanup EXIT INT TERM

./start-backend.sh &
BACKEND_PID=$!

./start-frontend.sh &
FRONTEND_PID=$!

wait
