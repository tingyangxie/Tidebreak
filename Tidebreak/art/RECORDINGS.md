# 浪间齐射 · 录音来源与处理

游戏使用以下 19 条 Freesound 录音的片段。各作品在取用时均列为 [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/)。表中链接指向上传者的作品页。

| 本地源文件 | 录音与上传者 | 游戏中的用途 |
| --- | --- | --- |
| `deck.mp3` | [Sailboat Bow by myLoop](https://freesound.org/people/myLoop/sounds/852108/) | 航行加速时的船首破水 |
| `sea.mp3` | [WavesOnTheShore.wav by richardemoore](https://freesound.org/people/richardemoore/sounds/260263/) | 海面底噪与近浪的涌水声 |
| `surf.mp3` | [Crashing Waves into Rocks 3 by amholma](https://freesound.org/people/amholma/sounds/376794/) | 浪峰、落水、沉船时的回水 |
| `water.mp3` | [Rocks Thrown in Water by Kraftaggregat](https://freesound.org/people/Kraftaggregat/sounds/737644/) | 炮弹入水、冲刺与接艇的水花 |
| `gun.mp3` | [Cannon Shot by qubodup](https://freesound.org/people/qubodup/sounds/187767/) | 近处主炮的冲击和户外尾声 |
| `boom.mp3` | [Cannon shots.wav by Andykub](https://freesound.org/people/Andykub/sounds/415293/) | 敌炮、远处余响和命中时的低频 |
| `fort.mp3` | [Cannon fire.WAV by t-man95](https://freesound.org/people/t-man95/sounds/553240/) | 齐射中相邻炮位的短促起响 |
| `wood.mp3` | [R29-30-Breaking Wooden Poles.wav by craigsmith](https://freesound.org/people/craigsmith/sounds/481936/) | 船板中弹、修复和沉没 |
| `crack.mp3` | [Wood crack_1.wav by o_ciz](https://freesound.org/people/o_ciz/sounds/475414/) | 碎木断裂 |
| `timber.mp3` | [R28-03-Large Wood Ship Creaking.wav by craigsmith](https://freesound.org/people/craigsmith/sounds/483355/) | 急转与受浪时的船体受力声 |
| `pulley.mp3` | [G27-04-Wood Pulley Creak.wav by craigsmith](https://freesound.org/people/craigsmith/sounds/438350/) | 停船打捞的绞盘 |
| `lock.mp3` | [Bolt lock.WAV by DDT197](https://freesound.org/people/DDT197/sounds/445774/) | 稳瞄、接艇和修复的金属锁扣 |
| `latch.mp3` | [Latch Clicks 2 by Nightflame](https://freesound.org/people/Nightflame/sounds/397595/) | 界面按键、炮闩与打捞收缆 |
| `bell.mp3` | [Ship Bell Single Ring by Sojan](https://freesound.org/people/Sojan/sounds/353233/) | 返港、打捞和获胜的船钟 |
| `breeze.mp3` | [G56-26-Steady Blowing Wind.wav by craigsmith](https://freesound.org/people/craigsmith/sounds/438881/) | 航行风声 |
| `downpour.mp3` | [Light Rain by soundrecorder7](https://freesound.org/people/soundrecorder7/sounds/167034/) | 阵雨和风暴的雨幕 |
| `sky.mp3` | [Thunder Clap And Rumble #7 by Kinoton](https://freesound.org/people/Kinoton/sounds/760214/) | 闪电后的雷声 |
| `bolt.mp3` | [Thunder Clap And Rumble #3 by Kinoton](https://freesound.org/people/Kinoton/sounds/521096/) | 第二种雷声 |
| `gulls.mp3` | [Gull.wav by nigelcoop](https://freesound.org/people/nigelcoop/sounds/73497/) | 浅湾与暮色海峡的远处海鸥 |

## 航行与战斗的混音

游戏随附 54 条短音效与 4 条环境循环，均为 24 kHz、16 位单声道 WAV。手机和桌面共用 `Soundscape`，在运行时合成为 48 kHz 双声道。游戏与常规构建均离线运行，无需录音权限。

剪辑表在 [effects.py](effects.py)。炮击分为近炮、相邻炮口和远处混响。命中声用木杆断裂和短低频冲击叠加。每条循环都做了 0.85 秒交叉淡化，循环接点放在原始录音的连续样本之间。左右环境声采用不同起点，航速、风雨和浪峰位置会改变各层音量。

在项目的 `Tidebreak` 目录执行 `python3 art/effects.py` 可离线检查上述 58 个 WAV 文件。若要重新剪辑，准备 Python 3、NumPy、SciPy 和 FFmpeg，按 [recordings.tsv](recordings.tsv) 中的公开预览地址保存 MP3 并核对 SHA-256，再运行 `python3 art/effects.py <录音目录>`。脚本会替换项目内的 WAV。原录音和第三方库不随 Git 仓库分发。不同版本的解码器可能产生少量量化差异。

## 第五版开场

三首开场配乐和一组翻纸、笔尖划动与盖章声由 OpenAI Sound 为本项目生成。配乐分别配合旭日下的出海、纸上海图和风暴夜战。手动预览与自动播放共用同一套混音，游戏中关闭开场配乐会保留环境音和拟音，总静音会同时关闭所有声音。

[处理脚本](scores.py) 将配乐转为 24 kHz、16 位双声道 PCM，分别保留 12、12、13 秒并做入场与收尾淡化。另一条源录音剪为三段独立的单声道拟音。游戏用独立通道实时混合，开炮或雷鸣时短暂调低配乐，跳过时淡出。战斗期间延续原有环境声。

游戏所需的 `score0.wav` 至 `score2.wav` 与 `desk0.wav` 至 `desk2.wav` 已在仓库内。若需重新处理本机保存的四条源录音，可在 `Tidebreak` 下执行 `python3 art/scores.py ../.tools/v5/score`，需要 FFmpeg。游戏本身无需联网。

## 第六版《风暴归航》

OpenAI Sound 为正片生成一首 36 秒原创器乐曲和两组拟音。音乐里的长笛、竖琴、弦乐与铜管贯穿出港、海战、归航。两端共用的 `Soundscape` 实时混合独立的音乐、环境和音效通道。

| 音频 | 用途 |
| --- | --- |
| `score3.wav` | 24 kHz 双声道配乐，11.6 秒的低号对应红帆现身，约 25 秒的重音对应命中，尾声对应灯塔和标题 |
| `passage0.wav` 至 `passage3.wav` | 海鸟扑翼、帆布吃风、炮弹掠过和主桅断裂。飞行声会跟随画面左右移动 |
| `guns0.wav` 至 `guns2.wav` | 齐射后坐、远处回响和落水冲击。三个通道可与飞行声和断木声同时播放 |

海浪、风、雨和船首破水录音在片头与主菜单之间保留相位。风先于雨增强，归航时按相反顺序减弱。点击跳过会停止片中事件并淡出配乐。画面与拟音共用的时间点集中在 `Passage.java`，实机片段中的火炮和命中声来自独立演算的战局。正片单独固定音效的选取顺序与音高，之前的菜单点击或战斗不会改变正片音效。正常游玩仍会轮换音效。

游戏包和 Git 仓库已含全部播放文件。需要从本机的原始音轨重剪时，在 `Tidebreak` 目录执行 `python3 art/scores.py ../.tools/v5/score ../.tools/v6`。此操作使用 FFmpeg，原始 WAV 和配套文件只留在本机项目的隐藏目录。

## 第八版《四海航迹》

36 秒剪辑与《风暴归航》共用原曲 `score3.wav`。两片的敌舰开炮、水柱、舷炮和命中拟音共用 `Passage.java` 的节拍。四段实机按战局实际事件发声，关闭蓄瞄完成提示音。转场、风雨曲线和归港音效见 `Showcase.java`。片尾导出分为停在标题的 36 秒宣传片和保留菜单过渡的 38 秒版本，各自在结束前 0.68 秒淡出。

## 第七版《四海航迹》

OpenAI Sound 为这一版生成了连贯的 56 秒原创器乐曲。第七版的 `score4.wav` 已存至 `art/score4-v7.wav`，不随第八版打包。格式是 24 kHz、16 位双声道 PCM。音乐随出港、救援、风暴、夜航和返港连续播放。第七版的风雨曲线、转场拟音及配乐增益见标签 `v7.0.0` 下的 `Showcase.java`。海浪、炮弹、拖带、落雷和打捞等声音直接取自片中各段战局。镜头切入前的操舵和接艇过程不向播放器发送声音。

`Soundscape` 将各通道混为 48 kHz 双声道音频。画面延迟时，混音器只在收到新的画面时间后检查是否需要校时。短暂停顿中配乐继续向前播放。片尾与首页共享环境声，导出文件的最后 0.68 秒再单独淡出。

重建本机全部片头录音可在 `Tidebreak` 下执行 `python3 art/scores.py ../.tools/v5/score ../.tools/v6 ../.tools/v7`。仓库包含游戏实际播放的全部音频。连续试玩录屏的声音来自专用测试程序复制的游戏混音，未录入麦克风和其他应用的声音。
