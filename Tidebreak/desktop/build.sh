#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/desktop
src=app/src/main/java/io/tidebreak
javac -encoding UTF-8 -d build/desktop "$src/Battle.java" "$src/HullMotion.java" "$src/FollowCamera.java" "$src/Navigation.java" "$src/Soundscape.java" "$src/Mission.java" "$src/Dive.java" "$src/NightView.java" "$src/Lagoon.java" "$src/Game.java" "$src/Surface.java" "$src/Renderer.java" desktop/Desktop.java
jar --create --file build/Tidebreak.jar --main-class io.tidebreak.Desktop -C build/desktop . -C app/src/main/assets .
if [ "${1:-}" = "--test" ]; then
    javac -encoding UTF-8 -cp build/Tidebreak.jar -d build/desktop-tests tests/DesktopInput.java
    java -Djava.awt.headless=true -cp build/Tidebreak.jar:build/desktop-tests io.tidebreak.DesktopInput
fi
