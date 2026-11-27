#!/usr/bin/env bash
# Restarts OpenPencil when it has hung or dropped its documents, then reopens the design file.
# Anything not yet saved is lost, so save often (save.mjs).
# Usage: bash design/tools/recover.sh   (from the repo root; OP_FILE as for the other scripts)
set -uo pipefail
cd "$(dirname "$0")/../.."
FILE="${OP_FILE:-design/phone2.fig}"
# macOS has no `timeout` without coreutils: fall back to gtimeout, then perl's alarm
if ! command -v timeout >/dev/null; then
  if command -v gtimeout >/dev/null; then timeout() { gtimeout "$@"; }
  else timeout() { perl -e 'alarm shift; exec @ARGV' "$@"; }; fi
fi

# Healthy means it answers within 25s and has the file open
healthy() {
  timeout 25 node design/tools/mcp.mjs '[{"name":"list_documents","arguments":{}}]' 2>/dev/null |
    grep -q "\"path\": \"$(pwd)/$FILE\""
}

# Right after a (re)start the first page reads time out: keep reading until one answers
docid() {
  timeout 25 node design/tools/mcp.mjs '[{"name":"list_documents","arguments":{}}]' 2>/dev/null |
    grep -B1 "\"path\": \"$(pwd)/$FILE\"" | grep -o '"id": "[^"]*"'
}
# ...and a freshly reopened file can close again within seconds: wait until it stays open
settle() {
  local id
  for _ in $(seq 1 6); do
    id=$(docid)
    sleep 10
    [ -n "$id" ] && [ "$id" = "$(docid)" ] && break
    healthy || timeout 40 node design/tools/mcp.mjs "[{\"name\":\"open_document\",\"arguments\":{\"path\":\"$(pwd)/$FILE\"}}]" >/dev/null 2>&1
  done
  warm
}
warm() {
  for _ in $(seq 1 12); do
    timeout 30 node design/tools/mcp.mjs '[{"name":"list_pages","arguments":{}}]' 2>/dev/null |
      grep -q '"pages"' && return 0
    sleep 5
  done
  return 1
}

if healthy; then
  warm || echo "warning: the file is open but page reads still time out; wait a minute"
  echo "OpenPencil is healthy, with $FILE open"
  exit 0
fi

# Answering but the file closed (it does this unprompted): reopening is faster than a restart
if timeout 25 node design/tools/mcp.mjs '[{"name":"list_documents","arguments":{}}]' 2>/dev/null | grep -q '"documents"'; then
  echo "OpenPencil is up but dropped $FILE: reopening it"
  timeout 40 node design/tools/mcp.mjs "[{\"name\":\"open_document\",\"arguments\":{\"path\":\"$(pwd)/$FILE\"}}]" >/dev/null 2>&1
  for _ in $(seq 1 12); do healthy && break; sleep 5; done
  if healthy && settle; then
    echo "recovered: $FILE reopened (saved $(stat -f %Sm "$FILE"))"
    exit 0
  fi
fi

echo "OpenPencil isn't answering or has dropped $FILE: restarting it"
timeout 20 osascript -e 'tell application "OpenPencil" to quit' >/dev/null 2>&1
for _ in $(seq 1 10); do pgrep -x OpenPencil >/dev/null || break; sleep 2; done
if pgrep -x OpenPencil >/dev/null; then
  echo "it didn't quit; force quitting"
  pkill -x OpenPencil
  sleep 3
fi

open -a OpenPencil
# Wait for its MCP server to answer, then open the file (doc.mjs opens it on the first call)
for _ in $(seq 1 30); do
  timeout 15 node design/tools/mcp.mjs '[{"name":"list_documents","arguments":{}}]' >/dev/null 2>&1 && break
  sleep 3
done
# Open the file, retrying: a request sent while the app is still starting can be dropped
for attempt in 1 2 3; do
  timeout 40 node design/tools/mcp.mjs "[{\"name\":\"open_document\",\"arguments\":{\"path\":\"$(pwd)/$FILE\"}}]" >/dev/null 2>&1
  for _ in $(seq 1 12); do
    healthy && break 2
    sleep 5
  done
  echo "not open yet (attempt $attempt); retrying"
done

if healthy; then
  settle || echo "warning: the file is open but page reads still time out; wait a minute"
  echo "recovered: OpenPencil restarted with $FILE open (saved $(stat -f %Sm "$FILE"))"
else
  echo "NOT RECOVERED: OpenPencil restarted but $FILE isn't open. Stop and report."
  exit 1
fi
