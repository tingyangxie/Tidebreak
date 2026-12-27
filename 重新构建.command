#!/bin/zsh
set -e
cd "${0:A:h}"
source .tools/env
mkdir -p ../试玩版
sh tests/check.sh
./gradlew --offline assembleDebug
sh desktop/build.sh --test
cp app/build/outputs/apk/debug/app-debug.apk ../试玩版/Tidebreak-v5.apk
cp build/Tidebreak.jar ../试玩版/Tidebreak-v5.jar
echo "构建完成，已更新试玩版目录中的 APK 和 JAR。"
