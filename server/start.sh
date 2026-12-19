#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

fail() { echo "[ERROR] $1" >&2; exit 1; }
command -v java >/dev/null 2>&1 || fail "Java was not found. Install Java 21."
JAVA_SPEC="$(java -XshowSettings:properties -version 2>&1 | awk -F'= ' '/java.specification.version =/ {print $2; exit}')"
[[ "$JAVA_SPEC" == "21" ]] || fail "Java 21 is required; detected: ${JAVA_SPEC:-unknown}"
[[ -f "paper-1.21.1.jar" ]] || fail "paper-1.21.1.jar is missing."
[[ -f "plugins/CITY-AWAKENING-0.9.12.jar" ]] || fail "CITY: AWAKENING plugin JAR is missing."
[[ -f "plugins/worldedit-bukkit-7.3.8.jar" ]] || fail "WorldEdit 7.3.8 is missing."
[[ -f "plugins/worldguard-bukkit-7.0.12.jar" ]] || fail "WorldGuard 7.0.12 is missing."
[[ -f "city_build/level.dat" && -f "city_build/region/r.0.0.mca" && -f "city_build/CITY-AWAKENING-GENERATED" ]] || fail "The city_build world data is incomplete."
[[ -f "resourcepacks/CITY-AWAKENING-ResourcePack.zip" ]] || fail "The resource pack ZIP is missing from resourcepacks/."
[[ -f "eula.txt" ]] || fail "eula.txt is missing."

if ! grep -Eiq '^[[:space:]]*eula[[:space:]]*=[[:space:]]*true[[:space:]]*$' eula.txt; then
  echo "Read the Minecraft EULA before accepting it: https://aka.ms/MinecraftEULA"
  read -r -p "Have you read and agree to the Minecraft EULA? Type YES to confirm: " answer
  [[ "${answer^^}" == "YES" ]] || fail "EULA not accepted; server will not start."
  printf 'eula=true\n' > eula.txt
fi

grep -Eiq '^[[:space:]]*eula[[:space:]]*=[[:space:]]*true[[:space:]]*$' eula.txt || fail "Could not verify eula=true."
echo "[OK] Local checks passed. Starting CITY: AWAKENING."
echo "[INFO] First Paper launch requires internet access to download the official Minecraft 1.21.1 server file."
exec java -Dfile.encoding=UTF-8 -Xms2G -Xmx6G -jar paper-1.21.1.jar --nogui
