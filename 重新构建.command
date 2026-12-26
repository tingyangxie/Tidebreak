#!/bin/zsh
set -e
cd "${0:A:h}"
source .tools/env
sh tests/check.sh
./gradlew --offline assembleDebug
sh desktop/build.sh
cp app/build/outputs/apk/debug/app-debug.apk ../交付/Tidebreak.apk
cp build/Tidebreak.jar ../交付/Tidebreak.jar
echo "构建完成，已更新交付目录中的 APK 和 JAR。已有提交压缩包及演示录像未修改。"
