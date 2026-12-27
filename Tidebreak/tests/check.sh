#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/checks
src=app/src/main/java/io/tidebreak
mode=${1:-}
set --
for file in "$src"/*.java; do
    case "$file" in */MainActivity.java) continue ;; esac
    set -- "$@" "$file"
done
javac -encoding UTF-8 -d build/checks "$@" tests/Regression.java tests/OpeningCheck.java tests/Probe.java tests/SeaTrials.java tests/SoundCheck.java
java -cp build/checks io.tidebreak.Regression
java -cp build/checks io.tidebreak.SoundCheck
if [ "$mode" = "--balance" ]; then java -cp build/checks io.tidebreak.Probe; fi
