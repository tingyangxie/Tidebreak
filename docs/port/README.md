# 离线验收页

[获取成品](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.3/XieTingyang_1230019461_CS210D2_IndividualProject_Tidebreak.zip) · [验收记录](../Verification.md)

完整解压，双击 **`00_从这里开始.html`**。点「运行游戏」获取安装包或源码。点「航海手册」切换触屏和键鼠操作，选关卡图可直接跳到相应录像。右上角可以切换语言或暂停动画。

| 解压后的入口 | 用途 |
| --- | --- |
| `00_从这里开始.html` | 中英双语首页，可离线使用 |
| `01_游戏程序/Tidebreak-Android.apk` | Android 7.0 及以上设备安装包 |
| `01_游戏程序/Tidebreak-Desktop.jar` | Java 17 桌面版 |
| `02_演示视频/01_完整通关演示.mp4` | 02:15 连续通关录像，01:30 为结算 |
| `02_演示视频/02_独立宣传片_四海航迹.mp4` | 00:36 独立动画 |
| `03_AndroidStudio_Source/` | Android Studio 项目，含桌面版、美术、音效、测试和许可证 |

## 重新打包

需要 Git 和 Python 3.10+。从[本版发布页](https://github.com/tingyangxie/Tidebreak/releases/tag/v8.0.3)把 `Tidebreak-Android.apk`、`Tidebreak-Desktop.jar`、`Tidebreak-Walkthrough.mp4` 和 `Tidebreak-Trailer.mp4` 放到同一目录。从克隆的仓库根目录执行以下命令，输出位置选一个新目录。

```sh
python3 docs/port/package.py /path/to/artifacts /path/to/output
```

脚本从 `git ls-files` 获取 `Tidebreak/` 下的源码清单，将工作区中的文件复制到 `03_AndroidStudio_Source/`，再合并首页样式、脚本、章节和字体并检查打包结果。修改首页时，追加 `--preview-only` 可以只刷新已生成的预览。

- 课程提交文件为 `解汀阳_1230019461_移動應用程序開發_个人项目作业_浪间齐射.zip`。
- GitHub 附件使用英文文件名 `XieTingyang_1230019461_CS210D2_IndividualProject_Tidebreak.zip`。两份 ZIP 的内容相同。
- 解压目录为 `XieTingyang_1230019461_Tidebreak/`。项目路径采用英文字母、数字和下划线，方便使用 Android Studio。

## 素材

- [harbor.js](harbor.js) 复用 [Port.java](../../Tidebreak/app/src/main/java/io/tidebreak/Port.java) 的港口、船帆、灯塔和浪花。画面装饰与可操作的菜单分开，遵循系统减弱动态设置。
- [voyage.js](voyage.js) 保存这一局的章节和字幕。页面直接读取本地录像，使用浏览器同步字幕。更换录像后须同步更换时间点。
- [Harbor.ttf](Harbor.ttf) 与游戏文字使用相同的[像素字体来源和字重算法](../../Tidebreak/art/INTERFACE.md)，只保留离线页面和 README 绘图用字。[字体许可](../../Tidebreak/app/src/main/assets/fonts/OFL.txt)及[上游许可](../../Tidebreak/app/src/main/assets/fonts/LICENSES/)随源码提供。
- 从仓库根目录运行 `java -Djava.awt.headless=true docs/brand/ReadmeArt.java`，可用 JDK 17 重建 README 标志、按钮和中英文航线分隔栏。动态预览节选自《四海航迹》。
