#!/bin/bash
# Boots a real Fabric 26.2 server (not the dev run) with the built jar, Fabric API and Moog's Structure Lib, and checks it
# starts: the dev runs can't catch what only a real install does (e.g. injected interfaces missing at run time).
# Usage: tools/port/prod_server_test.sh [work dir]   (needs network for the Fabric server launcher and Fabric API)
set -e
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
DIR=${1:-$ROOT/build/prod-server}
FABRIC_API=$(sed -n 's/^fabric_api_version=//p' "$ROOT/gradle.properties")
LOADER=$(sed -n 's/^loader_version=//p' "$ROOT/gradle.properties")
mkdir -p "$DIR/mods" && cd "$DIR"
[ -f server.jar ] || curl -sf -o server.jar "https://meta.fabricmc.net/v2/versions/loader/26.2/$LOADER/1.1.0/server/jar"
[ -f mods/fabric-api.jar ] || curl -sf -o mods/fabric-api.jar "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$FABRIC_API/fabric-api-$FABRIC_API.jar"
cp "$ROOT"/libs/MoogsStructureLib-*.jar mods/
rm -f mods/MoogsPaths-*.jar
rm -f mods/wildminds-*.jar && cp "$(ls -t "$ROOT"/build/libs/wildminds-*.jar | head -1)" mods/
echo "eula=true" > eula.txt
printf 'online-mode=false\nlevel-type=minecraft\\:flat\n' > server.properties
rm -rf world
( timeout 300 java -Xmx3G -jar server.jar nogui > server.log 2>&1 < /dev/null ) || true
if grep -q "Done (" server.log; then echo "server started"; else grep -m5 -E "Caused by|Exception" server.log; echo "server did not start"; exit 1; fi
