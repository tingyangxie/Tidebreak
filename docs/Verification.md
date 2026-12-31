# 浪间齐射 · 验收记录

**解汀阳 Xie Tingyang**　·　`1230019461`<br>
移動應用程序開發 · 个人项目作业 · `2609-CS210D2-2C4730`

[直接试玩](https://tingyangxie.github.io/Tidebreak/#play) · [完整通关演示](https://tingyangxie.github.io/Tidebreak/#watch) · [01:30 通关结算](https://tingyangxie.github.io/Tidebreak/#clear) · [完整离线包](https://github.com/tingyangxie/Tidebreak/releases/download/v8.1.0/XieTingyang_1230019461_Project.zip) · [English](English.md)

课程选题三「自定义游戏」要求可运行的应用、明确的获胜条件和操作介绍。

| 验收项目 | 如何查看 |
| --- | --- |
| 运行应用 | Android 7.0 及以上安装 `Program/Tidebreak.apk`。桌面版在 `Program/` 内用 Java 17 运行 `java -jar Tidebreak.jar` |
| 直接试玩 | 打开[在线首页](https://tingyangxie.github.io/Tidebreak/)或完整解压后双击 `Tidebreak/StartHere.html`，点「直接试玩」。首次操作开始计时 |
| 项目报告 | 点击首页署名下方的[项目报告 PDF](https://tingyangxie.github.io/Tidebreak/report.pdf)，或离线打开 `Tidebreak/report.pdf`。全英文，共 10 页 |
| 操作介绍 | 首页「航海手册」有键鼠、触屏说明与关卡目标。原生版首次点「扬帆起航」进入四页教学 |
| 通关条件 | 击沉红帆巡逻艇 → 拖带两艘救生艇返港 → 击沉紫帆旗舰。三关全胜后显示「三片海域全部通关」 |
| 检查源码 | 「安装与源码」可打开 [GitHub](https://github.com/tingyangxie/Tidebreak)。离线包可直接打开 `Code/` |

网页进度保留到刷新或关闭页面，返回首页可继续本局。Android 和桌面版分别在本机保存进度。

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

[Videos/完整通关演示.mp4](https://github.com/tingyangxie/Tidebreak/releases/download/v8.1.0/Playthrough.mp4) 来自 Android 15 模拟器，原屏 1560 × 720，去掉左边 136 像素安全区后保留 1424 × 720。画面以正常速度连续录制，保留界面和游戏内部混音。独立的 [VoyageTest](../Tidebreak/app/src/androidTest/java/io/tidebreak/VoyageTest.java) 通过触控事件操作游戏。[PracticeHelm](../Tidebreak/app/src/androidTest/java/io/tidebreak/PracticeHelm.java) 间隔修正航向和炮口，交替试射与长蓄力。每次运行会遇到不同的海况。测试程序不改伤害、血量、随机种子或胜利条件，也不在玩家 APK 内。

旗舰战的 11 轮中有 3 轮满蓄力。01:01 和 01:23 两次浪峰打断蓄瞄。第二次之后的一轮全部打空，最后一轮命中三发。录像可选繁中、英文字幕。[Videos/宣传片.mp4](https://github.com/tingyangxie/Tidebreak/releases/download/v8.1.0/Trailer.mp4) 是 36 秒的独立宣传片《四海航迹》，1080p60。

## 测试范围

- 游戏使用原版 V8 的 APK 和 JAR。Android 包名为 `io.tidebreak`，课程调试签名，最低 API 24。已核验签名，Android Lint 有 1 条横屏限制警告，0 错误。部分大屏设备可能留边。安卓测试使用模拟器，未覆盖实体机型。
- [游戏逻辑测试](../Tidebreak/tests/check.sh) 覆盖操作、关卡、存档、暂停和重试，另有音频检查。共通过 4,212 项游戏逻辑检查。
- [桌面测试](../Tidebreak/desktop/build.sh) 检查 640 组双语布局、16,080 帧片头采样和 16 次片尾与菜单交接。
- [网页版](../Tidebreak/web/README.md) 与原生版共用 Java 游戏逻辑。Chrome 分别从公开网址和断网打开的本地 HTML 完成三关与夜航。外部测试程序读取海图绘制位置并模拟双指操作，未改动游戏脚本。另测键鼠、暂停、静音、切换语言、继续试玩和录像章节跳转，用 WebKit 复核离线启动和返回。
- [v8.1.0 发布页](https://github.com/tingyangxie/Tidebreak/releases/tag/v8.1.0)附 SHA-256 校验表。分别用 unzip 和 macOS 归档工具解压，核对全部 209 个文件。在线和离线报告的 SHA-256 一致。用包内源码重建，核对 APK、JAR 内部文件及网页脚本。

## 重跑

从仓库的 `Tidebreak` 或交付包的 `Code` 目录执行。触控测试会写入游戏进度，使用专用模拟器即可。只想手动试玩时直接安装 APK。

```sh
./gradlew assembleDebug lintDebug
./gradlew -p web bundle
sh tests/check.sh
sh desktop/build.sh --test
./gradlew installDebug installDebugAndroidTest
adb shell am instrument -w -e gameplay yes io.tidebreak.test/io.tidebreak.VoyageTest
```

更多选项见[源码说明](../Tidebreak/README.md)。重新导出独立动画需安装 FFmpeg，并执行 `bash tests/films.sh zh showcase`。
