# 浪间齐射 V8 · 验收记录

本页对应 [v8.0.0](https://github.com/tingyangxie/Tidebreak/releases/tag/v8.0.0)。完整包解压后直接打开根目录的 `index.html`，或分别运行 APK 和通关录像。课程选择自定义游戏，主线依次完成三项任务。夜航与动画可独立查看。

## 复现主线

| 观察点 | 验证方法 | 本次连续录像 |
| --- | --- | --- |
| 可运行程序 | 安装 APK，点击画面跳过片头，在港口切换语言、打开设置 | 00:00 进入港口 |
| 操作介绍 | 首次选择「扬帆起航」或点「航海手册」，查看操舵、瞄准、风浪和海图 | 00:10 开始四页教学 |
| 关卡一 | 暂停并继续，击沉巡逻艇 | 00:22 开始，2 轮齐射，5 发命中，耐久 100 |
| 关卡二 | 靠近两艘小艇并带回灯塔 | 00:37 开始，0 轮齐射，耐久 90 |
| 关卡三 | 击沉紫帆旗舰 | 01:04 开始，6 轮齐射，16 发命中，耐久 86 |
| 明确通关 | 结算页显示「三片海域全部通关」，返回海图可查看记录 | 01:23 总结算，01:25 海图，合计 9/9 |
| 可选夜航 | 停船打捞六分仪、珍珠和王冠，返回灯塔 | 01:31 进入夜航，01:55 查看藏品 |

录像取自 Android 15 模拟器，屏幕 1560 × 720。去除左侧 136 像素的系统安全边距，保留 1424 × 720 游戏区域。画面按正常速度连续录制，声音是游戏混音器输出，未录麦克风。中途未跳关。章节和可选字幕用于定位。关卡位置、战况和用时会随每一局变化。

| 四页教学之一 | 额外夜航 |
| --- | --- |
| [![操舵与开炮](media/guide.jpg)](media/guide.jpg) | [![萤潮寻宝](media/night.jpg)](media/night.jpg) |

## 运行和测试边界

- APK 为 Android 调试签名版本，应用 ID 为 `io.tidebreak`，最低 API 24。签名已通过 Android Build Tools 的 `apksigner verify`。正式验收无需安装任何测试工具。
- [VoyageTest](../Tidebreak/app/src/androidTest/java/io/tidebreak/VoyageTest.java) 在单独的 instrumentation APK 中读取战况并发送触控事件。提交的游戏 APK 不包含该测试驾驶程序。手动游玩须自行掌舵、瞄准和射击。
- [主线目标](../Tidebreak/app/src/main/java/io/tidebreak/Mission.java) 与 [页面切换、进度保存](../Tidebreak/app/src/main/java/io/tidebreak/Game.java) 分开实现。超时和耐久低于 60 只影响奖励，耐久归零才失败。首次进入教程的流程可在全新模拟器上复现；已有进度时直接打开「航海手册」即可。
- 从独立的干净源码目录用 JDK 17 重建，APK 的 119 个条目和 JAR 的 186 个条目逐项比对，内容与发布文件一致。Android Lint 为 0 错误、1 条横屏限制警告。某些大屏设备可能留边。Android 验证使用模拟器，未覆盖实体机型。
- 运行 `sh tests/check.sh` 通过 4,212 项游戏逻辑检查，并验证开场音效、静音和立体声。运行 `sh desktop/build.sh --test` 检查 640 组双语布局和 16,080 帧片头采样，16 次片尾与菜单交接共 9,112,608 个像素一致。

## 在专用测试设备上重跑

在 `Tidebreak` 目录执行下列命令。回归测试会实际游玩并写入当前设备的游戏进度，建议使用新模拟器。录制时另加 `-e capture yes` 只复制内部 PCM，画面需单独录制。

```sh
./gradlew assembleDebug lintDebug
sh tests/check.sh
sh desktop/build.sh --test
./gradlew installDebug installDebugAndroidTest
adb shell am instrument -w -e gameplay yes io.tidebreak.test/io.tidebreak.VoyageTest
```

独立动画可以用 `bash tests/films.sh zh showcase` 从程序导出，需要安装 FFmpeg。动画与录像的目的不同，操作流程与过关结果以通关录像为准。
