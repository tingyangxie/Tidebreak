#!/bin/zsh
set -eu
cd "${0:A:h}"
if [[ -x .tools/amazon-corretto-17.jdk/Contents/Home/bin/java ]]; then
  export JAVA_HOME="$PWD/.tools/amazon-corretto-17.jdk/Contents/Home"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
if [[ -f 试玩版/Tidebreak-v8.jar ]]; then
  jarfile="试玩版/Tidebreak-v8.jar"
elif [[ -f Tidebreak-v8.jar ]]; then
  jarfile=Tidebreak-v8.jar
else
  sh Tidebreak/desktop/build.sh
  jarfile=Tidebreak/build/Tidebreak.jar
fi
exec java -Xdock:name=浪间齐射 -jar "$jarfile"
