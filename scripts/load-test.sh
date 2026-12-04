#!/usr/bin/env bash
# Sends many POST /short-url requests in parallel and prints a status-code summary.
# Usage: scripts/load-test.sh [url] [total] [concurrency]
# Example: scripts/load-test.sh http://localhost:8087/short-url 10000 50
set -euo pipefail

URL="${1:-http://localhost:8087/short-url}"
TOTAL="${2:-10000}"
CONCURRENCY="${3:-50}"

send_one() {
  local i="$1"
  curl -s -o /dev/null -w '%{http_code}\n' \
    -X POST "$URL" \
    -H 'Content-Type: application/json' \
    -d "{\"url\": \"https://example.com/load/${i}\"}" || echo "000"
}
export -f send_one
export URL

start=$(date +%s.%N)
seq 1 "$TOTAL" | xargs -P "$CONCURRENCY" -I{} bash -c 'send_one "$1"' _ {} \
  | sort | uniq -c
end=$(date +%s.%N)

echo "Sent ${TOTAL} requests with concurrency ${CONCURRENCY} in $(awk -v s="$start" -v e="$end" 'BEGIN { printf "%.2f", e - s }') s"
