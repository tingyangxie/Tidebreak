# 离线验收页

[获取成品](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.2/Tidebreak.zip) · [验收记录](../Verification.md)

解压后打开 `index.html`。右上角切换语言或暂停海面动画。选择「航海手册」可切换触屏和键鼠操作，点关卡图可直达录像。选择「运行游戏」可获取手机安装包、桌面版和源码。

| 位置 | 内容 |
| --- | --- |
| `index.html` | 离线入口，不依赖本地服务器或 GitHub 登录 |
| `Game/` | `Tidebreak.apk` 和 `Tidebreak.jar` |
| `Videos/` | `Walkthrough.mp4` 和 `Trailer.mp4` |
| `Source/` | 可在 Android Studio 中打开的项目，含美术、声音、测试与许可证 |

## 重新打包

在克隆的仓库根目录运行，需要 Git 与 Python 3.10+。把[本版发布页](https://github.com/tingyangxie/Tidebreak/releases/tag/v8.0.2)的两个程序和两支视频放入同一个目录，文件名沿用上表。选一个新目录存放输出。

```sh
python3 docs/port/package.py /path/to/artifacts /path/to/output
```

脚本从 `git ls-files` 获取 `Tidebreak/` 下的源码文件清单，按工作区中的内容复制到 `Source/`。将 `menu.html.in`、样式、交互、章节和字体合并为一个离线入口，检查文件路径与 ZIP 完整性。输出为 `Tidebreak/` 和 `Tidebreak.zip`。修改页面时，可以在以上命令后追加 `--preview-only`，仅刷新已有预览目录的首页。

## 素材

- [harbor.js](harbor.js) 复用 [Port.java](../../Tidebreak/app/src/main/java/io/tidebreak/Port.java) 的港口、船帆、灯塔和浪花。画面装饰与可操作的菜单分开，遵循系统减弱动态设置。
- [voyage.js](voyage.js) 保存这一局的章节和字幕。页面直接读取本地录像，使用浏览器同步字幕。更换录像后须同步更换时间点。
- [Harbor.ttf](Harbor.ttf) 与游戏文字使用相同的[像素字体来源和字重算法](../../Tidebreak/art/INTERFACE.md)，只保留离线页面和 README 绘图用字。[字体许可](../../Tidebreak/app/src/main/assets/fonts/OFL.txt)及[上游许可](../../Tidebreak/app/src/main/assets/fonts/LICENSES/)随源码提供。
- 从仓库根目录运行 `java -Djava.awt.headless=true docs/brand/ReadmeArt.java`，可用 JDK 17 重建 README 标志、按钮和中英文航线分隔栏。动态预览节选自《四海航迹》。
