#!/usr/bin/env bash
# VibeCraft launcher - builds the mod and starts a client with it installed.
set -euo pipefail

cd "$(dirname "$0")"

if [[ "${1:-}" == "--server" ]]; then
	echo "Starting VibeCraft dedicated server..."
	exec ./gradlew runServer --console=plain
fi

echo "Starting VibeCraft client..."
exec ./gradlew runClient --console=plain