#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
umask 077
if [ -e .env ]; then
  echo ".env already exists; keeping local settings."
  exit 0
fi
spring_app_password=$(openssl rand -hex 16)
flyway_app_password=$(openssl rand -hex 16)
oracle_password=$(openssl rand -hex 16)
set -C
sed -e "s/^SPRING_APP_PASSWORD=$/SPRING_APP_PASSWORD=$spring_app_password/" \
  -e "s/^FLYWAY_APP_PASSWORD=$/FLYWAY_APP_PASSWORD=$flyway_app_password/" \
  -e "s/^ORACLE_PASSWORD=$/ORACLE_PASSWORD=$oracle_password/" .env.example >.env
