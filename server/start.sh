#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
command -v java >/dev/null 2>&1 || { echo "Java 21 is required."; exit 1; }
grep -qi '^eula=true' eula.txt || { echo "Read and accept the Minecraft EULA first."; exit 1; }
exec java -Xms2G -Xmx6G -jar paper-1.21.1.jar --nogui
