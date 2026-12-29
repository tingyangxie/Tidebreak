<p align="center">
  <img src="Tidebreak/app/src/main/res/drawable-nodpi/crest.png" width="96" height="96" alt="浪间齐射应用图标">
</p>

<h1 align="center"><img src="docs/brand/tidebreak.png" width="310" alt="Tidebreak · 浪间齐射"></h1>

<p align="center">
  <span lang="zh-Hant">移動應用程序開發</span> · 个人项目作业<br>
  <strong>解汀阳 Xie Tingyang</strong>　·　<code>1230019461</code>
</p>

<p align="center">
  <a href="https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.3/Tidebreak-Android.apk">Android 7.0+ · APK</a> ·
  <a href="https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.3/Tidebreak-Desktop.jar">Java 17 · JAR</a> ·
  <a href="docs/English.md">English</a>
</p>

<p align="center">
  <a href="https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.3/XieTingyang_1230019461_CS210D2_IndividualProject_Tidebreak.zip"><img src="docs/brand/package.png" width="206" alt="下载解汀阳的个人项目作业 ZIP"></a>
  <a href="https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.3/Tidebreak-Walkthrough.mp4"><img src="docs/brand/play.png" width="206" alt="通关演示 02:15"></a>
  <a href="https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.3/Tidebreak-Trailer.mp4"><img src="docs/brand/trailer.png" width="206" alt="独立宣传片 00:36"></a>
</p>

<p align="center">
  <a href="https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.3/Tidebreak-Trailer.mp4">
    <picture>
      <source media="(prefers-reduced-motion: reduce)" srcset="docs/media/harbor.jpg">
      <img src="docs/media/under-sail.webp" width="100%" alt="《四海航迹》静音预览。帆船离港，越浪齐射，拖带小艇，迎战旗舰。">
    </picture>
  </a>
</p>

**离线验收**　完整解压[项目作业](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.3/XieTingyang_1230019461_CS210D2_IndividualProject_Tidebreak.zip)，打开 `00_从这里开始.html`。点「通关演示」中的 **01:30 通关结算** 查看结果。

<h2><picture><source media="(max-width: 600px)" srcset="docs/brand/seas-small.png"><img src="docs/brand/seas.png" width="100%" alt="三片海域"></picture></h2>

| 00:14 · 珊瑚浅湾 | 00:27 · 暮色海峡 | 00:56 · 风暴之眼 |
| :---: | :---: | :---: |
| [![红帆巡逻艇](docs/media/reef.jpg)](docs/media/reef.jpg) | [![拖带两艘金色小艇返港](docs/media/rescue.jpg)](docs/media/rescue.jpg) | [![风暴中的紫帆旗舰](docs/media/storm.jpg)](docs/media/storm.jpg) |
| 击沉红帆巡逻艇 | 拖带两艘小艇回到灯塔 | 击沉紫帆旗舰 |

三关全胜即通关。时间和剩余耐久只影响额外勋章。**萤潮寻宝**是独立夜航，停船打捞三件宝物后返港。

<details>
<summary>查看这局的结算、海图与夜航</summary>

| 01:30 · 全部通关 | 01:34 · 选关记录 | 01:39 · 萤潮寻宝 |
| :---: | :---: | :---: |
| [![剩余耐久 14，累计八枚勋章](docs/media/victory.jpg)](docs/media/victory.jpg) | [![三片海域的记录](docs/media/chart.jpg)](docs/media/chart.jpg) | [![夜航打捞](docs/media/night.jpg)](docs/media/night.jpg) |

这段录像在 Android 15 模拟器上连续录制，由独立的[测试程序](Tidebreak/app/src/androidTest/java/io/tidebreak/PracticeHelm.java)模拟触控。旗舰战中两次越浪打断瞄准，最后剩 14 点耐久，累计 8/9 枚勋章。发布的 APK 由玩家手动操作。

</details>

<h2><picture><source media="(max-width: 600px)" srcset="docs/brand/controls-small.png"><img src="docs/brand/controls.png" width="100%" alt="掌舵与开炮"></picture></h2>

轻触跳过片头，首次点「扬帆起航」进入四页教程。之后可在「航海手册」重看。

| | 触屏 | 键鼠 |
| --- | --- | --- |
| 掌舵 | 左摇杆 | WASD 或方向键 |
| 瞄准与齐射 | 拖右摇杆，松手开炮 | 按住鼠标左键，松开射击 |
| 取消 | 右摇杆回中 | 鼠标右键 |
| 冲刺 | 冲刺键或双击左舵 | 空格或 Shift |
| 暂停 | 右上角暂停键 | Esc |

蓄力 0.36 秒即可开炮，约 2 秒后射界变金，三发炮弹最集中。越浪会打断蓄力，继续按住就能重新瞄准。

<h2><picture><source media="(max-width: 600px)" srcset="docs/brand/build-small.png"><img src="docs/brand/build.png" width="100%" alt="构建与测试"></picture></h2>

Android Studio 打开 [Tidebreak](Tidebreak/) 目录，使用 JDK 17 和 Android SDK 35。桌面版与安卓版共用 Java 战斗逻辑。

<details>
<summary>构建命令和代码入口</summary>

```sh
cd Tidebreak
./gradlew assembleDebug      # Windows 使用 gradlew.bat assembleDebug
sh tests/check.sh
sh desktop/build.sh --test
java -jar build/Tidebreak.jar
```

- [Mission.java](Tidebreak/app/src/main/java/io/tidebreak/Mission.java) 处理击沉、拖带和夜航的胜利条件。
- [Battle.java](Tidebreak/app/src/main/java/io/tidebreak/Battle.java) 每秒计算 60 次风浪、转舵、蓄力和弹道。
- [SeaReplay.java](Tidebreak/app/src/main/java/io/tidebreak/SeaReplay.java) 在独立战局中重放片头航行，不写入玩家存档。

</details>

[玩法与构建](Tidebreak/README.md) · [验收记录](docs/Verification.md) · [美术与字体](Tidebreak/art/INTERFACE.md) · [声音来源](Tidebreak/art/RECORDINGS.md) · [离线包制作](docs/port/README.md)
