#!/bin/zsh
set -eu
cd "${0:A:h}"
if [[ -r .tools/env ]]; then
  source .tools/env
  gradle_args=(--offline)
else
  cd Tidebreak
  gradle_args=()
fi
sh tests/check.sh
sh desktop/build.sh --test
./gradlew "${gradle_args[@]}" assembleDebug
mkdir -p ../试玩版/Program
cp build/Tidebreak.jar ../试玩版/Program/Tidebreak.jar
cp app/build/outputs/apk/debug/app-debug.apk ../试玩版/Program/Tidebreak.apk
echo "构建完成，已更新 试玩版/Program 中的 Tidebreak.apk 和 Tidebreak.jar。"
