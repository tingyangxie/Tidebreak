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
mkdir -p ../试玩版
sh tests/check.sh
sh desktop/build.sh --test
cp build/Tidebreak.jar ../试玩版/Tidebreak-v8.jar
./gradlew "${gradle_args[@]}" assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk ../试玩版/Tidebreak-v8.apk
echo "构建完成，已更新试玩版目录中的 APK 和 JAR。"
