# Tidebreak · 浪间齐射

[中文首页](../README.md) · [Download the complete submission](https://github.com/tingyangxie/Tidebreak/releases/download/v8.0.0/Tidebreak-v8-Submission.zip)

**Individual Project, option 3 — custom game.** Steer a sailing ship, rescue two skiffs and challenge the flagship. The Android game and desktop version use the same Java simulation. After installation, neither version needs a network connection.

## Run the game

1. Extract the whole submission. Open `index.html` for the video chapters, or open the two MP4 files directly.
2. Install `Tidebreak-v8.apk` on Android 7.0 or later. This is a debug build for assessment. Alternatively, run `java -jar Tidebreak-v8.jar` with Java 17 on a desktop.
3. Tap to skip the opening. Select **EN** at the top right if necessary. Choose **Set sail** to start the four-page tutorial. **Field guide** reopens it at any time from the title screen.

| Action | Touch | Desktop |
| --- | --- | --- |
| Steer | Push the left stick | WASD or arrows |
| Fire | Drag the right stick, then release | Hold the left mouse button, then release |
| Cancel | Return the right stick to center | Right-click |
| Dash | Tap Dash or double-tap the left stick | Space or Shift |
| Pause | Pause button or Back | Esc |

Hold for at least 0.36 seconds. A gold cone signals full focus after about two seconds. A wave resets focus for both sides. Keep holding to refocus. Red cones mark incoming fire and red circles warn of lightning. Green crates restore 25 hull points.

## Verify completion

The two-minute **Walkthrough** is a continuous Android 15 emulator capture with in-game audio. A separate instrumentation APK sent touch events. The submitted game has no test driver. Select English subtitles in a compatible player or use the subtitle menu under the video on the offline page. The standalone 36-second **Trailer** is the opening animation.

| Video | Objective |
| --- | --- |
| 00:10 | Review the illustrated tutorial. |
| 00:22 | Coral Bay — sink the red patrol boat. |
| 00:37 | Dusk Strait — enter both skiff rings and tow the pair to the lighthouse. No shots are required. |
| 01:04 | Storm’s Eye — sink the purple flagship. Each surviving escort reduces damage to it by 30%. |
| 01:23 | The results screen confirms all three seas cleared. This run earned nine medals. |
| 01:25 | Revisit the chart to see saved progress. |
| 01:31 | Optional Moon Hunt — stop at each glowing marker, recover three relics and return to port. |

Each mission unlocks the next. Losing all hull points allows a retry. Time and remaining hull affect bonus medals only. Moon Hunt is independent of the campaign.

![Final result with all nine medals](media/victory.jpg)

Open the `Tidebreak` folder in Android Studio with JDK 17 and Android SDK 35. Run `./gradlew assembleDebug` there, or `gradlew.bat assembleDebug` on Windows. See [mission rules](../Tidebreak/app/src/main/java/io/tidebreak/Mission.java), [device test](../Tidebreak/app/src/androidTest/java/io/tidebreak/VoyageTest.java) and [verification notes](Verification.md).
