#!/usr/bin/env bash
#
# Copyright (c) 2026 The Latte Project
# SPDX-License-Identifier: MIT
#
# Starts the functional-test FusionAuth and waits until its kickstart has finished. Safe to rerun: an existing stack
# is removed first so every run starts from the same data.
set -euo pipefail

cd "$(dirname "$0")"
url=http://localhost:9015
key=functional-0b9c1f6e-7a44-4c52-9d0e-not-for-prod
admin=f0000000-0000-4000-8000-000000000002

docker compose down --volumes --remove-orphans >/dev/null 2>&1 || true
docker compose up --detach --quiet-pull

# The admin user is the last thing the kickstart creates, so its presence means the kickstart is done.
for _ in $(seq 1 150); do
  status=$(curl --silent --max-time 2 --output /dev/null --write-out '%{http_code}' --header "Authorization: $key" "$url/api/user/$admin" || true)
  if [ "$status" = 200 ]; then
    echo "FusionAuth is ready at $url"
    exit 0
  fi
  sleep 2
done

echo "FusionAuth did not become ready at $url within 5 minutes" >&2
docker compose logs --tail 40 fusionauth >&2
exit 1
