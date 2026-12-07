#!/bin/sh
set -eu
FLYWAY_PASSWORD=$(cat /run/secrets/oracle-owner)
export FLYWAY_PASSWORD
exec flyway migrate
