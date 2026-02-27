#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"

usage() {
  cat <<'EOF'
Generate simple traffic against the app: 1 request per second.

Usage:
  ./simulate-traffic.sh [--base-url URL]

Example:
  ./simulate-traffic.sh --base-url http://localhost:8080

Stop with Ctrl+C.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --base-url)
      BASE_URL="$2"
      shift 2
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Invalid argument: $1" >&2
      usage
      exit 1
      ;;
  esac
done

if ! command -v curl >/dev/null 2>&1; then
  echo "curl not found in PATH." >&2
  exit 1
fi

endpoints=(
  "/lab/business/checkout?channel=web&paymentMethod=pix"
  "/lab/latency?profile=random"
  "/lab/errors?mode=random"
)

i=0
echo "Starting simple traffic on $BASE_URL (1 req/s)."
while true; do
  endpoint="${endpoints[$((i % ${#endpoints[@]}))]}"
  url="$BASE_URL$endpoint"

  code="$(curl -sS -o /dev/null -w '%{http_code}' --max-time 10 "$url" || true)"
  [[ -z "$code" ]] && code="000"

  printf '%s %s %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$code" "$endpoint"

  i=$((i + 1))
  sleep 1
done
