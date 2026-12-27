#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/desktop
src=app/src/main/java/io/tidebreak
mode=${1:-}
set --
for file in "$src"/*.java; do
    case "$file" in */MainActivity.java) continue ;; esac
    set -- "$@" "$file"
done
javac -encoding UTF-8 -d build/desktop "$@" desktop/Desktop.java
jar --create --file build/Tidebreak.jar --main-class io.tidebreak.Desktop -C build/desktop . -C app/src/main/assets .
if [ "$mode" = "--test" ]; then
    javac -encoding UTF-8 -cp build/Tidebreak.jar -d build/desktop-tests tests/DesktopInput.java tests/VisualCheck.java tests/FilmReel.java
    java -Djava.awt.headless=true -cp build/Tidebreak.jar:build/desktop-tests io.tidebreak.DesktopInput
fi
