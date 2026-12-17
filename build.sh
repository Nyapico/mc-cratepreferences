#!/usr/bin/env bash
# Compile-only dependencies. Never shade Bukkit or optional plugin APIs.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
JAVA_ROOT="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"
SRC="$ROOT/src/main/java"
RES="$ROOT/src/main/resources"
OUT="${BUILD_OUT:-$ROOT/build}"
DIST="${BUILD_DIST:-$ROOT/dist}"
CP=""
add() { if [ -f "$1" ]; then CP="${CP:+$CP:}$1"; fi; }
API="$(find "$HOME/.gradle/caches/modules-2/files-2.1/io.papermc.paper/paper-api/1.21.8-R0.1-SNAPSHOT" -name '*.jar' -print -quit 2>/dev/null || true)"
add "$API"
if [ -z "$API" ]; then add /opt/minecraft/libs/purpur-api-1.21.8-R0.1-SNAPSHOT.jar; fi
while IFS= read -r dependency; do add "$dependency"; done < <(find /opt/minecraft/libraries -name '*.jar' ! -name '*purpur-api*' ! -name '*paper-api*' 2>/dev/null)
for dependencyRoot in net.kyori com.google.guava org.jetbrains me.clip; do
    if [ -d "$HOME/.gradle/caches/modules-2/files-2.1/$dependencyRoot" ]; then
        while IFS= read -r dependency; do add "$dependency"; done < <(find "$HOME/.gradle/caches/modules-2/files-2.1/$dependencyRoot" -name '*.jar')
    fi
done
if [ -n "${LIBS:-}" ]; then for dependency in "$LIBS"/*.jar; do add "$dependency"; done; fi
add /opt/minecraft/libs/ExcellentCrates-6.6.1.jar
add /opt/minecraft/libs/nightcore-2.16.2.jar
add "$ROOT/../domsettings/dist/domsettings-0.2.1.jar"
VERSION="$(awk '/^version:/ {gsub(/[\r\047\042]/,"",$2); print $2; exit}' "$RES/plugin.yml")"
mkdir -p "$OUT/classes" "$DIST"
find "$SRC" -name '*.java' > "$OUT/sources.txt"
"$JAVA_ROOT/bin/javac" -encoding UTF-8 --release 21 -cp "$CP" -d "$OUT/classes" @"$OUT/sources.txt"
cp -r "$RES/." "$OUT/classes/"
"$JAVA_ROOT/bin/jar" --create --file "$DIST/domcratepreferences-$VERSION.jar" -C "$OUT/classes" .
printf '%s\n' "$CP" > "$OUT/classpath.txt"
echo "Built domcratepreferences-$VERSION.jar"
