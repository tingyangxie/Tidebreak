# 在线与离线试玩

[直接试玩](https://tingyangxie.github.io/Tidebreak/#play) · [解汀阳_1230019461_项目作业.zip](https://github.com/tingyangxie/Tidebreak/releases/download/v8.1.0/XieTingyang_1230019461_Project.zip) · [验收记录](../Verification.md) · [GitHub 仓库](https://github.com/tingyangxie/Tidebreak)

打开[在线首页](https://tingyangxie.github.io/Tidebreak/)或完整解压后双击 `Tidebreak/StartHere.html`，点「直接试玩」。无需安装 Java。网页进入第一关后等待首次操作，返回首页可继续，刷新页面会重置进度。

「航海手册」提供触屏和键鼠操作说明，点关卡图可跳到录像的对应章节。「安装与源码」在线提供完整提交包，离线可打开本地 `Code/`。两个入口都可访问 APK 和 JAR。

| 包内路径 | 内容 |
| --- | --- |
| `StartHere.html` | 双语首页、游戏入口与操作说明 |
| [`report.pdf`](../report.pdf) | 英文项目报告，共 10 页。首页署名下方可直接打开 |
| `Program/Tidebreak.apk` | Android 7.0 及以上设备安装包 |
| `Program/Tidebreak.jar` | Java 17 桌面版 |
| `Videos/宣传片.mp4` | 00:36 独立动画《四海航迹》 |
| `Videos/完整通关演示.mp4` | 02:15 连续游戏录像，01:30 为通关结算 |
| `Code/` | Android Studio 项目，含桌面版、网页版、美术、音效、测试和许可证 |

## 重新打包

需要 Git 和 Python 3.10+。从[发布页](https://github.com/tingyangxie/Tidebreak/releases/tag/v8.1.0)下载两个程序和两支视频，放在同一目录。视频文件可用上表的中文名，也可沿用 GitHub 下载的 `Trailer.mp4` 和 `Playthrough.mp4`。更改 Java 游戏逻辑后，先[重建网页脚本](../../Tidebreak/web/README.md)。

在克隆的仓库根目录执行，输出位置选择一个新目录。

```sh
python3 docs/port/package.py /path/to/artifacts /path/to/output
```

脚本将仓库 `Tidebreak/` 下的已跟踪文件按工作区内容复制到 `Code/`，将 `docs/report.pdf` 复制到首页旁，合并首页样式、脚本和字体，并检查相对路径与 ZIP 完整性。输出为 `Tidebreak/` 预览目录及 `解汀阳_1230019461_项目作业.zip`。追加 `--preview-only` 可只刷新已有预览目录中的首页和报告。

GitHub 上完整包的下载名是 `XieTingyang_1230019461_Project.zip`，内容与中文命名的提交包一致。

## GitHub Pages

在仓库根目录执行。视频脚本需要 FFmpeg 和 ffprobe，输入为发布页的 `Trailer.mp4` 和 `Playthrough.mp4`。输出目录选新路径。

```sh
sh docs/port/streams.sh /path/to/artifacts /path/to/streams
python3 docs/port/package.py --pages /path/to/streams /path/to/site
```

将 `site/` 的内容连同 `.nojekyll` 发布到 `gh-pages` 分支根目录。页面与离线版共用模板、`Tidebreak.js` 和 [`report.pdf`](https://tingyangxie.github.io/Tidebreak/report.pdf)。在线影片使用适合串流的码率，保留分辨率、帧率、音轨与章节。离线包保留原片。

[试玩](https://tingyangxie.github.io/Tidebreak/#play) · [通关演示](https://tingyangxie.github.io/Tidebreak/#watch) · [结算](https://tingyangxie.github.io/Tidebreak/#clear) · [宣传片](https://tingyangxie.github.io/Tidebreak/#film) · [English](https://tingyangxie.github.io/Tidebreak/?lang=en)

## 素材

- [harbor.js](harbor.js) 复用 [Port.java](../../Tidebreak/app/src/main/java/io/tidebreak/Port.java) 的港口、船帆、灯塔和浪花。画面装饰与可操作的菜单分开，遵循系统减弱动态设置。
- [voyage.js](voyage.js) 保存这一局的章节和字幕。页面直接读取本地录像，使用浏览器同步字幕。更换录像后须同步更换时间点。
- [Harbor.ttf](Harbor.ttf) 与游戏文字使用相同的[像素字体来源和字重算法](../../Tidebreak/art/INTERFACE.md)，只保留离线页面和 README 绘图用字。[字体许可](../../Tidebreak/app/src/main/assets/fonts/OFL.txt)及[上游许可](../../Tidebreak/app/src/main/assets/fonts/LICENSES/)随源码提供。
- 从仓库根目录运行 `java -Djava.awt.headless=true docs/brand/ReadmeArt.java`，可用 JDK 17 重建 README 标志、按钮和中英文航线分隔栏。动态预览节选自《四海航迹》。
