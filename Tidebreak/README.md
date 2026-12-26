# Tidebreak 破浪舰队 2.0

Java 横屏海战。依次清除珊瑚浅湾、暮色海峡和风暴之眼。第三关需要击沉两艘护卫舰及一艘旗舰。时间和剩余耐久只影响勋章，超时仍可通关。

| 操作 | Android | 桌面 |
| --- | --- | --- |
| 航行 | 左下摇杆，推得越远越快 | 方向键或 WASD |
| 瞄准 | 拖出右下摇杆，指向目标 | 按住鼠标左键指向目标 |
| 齐射 | 松开右摇杆 | 松开左键 |
| 取消 | 将右摇杆拉回中心松手 | 右键 |
| 冲刺 | 点冲刺或双击左舵中心 | 空格或 Shift |
| 暂停 | 右上角暂停或系统返回 | Esc 或右上角暂停 |

## 炮术和风浪

白色扇区表示散布范围。五枚炮弹各自在扇区的一个分区中随机取向，约 0.96 秒后总散布角从 54° 收到 3.1°，金色表示精度已达上限。开火后装填 0.77 秒，可提前开始下一轮蓄瞄。装填完成前松手不会发射。瞄准与船头独立，支持任意方向。菱形是按敌舰当前速度估算的拦截点，敌舰转向时可能失准。

红线预告敌舰齐射，先跟踪再定向。白色浪峰会打断双方蓄瞄。保持右摇杆方向或继续按住鼠标可以重新蓄瞄。冲刺能躲炮弹和落雷，不能免除浪击。绿色补给修复 25 点耐久。

## 开发和测试

Android Studio 打开 Tidebreak 目录，使用 JDK 17、SDK 35、Build Tools 34.0.0 和项目自带 Gradle Wrapper。最低 Android 7.0。根目录的本机脚本依赖已配置的 .tools 目录，其他电脑可用下面的标准命令。

```sh
./gradlew assembleDebug lintDebug
sh tests/check.sh --balance
sh desktop/build.sh --test
java -jar build/Tidebreak.jar
```

设备联调可执行 `./gradlew installDebug installDebugAndroidTest`，再执行 `adb shell am instrument -w io.tidebreak.test/io.tidebreak.VoyageTest`。该测试会操作触屏并写入游戏进度，宜使用专用测试设备。普通 APK 不包含自动驾驶。

- Game 处理页面、指针归属、暂停和 60 Hz 固定步长。Battle 处理转向、弹道、蓄瞄、浪峰碰撞和胜负。
- Renderer 使用 Surface 接口绘制场景。MainActivity 和 desktop/Desktop 分别提供 Android Canvas 和 Swing 绘图与输入。
- 共享美术和音效已随源码提供。执行 `java art/Artwork.java` 和 `python3 art/effects.py` 可重新生成。
- Git 标签 v1.0.0 保存第一版自动射击，v2.0.0 保存双摇杆版。试玩输出和旧交付文件不纳入版本库。
