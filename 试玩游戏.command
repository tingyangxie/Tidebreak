#!/bin/zsh
set -e
cd "${0:A:h}"
exec .tools/amazon-corretto-17.jdk/Contents/Home/bin/java -Xdock:name=Tidebreak -jar 交付/Tidebreak.jar
