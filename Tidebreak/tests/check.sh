#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/checks
src=app/src/main/java/io/tidebreak
javac -encoding UTF-8 -d build/checks "$src/Game.java" "$src/Surface.java" "$src/Renderer.java" "$src/Battle.java" "$src/HullMotion.java" "$src/FollowCamera.java" "$src/Navigation.java" "$src/Soundscape.java" "$src/Mission.java" "$src/Dive.java" "$src/NightView.java" "$src/Lagoon.java" tests/Regression.java tests/Probe.java tests/SeaTrials.java tests/SoundCheck.java
java -cp build/checks io.tidebreak.Regression
java -cp build/checks io.tidebreak.SoundCheck
if [ "${1:-}" = "--balance" ]; then java -cp build/checks io.tidebreak.Probe; fi
