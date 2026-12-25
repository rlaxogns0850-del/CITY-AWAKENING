#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

fail() { echo "[ERROR] $1" >&2; exit 1; }
command -v java >/dev/null 2>&1 || fail "Java was not found. Install Java 21."
JAVA_SPEC="$(java -XshowSettings:properties -version 2>&1 | awk -F'= ' '/java.specification.version =/ {print $2; exit}')"
[[ "$JAVA_SPEC" == "21" ]] || fail "Java 21 is required; detected: ${JAVA_SPEC:-unknown}"
[[ -f "paper-1.21.1.jar" ]] || fail "paper-1.21.1.jar is missing."
[[ -f "plugins/CITY-AWAKENING-0.11.0.jar" ]] || fail "CITY: AWAKENING plugin 0.11.0 is missing."
[[ -f "plugins/worldedit-bukkit-7.3.8.jar" ]] || fail "WorldEdit 7.3.8 is missing."
[[ -f "plugins/worldguard-bukkit-7.0.12.jar" ]] || fail "WorldGuard 7.0.12 is missing."
[[ -f "city_build/level.dat" && -d "city_build/region" && -f "city_build/CITY-AWAKENING-GENERATED" ]] || fail "The 448x448 complete-district-rebuild city_build world is incomplete."
grep -q 'human-scale-parcel-plan-448x448' city_build/CITY-AWAKENING-GENERATED || fail "The city_build world uses an older building layout; replace it with the v0.13.0 site-plan world."
[[ -f "city_lobby/level.dat" && -d "city_lobby/region" && -f "city_lobby/CITY-LOBBY-GENERATED" ]] || fail "The floating city_lobby world is incomplete; extract the complete v0.11.0 server pack."
grep -q 'floating lobby v0.11.0' city_lobby/CITY-LOBBY-GENERATED || fail "The city_lobby world uses an older layout; replace it with the v0.11.0 city_lobby folder."
if [[ ! -f "resourcepacks/CITY-AWAKENING-ResourcePack.zip" && -f "CITY-AWAKENING-ResourcePack-v0.11.0.zip" ]]; then
  mkdir -p resourcepacks
  cp "CITY-AWAKENING-ResourcePack-v0.11.0.zip" "resourcepacks/CITY-AWAKENING-ResourcePack.zip"
fi
[[ -f "resourcepacks/CITY-AWAKENING-ResourcePack.zip" ]] || fail "The resource pack ZIP is missing."
[[ -f "eula.txt" ]] || fail "eula.txt is missing."

if ! grep -Eiq '^[[:space:]]*eula[[:space:]]*=[[:space:]]*true[[:space:]]*$' eula.txt; then
  echo "Read the Minecraft EULA before accepting it: https://aka.ms/MinecraftEULA"
  read -r -p "Have you read and agree to the Minecraft EULA? Type YES to confirm: " answer
  [[ "${answer^^}" == "YES" ]] || fail "EULA not accepted; server will not start."
  printf 'eula=true\n' > eula.txt
fi
grep -Eiq '^[[:space:]]*eula[[:space:]]*=[[:space:]]*true[[:space:]]*$' eula.txt || fail "Could not verify eula=true."

echo "[OK] All checks passed. Starting CITY: AWAKENING v0.11.0."
exec java -Dfile.encoding=UTF-8 -Xms2G -Xmx6G -jar paper-1.21.1.jar --nogui
