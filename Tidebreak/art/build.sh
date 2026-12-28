#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/art app/src/main/assets app/src/main/res/drawable-nodpi
javac -encoding UTF-8 -d build/art art/FleetArt.java art/Seabed.java art/Harbor.java art/Artwork.java art/Launcher.java art/Relics.java art/SurfArt.java art/Badges.java art/Atlas.java art/Horizon.java art/Clipper.java art/Wordmark.java art/Callsign.java art/SeaLight.java art/Journal.java art/Tempest.java art/Squall.java art/Crossing.java
for source in FleetArt Seabed Harbor Artwork Launcher Relics SurfArt Badges Atlas Horizon Clipper Wordmark Callsign SeaLight Journal Tempest Squall Crossing; do
    java -Djava.awt.headless=true -cp build/art "$source"
done
python3 art/effects.py
