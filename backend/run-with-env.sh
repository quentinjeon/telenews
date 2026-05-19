#!/usr/bin/env bash
# bootRun wrapper that sources ../env so .env-driven config (APP_PORT, DB creds) is honored.
set -euo pipefail
cd "$(dirname "$0")"
if [ -f ../.env ]; then
  set -a
  # shellcheck disable=SC1091
  . ../.env
  set +a
fi
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home}"
exec ./gradlew bootRun "$@"
