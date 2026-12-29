#!/bin/zsh
set -eu
cd "${0:A:h}"
if [[ -x .tools/amazon-corretto-17.jdk/Contents/Home/bin/java ]]; then
  export JAVA_HOME="$PWD/.tools/amazon-corretto-17.jdk/Contents/Home"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
for jarfile in 试玩版/Program/Tidebreak.jar 交付/Tidebreak/Program/Tidebreak.jar Program/Tidebreak.jar Tidebreak.jar; do
  if [[ -f "$jarfile" ]]; then
    exec java -Xdock:name=浪间齐射 -jar "$jarfile"
  fi
done
sh Tidebreak/desktop/build.sh
exec java -Xdock:name=浪间齐射 -jar Tidebreak/build/Tidebreak.jar
