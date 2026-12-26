#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/checks
src=app/src/main/java/io/tidebreak
javac -encoding UTF-8 -d build/checks "$src/Game.java" "$src/Battle.java" tests/Regression.java tests/Probe.java
java -cp build/checks io.tidebreak.Regression
if [ "${1:-}" = "--balance" ]; then java -cp build/checks io.tidebreak.Probe; fi
