# 破浪舰队界面规范

## 信息与操作

- 首页的金色按钮是当前主要去向。第一次游玩先说明操作，之后直接选海域。海图先选择位置、阅读任务，再点出航。锁定海域可以预览，不能跳关。
- 战斗上沿从左向右依次为船况、当前目标、计时和暂停。战斗目标改变时会更新。右侧海图固定朝北，遇到遮挡会减淡。夜航用藏品代替耐久，隐藏计时和炮术。
- 标准导航共用 `Layout.Slot`。鼠标、触摸均须在按下的同一个按钮内松开才执行。摇杆和战斗暂停在按下时响应。方向键和 Tab 可移动焦点，Enter 确认，Esc 或系统返回键退出当前层。暂停中改设置会回到暂停页。
- 设置在修改后立即生效，存档沿用上一版。语言从首页或设置任选，战斗消息按当前语言绘制。菜单使用文字、图标和选中框共同表达状态。低动态会降低天气、闪光和船体运动强度，高对比度加深状态栏和海图底色。
- 音量条有五格，点按选档，拖动试听，松手写入本地。拖到最左为 0%，系统取消操作恢复原值。键盘聚焦后用左右键调节，Tab 继续导航。
- 三张开场卡片用相同的 8 单位内边距、预览窗和标题基线。选中时显示金边和勾，预览只播放当前选择。减弱动态效果会关闭自动播放，保留手动预览和跳过。

## 尺寸与字重

尺寸以逻辑单位计。画布至少 864 × 540，等比适配物理像素。较宽画面给海图和海面更多空间，对话框和工具栏限制宽度。Android 按[屏幕开孔说明](https://developer.android.com/develop/ui/views/layout/display-cutout)读取四边安全距离。先扣除开孔再缩放，触点按相反顺序换算，确保手指落在显示的按钮上。

| 项目 | 规则 |
| --- | --- |
| 布局 | 8 单位网格，细分 4。常规外边距 24，双列间隔 16 |
| 边框 | 外侧深墨线 2，内侧描边 2，阶梯角 8，底边厚度 4，按下时下沉 4 |
| 按钮 | 首页主操作高 64，一般按钮高 56，图标 28，图文间距 8，左右各留至少 12 |
| 文字 | 结算标题 40，页面标题 32，小标题 24，操作 20 到 22，正文 18，辅助信息 16。仅短标和长词适配缩至 14 |
| 颜色 | 深蓝 `#061728`，卡片 `#0B2639`，主字 `#EFFFF9`，次字 `#AFC9CD`，关键操作 `#FFC85E`，焦点 `#72EBD6`，警告 `#FF6759` |

`Ui` 管理色板、字阶、边框和按钮状态，`Layout` 定义交互位置及焦点顺序，`Words` 集中保存双语文案。新增文案时，在 `Tidebreak` 下执行 `python3 art/type.py 字体源目录`，再运行 `sh desktop/build.sh --test`。字体源目录内应有 `NotoSansSC.ttf` 和 `OFL.txt`，需要 Python fontTools。构建或游玩不依赖 Python，成品字库已随源码提供。

## 参考与素材

- 可读性、键盘导航和返回层级参考 [Xbox 文字可读性指南](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/101) 与 [Xbox 菜单导航指南](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/112)。高对比度和减弱动效的设计参考 [Sea of Thieves 辅助设置](https://www.seaofthieves.com/accessibility)。上表尺寸根据本作的横屏画布和文字实测制定。
- 两端共享字库。由 [Google Fonts 中的 Noto Sans SC](https://github.com/google/fonts/blob/main/ofl/notosanssc/METADATA.pb) 截取中英文字形并生成 520 / 760 两种静态字重，内部命名 Tidebreak Sans，许可见 [SIL OFL 1.1](../app/src/main/assets/fonts/OFL.txt)。
- 标题字、图标、港口、海图和三桅船由本目录的 Java 绘图程序生成，随应用离线加载。
