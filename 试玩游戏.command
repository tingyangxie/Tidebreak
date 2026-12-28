#!/bin/zsh
set -e
cd "${0:A:h}"
exec .tools/amazon-corretto-17.jdk/Contents/Home/bin/java -Xdock:name=浪间齐射 -jar 试玩版/Tidebreak-v7.jar
