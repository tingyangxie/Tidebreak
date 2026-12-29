# 浪间齐射 · 验收记录

**解汀阳 Xie Tingyang**　·　`1230019461`<br>
移動應用程序開發 · 个人项目作业 · `2609-CS210D2-2C4730`

[完整离线包](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.4/XieTingyang_1230019461_Project.zip) · [版本 v8.0.4](https://github.com/tingyangxie/Tidebreak/releases/tag/v8.0.4) · [English](English.md)

课程选题三要求可运行的应用、明确的获胜条件和操作介绍。完整解压后打开 `StartHere.html`，在「航海手册」查看操作与通关条件。试玩时可在安卓设备上安装 `Program/Tidebreak.apk`，或进入 `Program/` 目录，使用 Java 17 执行 `java -jar Tidebreak.jar`。

## 通关录像

| 章节 | 检查内容 | 这局的结果 |
| --- | --- | --- |
| 00:02 | 首次出航的教学 | 操舵与开炮、瞄准、越浪、海图 |
| 00:14 | 击沉红帆巡逻艇 | 首轮蓄力 0.78 秒，命中 1 发。共 3 轮齐射、6 发命中 |
| 00:27 | 拖带两艘救生艇到灯塔 | 0 轮齐射，两艇安全入港 |
| 00:56 | 击沉紫帆旗舰 | 11 轮齐射、21 发命中，剩余耐久 14 |
| 01:30 | 结算写明「三片海域全部通关」 | 3 + 3 + 2，共 8/9 枚勋章 |
| 01:34 | 返港查看海图 | 三片海域均已解锁，可重玩 |
| 01:39 | 可选夜航 | 找回六分仪、王冠和珍珠，带回港口 |

| 瞄准教学 | 三关结算 |
| :---: | :---: |
| [![瞄准与齐射](media/guide.jpg)](media/guide.jpg) | [![三片海域全部通关](media/victory.jpg)](media/victory.jpg) |

**通关与满分独立。** 每关完成任务得一枚勋章，剩余耐久至少 60、用时不超过目标时间各再得一枚。耐久归零可重试。夜航独立于主线。

[Videos/完整通关演示.mp4](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.4/Playthrough.mp4) 来自 Android 15 模拟器，原屏 1560 × 720，去掉左边 136 像素安全区后保留 1424 × 720。画面以正常速度连续录制，保留界面和游戏内部混音。独立的 [VoyageTest](../Tidebreak/app/src/androidTest/java/io/tidebreak/VoyageTest.java) 通过触控事件操作游戏。[PracticeHelm](../Tidebreak/app/src/androidTest/java/io/tidebreak/PracticeHelm.java) 间隔修正航向和炮口，交替试射与长蓄力。每次运行会遇到不同的海况。测试程序不改伤害、血量、随机种子或胜利条件，也不在玩家 APK 内。

旗舰战的 11 轮中有 3 轮满蓄力。01:01 和 01:23 两次浪峰打断蓄瞄。第二次之后的一轮全部打空，最后一轮命中三发。录像可选繁中、英文字幕。[Videos/宣传片.mp4](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.4/Trailer.mp4) 是 36 秒的独立宣传片《四海航迹》，1080p60。

## 测试范围

- 游戏使用原版 V8 的 APK 和 JAR。Android 包名为 `io.tidebreak`，课程调试签名，最低 API 24。已核验签名，Android Lint 有 1 条横屏限制警告，0 错误。部分大屏设备可能留边。安卓测试使用模拟器，未覆盖实体机型。
- [游戏逻辑测试](../Tidebreak/tests/check.sh) 覆盖操作、关卡、存档、暂停和重试，另有音频检查。共通过 4,212 项游戏逻辑检查。
- [桌面测试](../Tidebreak/desktop/build.sh) 检查 640 组双语布局、16,080 帧片头采样和 16 次片尾与菜单交接。
- [离线验收页](port/README.md) 支持中英文、八个视频章节、可选字幕和触屏或键鼠操作提示。署名下方的链接可直接打开[公开仓库](https://github.com/tingyangxie/Tidebreak)，离线时可从「运行游戏」打开本地 `Code/`。

## 重跑

从仓库的 `Tidebreak` 或交付包的 `Code` 目录执行。触控测试会写入游戏进度，使用专用模拟器即可。只想手动试玩时直接安装 APK。

```sh
./gradlew assembleDebug lintDebug
sh tests/check.sh
sh desktop/build.sh --test
./gradlew installDebug installDebugAndroidTest
adb shell am instrument -w -e gameplay yes io.tidebreak.test/io.tidebreak.VoyageTest
```

更多选项见[源码说明](../Tidebreak/README.md)。重新导出独立动画需安装 FFmpeg，并执行 `bash tests/films.sh zh showcase`。
