[![浪间齐射 · TIDEBREAK — 晨光下的灯塔与蓝帆舰](docs/media/title.jpg)](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.0/Tidebreak-v8-Trailer.mp4)

# 浪间齐射 · Tidebreak

一款用 Java 编写的横屏像素海战游戏。左手掌舵，右手控制炮口。驶过浪峰会打断瞄准，敌舰也受同样的影响。第二关可以一炮不发，靠转向和冲刺把两艘救生艇带回港。

**[下载完整提交包](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.0/Tidebreak-v8-Submission.zip)**　·　[安装 Android APK](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.0/Tidebreak-v8.apk)　·　[下载桌面 JAR](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.0/Tidebreak-v8.jar)　·　[English guide](docs/English.md)

> **Individual Project · 选题三**　解压完整提交包后打开 `index.html`，可离线查看操作说明、分章录像和运行入口。GitHub 的源码 ZIP 不含安装包和视频。

## 先看通关

| 文件 | 内容 |
| --- | --- |
| [通关演示 · 02:00](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.0/Tidebreak-v8-Walkthrough.mp4) | Android 模拟器连续录制。00:10 操作教程，00:22 首关，00:37 救援，01:04 旗舰战，**01:23 总通关**，01:31 夜航。可选繁中和英文字幕。 |
| [独立动画《四海航迹》 · 00:36](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.0/Tidebreak-v8-Trailer.mp4) | 1080p 60 帧。由游戏绘制，穿插四段独立战局，片名出现后结束。 |

录像使用独立的 [Android 测试程序](Tidebreak/app/src/androidTest/java/io/tidebreak/VoyageTest.java) 发送触控事件，保留游戏界面和内部混音。安装包由玩家手动操作，不含测试驾驶程序。

## 三片海域，三种任务

| 珊瑚浅湾 | 暮色海峡 | 风暴之眼 |
| :--- | :--- | :--- |
| [![第一关金色射界](docs/media/reef.jpg)](docs/media/reef.jpg) | [![第二关拖带两艘救生艇](docs/media/rescue.jpg)](docs/media/rescue.jpg) | [![第三关紫帆旗舰](docs/media/storm.jpg)](docs/media/storm.jpg) |
| 击沉红帆巡逻艇。瞄准白色菱形，等射界变金再松手。 | 接上两艘金色救生艇，驶入灯塔的青色港区。无需歼敌。 | 击沉紫帆旗舰。每艘存活的护卫提供 30% 减伤，建议先清护卫。 |

依次完成三关，结算显示「三片海域全部通关」即获胜。耐久归零可以重试。每关完成任务获得一枚勋章，剩余耐久至少 60 和达到目标时间各加一枚。超时仍能过关。**萤潮寻宝**是独立的夜航模式，收集三件遗物并返港，不影响主线。

| 第三关结算 | 返港后的选关记录 |
| :--- | :--- |
| [![三片海域全部通关，九枚勋章](docs/media/victory.jpg)](docs/media/victory.jpg) | [![海图保存了三关记录](docs/media/chart.jpg)](docs/media/chart.jpg) |

## 运行与操作

- **Android 7.0 及以上**　安装课程用调试 APK，横屏打开。首次启动可轻触跳过片头。点「扬帆起航」进入四页图文教程，之后可从首页「航海手册」重看。
- **桌面**　使用 Java 17，在下载目录执行 `java -jar Tidebreak-v8.jar`。关卡和操作逻辑与安卓版共用，进度分别保存在本机。
- **语言与辅助功能**　首页右上角可切换中文和 English。设置支持高对比度、减弱动态效果、独立音量和开场偏好。

| 动作 | 手机触控 | 桌面键鼠 |
| --- | --- | --- |
| 掌舵 | 推左摇杆，推得越远越快 | WASD 或方向键 |
| 瞄准、齐射 | 拖动右摇杆，松手开火 | 按住鼠标左键瞄准，松开射击 |
| 取消瞄准 | 拉回摇杆中心再松手 | 鼠标右键 |
| 冲刺 | 冲刺键或双击左舵 | 空格或 Shift |
| 暂停 | 右上角暂停键或系统返回 | Esc |

瞄准满 0.36 秒才会开火，约 2 秒后弹道最集中。浪峰打断蓄瞄时继续按住即可。红扇区预告敌炮，红圈预告落雷。绿色十字能修复 25 点耐久。

## 从源码运行

Android Studio 打开 [Tidebreak](Tidebreak) 子目录。使用 JDK 17、Android SDK 35、Build Tools 34.0.0 和项目内 Gradle Wrapper。首次构建需要下载依赖，安装后可以离线游玩。以下命令从仓库根目录执行。

```sh
cd Tidebreak
./gradlew assembleDebug
# Windows 使用 gradlew.bat assembleDebug
# APK 位于 app/build/outputs/apk/debug/app-debug.apk

# 桌面版和回归测试仅需 JDK 17 与 POSIX shell
sh tests/check.sh
sh desktop/build.sh --test
java -jar build/Tidebreak.jar
```

| 设计要点 | 实现 |
| --- | --- |
| 如何判定通关 | [Mission.java](Tidebreak/app/src/main/java/io/tidebreak/Mission.java) 分开处理击沉、拖带、旗舰和夜航目标。[Game.java](Tidebreak/app/src/main/java/io/tidebreak/Game.java) 处理触控、暂停、解锁与本地记录。 |
| 为什么越浪时瞄准会散 | [Battle.java](Tidebreak/app/src/main/java/io/tidebreak/Battle.java) 以 60 Hz 演算风浪、蓄瞄、弹道和碰撞，渲染帧率与战斗步长分离。 |
| 如何在手机和电脑上共用画面 | [Renderer.java](Tidebreak/app/src/main/java/io/tidebreak/Renderer.java) 通过 [Surface](Tidebreak/app/src/main/java/io/tidebreak/Surface.java) 分别绘制到 Android Canvas 和 Java2D。 |
| 片头为何不影响存档 | [SeaReplay.java](Tidebreak/app/src/main/java/io/tidebreak/SeaReplay.java) 在独立会话中重放输入，[ShowcaseCamera.java](Tidebreak/app/src/main/java/io/tidebreak/ShowcaseCamera.java) 单独取景。 |

[验收记录](docs/Verification.md) · [完整玩法与构建说明](Tidebreak/README.md) · [界面与字体](Tidebreak/art/INTERFACE.md) · [声音来源](Tidebreak/art/RECORDINGS.md) · [图标生成器](Tidebreak/art/Launcher.java)
