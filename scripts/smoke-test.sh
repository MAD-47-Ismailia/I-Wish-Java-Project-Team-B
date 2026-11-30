#!/usr/bin/env bash
# Smoke test: start the server headless, wait for its port, then launch the
# JavaFX client on a virtual display in smoke mode. The client loads its first
# screen, connects to the server, and exits 0 (or 1 on failure).
set -euo pipefail

PORT="${IWISH_PORT:-5005}"
DB_DIR="${RUNNER_TEMP:-$(mktemp -d)}/iwish-smoke-db"
SERVER_JAR="server/target/iwish-server.jar"
CLIENT_JAR="client/target/iwish-client.jar"

[ -f "$SERVER_JAR" ] || { echo "Missing $SERVER_JAR - did the build run?"; exit 1; }
[ -f "$CLIENT_JAR" ] || { echo "Missing $CLIENT_JAR - did the build run?"; exit 1; }

echo ">> Starting server on port $PORT (db: $DB_DIR)"
java -jar "$SERVER_JAR" --headless --port "$PORT" --db "$DB_DIR" > smoke-server.log 2>&1 &
SERVER_PID=$!
trap 'kill "$SERVER_PID" 2>/dev/null || true' EXIT

for i in $(seq 1 30); do
  if (echo > "/dev/tcp/127.0.0.1/$PORT") 2>/dev/null; then
    echo ">> Server is listening (after ${i}s)"
    break
  fi
  if ! kill -0 "$SERVER_PID" 2>/dev/null; then
    echo "!! Server process died during startup:"; cat smoke-server.log; exit 1
  fi
  sleep 1
done
(echo > "/dev/tcp/127.0.0.1/$PORT") 2>/dev/null || {
  echo "!! Server never opened port $PORT:"; cat smoke-server.log; exit 1; }

echo ">> Launching client in smoke mode"
timeout 60 xvfb-run -a java \
  -Diwish.smoke=true \
  -Diwish.server="127.0.0.1:$PORT" \
  -Dprism.order=sw \
  -jar "$CLIENT_JAR" 2>&1 | tee smoke-client.log

echo ">> Smoke test passed"
