#!/bin/sh
set -eu

script_dir=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
url=${1:?Usage: deploy/scripts/smoke.sh HTTPS_URL [CA_CERT]}
ca=${2:-}
case "$url" in https://*) ;; *)
  printf 'Use an HTTPS URL.\n' >&2
  exit 2
  ;;
esac

request() {
  if [ -n "$ca" ]; then set -- --cacert "$ca" "$@"; fi
  curl --silent --show-error --max-time 10 "$@"
}

expect() {
  expected=$1
  shift
  actual=$(request --output /dev/null --write-out '%{http_code}' "$@")
  if [ "$expected" != "$actual" ]; then
    printf 'Expected HTTP %s, got %s for %s\n' "$expected" "$actual" "$*" >&2
    exit 1
  fi
  printf 'HTTP %s %s\n' "$actual" "$*"
}

request --fail --retry 5 --retry-connrefused --retry-all-errors --output /dev/null "$url/api/events"
expect 200 "$url/api/events"
expect 200 --head "$url/api/events"
if [ -n "${SMOKE_EVENT_ID:-}" ]; then
  expect 200 "$url/api/events/$SMOKE_EVENT_ID/seats"
fi
expect 405 --request POST "$url/api/events"
expect 404 "$url/docs"
expect 404 "$url/v3/api-docs"

for path in /docs /v3/api-docs; do
  status=$("$script_dir/ops.sh" compose exec -T app curl -sS -o /dev/null -w '%{http_code}' "http://127.0.0.1:8080$path")
  test "$status" = 404 || {
    printf 'Spring returned HTTP %s for %s\n' "$status" "$path" >&2
    exit 1
  }
done
for service_port in 'app 8080' 'db 1521'; do
  service=${service_port% *}
  port=${service_port#* }
  test -n "$("$script_dir/ops.sh" compose ps --status running -q "$service")"
  if "$script_dir/ops.sh" compose port "$service" "$port" 2>/dev/null | grep -q .; then
    printf 'Unexpected host port for %s\n' "$service" >&2
    exit 1
  fi
done
printf 'Spring documentation endpoints are disabled and backend ports are unpublished.\n'
