# 离线验收页

[解汀阳_1230019461_项目作业.zip](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.4/XieTingyang_1230019461_Project.zip) · [验收记录](../Verification.md) · [GitHub 仓库](https://github.com/tingyangxie/Tidebreak)

完整解压，打开 `Tidebreak/StartHere.html`。首页可离线使用。老师可以点署名下的链接打开 GitHub，或点「运行游戏」查看本地源码。点「航海手册」中的关卡图，可跳到录像的对应章节。

| 包内路径 | 内容 |
| --- | --- |
| `StartHere.html` | 双语首页、游戏入口与操作说明 |
| `Program/Tidebreak.apk` | Android 7.0 及以上设备安装包 |
| `Program/Tidebreak.jar` | Java 17 桌面版 |
| `Videos/宣传片.mp4` | 00:36 独立动画《四海航迹》 |
| `Videos/完整通关演示.mp4` | 02:15 连续游戏录像，01:30 为通关结算 |
| `Code/` | Android Studio 项目，含桌面版、美术、音效、测试和许可证 |

## 重新打包

需要 Git 和 Python 3.10+。从[发布页](https://github.com/tingyangxie/Tidebreak/releases/tag/v8.0.4)下载两个程序和两支视频，放在同一目录。视频文件可用上表的中文名，也可沿用 GitHub 下载的 `Trailer.mp4` 和 `Playthrough.mp4`。

在克隆的仓库根目录执行，输出位置选择一个新目录。

```sh
python3 docs/port/package.py /path/to/artifacts /path/to/output
```

脚本将仓库 `Tidebreak/` 下的已跟踪文件按工作区内容复制到 `Code/`，合并首页样式、脚本和字体，并检查相对路径与 ZIP 完整性。输出为 `Tidebreak/` 预览目录及 `解汀阳_1230019461_项目作业.zip`。如只需刷新已生成的首页，可以追加 `--preview-only`。

GitHub 上完整包的下载名是 `XieTingyang_1230019461_Project.zip`，内容与中文命名的提交包一致。

## 素材

- [harbor.js](harbor.js) 复用 [Port.java](../../Tidebreak/app/src/main/java/io/tidebreak/Port.java) 的港口、船帆、灯塔和浪花。画面装饰与可操作的菜单分开，遵循系统减弱动态设置。
- [voyage.js](voyage.js) 保存这一局的章节和字幕。页面直接读取本地录像，使用浏览器同步字幕。更换录像后须同步更换时间点。
- [Harbor.ttf](Harbor.ttf) 与游戏文字使用相同的[像素字体来源和字重算法](../../Tidebreak/art/INTERFACE.md)，只保留离线页面和 README 绘图用字。[字体许可](../../Tidebreak/app/src/main/assets/fonts/OFL.txt)及[上游许可](../../Tidebreak/app/src/main/assets/fonts/LICENSES/)随源码提供。
- 从仓库根目录运行 `java -Djava.awt.headless=true docs/brand/ReadmeArt.java`，可用 JDK 17 重建 README 标志、按钮和中英文航线分隔栏。动态预览节选自《四海航迹》。
