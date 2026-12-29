# Tidebreak 网页试玩

[直接试玩](https://tingyangxie.github.io/Tidebreak/#play) · [在线首页](https://tingyangxie.github.io/Tidebreak/) · [玩法与构建](../README.md)

解压后双击 `Tidebreak/StartHere.html`，点「直接试玩」。浏览器可离线运行，无需先装 JDK。键鼠和触屏均可用。返回首页后可继续，刷新或关闭页面会清空本次网页进度。原生版存档独立。

网页与 Android、桌面版共用 `Game`、`Battle`、`Mission` 和 `Renderer`。`Browser.java` 仅处理网页入口、交互与绘制接口。首次点击直接进入珊瑚浅湾，第一次操作才开始计时。程序沿用原始关卡规则和随机关卡，不含自动瞄准或通关脚本。

`StartHere.html` 内嵌浏览器输入、Canvas 绘制和音效播放代码。游戏图片和音效复用 `app/src/main/assets/`。网页使用浏览器播放 WAV 音效，桌面和安卓原生版使用独立立体声混音器。

## 重建网页脚本

在提交包的 `Code/` 或仓库的 `Tidebreak/` 目录使用 JDK 17 运行以下命令。首次构建需联网获取 TeaVM 和 Gradle 依赖。

```sh
./gradlew -p web bundle
```

Windows 使用 `gradlew.bat -p web bundle`。Android 工程中的 Gradle 构建不依赖此任务。生成的 `web/Tidebreak.js` 由页面按需加载，包含游戏逻辑、图像索引和字体。

网页编译使用 [TeaVM 0.17.1](https://teavm.org/)，许可见 [LICENSE-TeaVM.txt](LICENSE-TeaVM.txt)。
