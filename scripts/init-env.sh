#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
umask 077
if [ -e .env ]; then
    echo ".env already exists; keeping local settings."
    exit 0
fi
password=$(openssl rand -hex 16)
admin_password=$(openssl rand -hex 16)
set -C
sed -e "s/^DB_PASSWORD=$/DB_PASSWORD=$password/" \
    -e "s/^ORACLE_ADMIN_PASSWORD=$/ORACLE_ADMIN_PASSWORD=$admin_password/" .env.example > .env
