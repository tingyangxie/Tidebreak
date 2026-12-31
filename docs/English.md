<p align="center">
  <img src="../Tidebreak/app/src/main/res/drawable-nodpi/crest.png" width="96" height="96" alt="Tidebreak app icon">
</p>

<h1 align="center"><img src="brand/tidebreak.png" width="310" alt="Tidebreak · 浪间齐射"></h1>

<p align="center">
  Mobile Application Development · Individual Project<br>
  <strong>Xie Tingyang 解汀阳</strong>　·　<code>1230019461</code>
</p>

<p align="center">
  <a href="https://tingyangxie.github.io/Tidebreak/?lang=en#play" title="Play now"><img src="brand/trial-en.png" width="206" alt="Play now"></a>
  <a href="https://tingyangxie.github.io/Tidebreak/?lang=en#watch" title="Playthrough 02:15"><img src="brand/play-en.png" width="206" alt="Playthrough 02:15"></a>
  <a href="https://github.com/tingyangxie/Tidebreak/releases/download/v8.1.0/XieTingyang_1230019461_Project.zip" title="解汀阳_1230019461_项目作业.zip"><img src="brand/package-en.png" width="206" alt="Download full project ZIP"></a>
</p>

<p align="center">
  <a href="https://tingyangxie.github.io/Tidebreak/report.pdf" title="report.pdf · 10 pages"><strong>Project report (PDF)</strong></a> ·
  <a href="https://github.com/tingyangxie/Tidebreak/releases/download/v8.1.0/Tidebreak.apk" title="Android 7.0+ · Program/Tidebreak.apk">Android APK</a> ·
  <a href="https://github.com/tingyangxie/Tidebreak/releases/download/v8.1.0/Tidebreak.jar" title="Java 17 · Program/Tidebreak.jar">Desktop JAR</a> ·
  <a href="https://tingyangxie.github.io/Tidebreak/?lang=en#film" title="Videos/宣传片.mp4">Trailer 00:36</a> ·
  <a href="../README.md" title="简体中文">简体中文</a>
</p>

<p align="center">
  <a href="https://tingyangxie.github.io/Tidebreak/?lang=en#film" title="Videos/宣传片.mp4">
    <picture>
      <source media="(prefers-reduced-motion: reduce)" srcset="media/harbor.jpg">
      <img src="media/under-sail.webp" width="100%" alt="Under Sail, silent preview. Sail out of port, fire across the swell, tow the skiffs and face the flagship.">
    </picture>
  </a>
</p>

**Play offline**　Extract the [full ZIP](https://github.com/tingyangxie/Tidebreak/releases/download/v8.1.0/XieTingyang_1230019461_Project.zip), open `StartHere.html` and choose **EN → Play now**. The same folder contains `report.pdf`. [See the result at 01:30](https://tingyangxie.github.io/Tidebreak/?lang=en#clear).

<h2><picture><source media="(max-width: 600px)" srcset="brand/seas-en-small.png"><img src="brand/seas-en.png" width="100%" alt="Three seas"></picture></h2>

| 00:14 · Coral Bay | 00:27 · Dusk Strait | 00:56 · Storm's Eye |
| :---: | :---: | :---: |
| [![Patrol boat](media/reef.jpg)](media/reef.jpg) | [![Towing two skiffs](media/rescue.jpg)](media/rescue.jpg) | [![Purple flagship](media/storm.jpg)](media/storm.jpg) |
| Sink the red patrol boat | Tow both skiffs to the lighthouse | Sink the purple flagship |

Clear all three missions to win. Time and hull condition affect bonus medals only. **Moon Hunt** is an optional voyage. Stop at each of the three relics and bring them back to port.

<details>
<summary>See the result, chart and night voyage</summary>

| 01:30 · All clear | 01:34 · Chart | 01:39 · Moon Hunt |
| :---: | :---: | :---: |
| [![Eight of nine medals](media/victory.jpg)](media/victory.jpg) | [![Saved campaign results](media/chart.jpg)](media/chart.jpg) | [![Salvage by moonlight](media/night.jpg)](media/night.jpg) |

The continuous recording comes from an Android 15 emulator. A [separate test app](../Tidebreak/app/src/androidTest/java/io/tidebreak/PracticeHelm.java) supplied touch input. Two waves interrupted aim in the flagship battle. The run finished with 14 hull points and eight of nine medals. The game APK is played manually.

</details>

<h2><picture><source media="(max-width: 600px)" srcset="brand/controls-en-small.png"><img src="brand/controls-en.png" width="100%" alt="Controls"></picture></h2>

In the browser, the first mission starts on your first input. You can return to the menu and resume until you reload or close the page. On Android and desktop, choose **EN → Set sail** for the four-page tutorial.

| | Touch | Desktop |
| --- | --- | --- |
| Steer | Left stick | WASD or arrow keys |
| Aim and fire | Drag the right stick and release | Hold the left mouse button and release |
| Cancel | Return the stick to center | Right-click |
| Dash | Tap Dash or double-tap the left stick | Space or Shift |
| Pause | Top-right pause button | Esc |

Hold for at least 0.36 seconds to fire. After about two seconds the cone turns gold and the three shells group tightly. A wave breaks focus. Keep holding to aim again.

<h2><picture><source media="(max-width: 600px)" srcset="brand/build-en-small.png"><img src="brand/build-en.png" width="100%" alt="Build and test"></picture></h2>

In Android Studio, open `Code/` from the submission or [Tidebreak/](../Tidebreak/) from this repository. Use JDK 17 and Android SDK 35.

<details>
<summary>Build commands and source map</summary>

```sh
cd Tidebreak                 # From a clone. In the extracted package, use Code instead.
./gradlew assembleDebug       # Windows uses gradlew.bat assembleDebug
./gradlew -p web bundle      # Recompile the browser version (optional)
sh tests/check.sh
sh desktop/build.sh --test
java -jar build/Tidebreak.jar
```

On macOS, double-click `试玩游戏.command` in the clone to play. Running `重新构建.command` writes `Tidebreak.apk` and `Tidebreak.jar` to `试玩版/Program/` and leaves the submission intact.

- [Mission.java](../Tidebreak/app/src/main/java/io/tidebreak/Mission.java) defines how each mission ends.
- [Battle.java](../Tidebreak/app/src/main/java/io/tidebreak/Battle.java) updates wind, steering, aim and shell trajectories at 60 Hz.
- [SeaReplay.java](../Tidebreak/app/src/main/java/io/tidebreak/SeaReplay.java) runs the opening sequence without touching player progress.

</details>

[Game manual](../Tidebreak/README.md) · [Verification](Verification.md) · [Art and fonts](../Tidebreak/art/INTERFACE.md) · [Audio credits](../Tidebreak/art/RECORDINGS.md) · [Browser build](../Tidebreak/web/README.md) · [Packaging and deployment](port/README.md)
