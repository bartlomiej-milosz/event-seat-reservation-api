#!/bin/sh
set -eu

image=${1:?Usage: deploy/scripts/scan-image.sh IMAGE}
trivy_image=aquasec/trivy:0.76.2@sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb
scan_dir=$(mktemp -d)
trap 'rm -rf -- "$scan_dir"' EXIT
trap 'exit 1' HUP INT TERM

docker image save -o "$scan_dir/image.tar" "$image"
# The temporary archive is private to the user running this script.
docker run --rm --user "$(id -u):$(id -g)" --cap-drop ALL --security-opt no-new-privileges \
  -v "$scan_dir:/scan:ro" "$trivy_image" image --cache-dir /tmp/trivy-cache --input /scan/image.tar \
  --scanners vuln --severity "${TRIVY_SEVERITY:-HIGH,CRITICAL}" --format table --exit-code 0 --timeout 5m
