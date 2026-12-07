#!/bin/sh
set -eu
umask 077

deploy_dir=$(CDPATH='' cd -- "$(dirname -- "$0")/.." && pwd)
compose() {
  docker compose --env-file "${DEPLOY_ENV_FILE:-$deploy_dir/.env}" -f "$deploy_dir/compose.yaml" "$@"
}

init_secrets() {
  secret_dir=$deploy_dir/.secrets
  if [ ! -d "$secret_dir" ]; then
    mkdir -m 700 -- "$secret_dir"
    for name in oracle-admin oracle-owner oracle-runtime; do
      openssl rand -hex 16 >"$secret_dir/$name"
      # Compose bind mounts preserve mode. The enclosing 0700 directory protects the files on the host.
      chmod 0444 "$secret_dir/$name"
    done
  fi
  for name in oracle-admin oracle-owner oracle-runtime; do
    test -s "$secret_dir/$name" || {
      printf 'Missing secret: %s\n' "$secret_dir/$name" >&2
      exit 1
    }
  done
}

transfer_cleanup() {
  compose exec -T db rm -f -- "/tmp/event-seat-transfer/$dump" "/tmp/event-seat-transfer/$dump.log" >/dev/null 2>&1 || true
  if [ -n "$temp" ]; then rm -f -- "$temp"; fi
}

case "${1:-}" in
  init)
    init_secrets
    ;;
  up)
    compose up -d --wait db
    compose run --build --rm --no-deps migrate
    compose up -d --wait app proxy
    ;;
  rollback)
    # APP_IMAGE must refer to a release compatible with the current schema.
    compose up -d --wait --no-deps app
    ;;
  seed)
    compose exec -T db sh /ops/oracle.sh seed <"$deploy_dir/../demo/boxing-night.sql"
    ;;
  grants)
    compose exec -T db sh /ops/oracle.sh grants
    ;;
  ca)
    attempts=0
    until compose exec -T proxy cat /data/caddy/pki/authorities/local/root.crt 2>/dev/null; do
      attempts=$((attempts + 1))
      if [ "$attempts" -ge 10 ]; then
        printf 'The Caddy local CA is unavailable. Check proxy logs and TLS_ISSUER.\n' >&2
        exit 1
      fi
      sleep 1
    done
    ;;
  backup)
    dest=${2:?Usage: deploy/scripts/ops.sh backup PATH_TO_NEW_DUMP}
    test ! -e "$dest" || {
      printf 'Backup already exists: %s\n' "$dest" >&2
      exit 1
    }
    temp=$(mktemp "$(dirname -- "$dest")/.oracle-export.XXXXXXXX")
    dump=$(openssl rand -hex 12).dmp
    trap transfer_cleanup EXIT
    trap 'exit 1' HUP INT TERM
    compose exec -T db sh /ops/oracle.sh export "$dump"
    compose exec -T db cat "/tmp/event-seat-transfer/$dump" >"$temp"
    test -s "$temp"
    # A hard link publishes the complete file without replacing an existing backup.
    ln -- "$temp" "$dest"
    printf 'Saved Oracle export to %s\n' "$dest"
    ;;
  restore)
    src=${2:?Usage: deploy/scripts/ops.sh restore PATH_TO_DUMP (use a new Compose project)}
    test -s "$src"
    compose up -d --wait db
    temp=''
    dump=$(openssl rand -hex 12).dmp
    trap transfer_cleanup EXIT
    trap 'exit 1' HUP INT TERM
    compose exec -T db sh /ops/oracle.sh prepare-import "$dump" <"$src"
    compose exec -T db sh /ops/oracle.sh import "$dump"
    ;;
  compose)
    shift
    compose "$@"
    ;;
  *)
    printf 'Usage: deploy/scripts/ops.sh {init|up|rollback|seed|grants|ca|backup FILE|restore FILE|compose ...}\n' >&2
    exit 2
    ;;
esac
