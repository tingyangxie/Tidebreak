package io.tidebreak;

import static android.os.SystemClock.sleep;
import static io.tidebreak.Layout.Action.*;
import static java.lang.Math.*;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.*;
import java.io.*;

/** Device test in a separate APK. Only sends touch events. Never changes game state directly. */
public class VoyageTest extends Instrumentation {
  MainActivity.Board board;
  Game game;
  Bundle result = new Bundle();
  long downTime;
  int w, h;
  float scale;
  boolean capture, english, tour, openings, arrival, gameplay;
  Tap audio;
  long origin;

  // Optional test-only copy of the final interleaved mix. No microphone or system recording.
  static final class Tap implements Soundscape.Device {
    final Soundscape.Device downstream;
    BufferedOutputStream stream;
    final byte[] bytes = new byte[Soundscape.BLOCK * 4];
    long frames, firstSample;
    final StringBuilder clock = new StringBuilder();

    Tap(Soundscape.Device downstream, File dir, boolean capture) throws IOException {
      this.downstream = downstream;
      if (capture)
        stream = new BufferedOutputStream(new FileOutputStream(new File(dir, "mix.pcm")), 65536);
    }

    public void open() {}

    public void write(short[] samples) throws IOException {
      synchronized (this) {
        if (frames == 0) firstSample = SystemClock.elapsedRealtimeNanos();
        if (stream != null) {
          // Every half-second, note device time for aligning screenrecord after audio stalls.
          if (frames % (Soundscape.RATE / 2) == 0) {
            if (frames > 0) clock.append(',');
            clock.append((SystemClock.elapsedRealtimeNanos() - firstSample) / 1000000);
          }
          for (int i = 0; i < samples.length; ++i) {
            bytes[i * 2] = (byte) samples[i];
            bytes[i * 2 + 1] = (byte) (samples[i] >> 8);
          }
          stream.write(bytes);
        }
        frames += samples.length / 2;
      }
      downstream.write(samples);
    }

    public synchronized void close() {
      if (stream != null) {
        try {
          stream.close();
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        } finally {
          stream = null;
        }
      }
    }
  }

  void stopTap() {
    if (audio == null) return;
    board.mixer.device = audio.downstream;
    audio.close();
    result.putLong("frames", audio.frames);
    if (capture) {
      result.putLong("pcmStartNs", audio.firstSample);
      result.putString("pcmHalfSecondsMs", audio.clock.toString());
    }
    result.putLong("elapsed", SystemClock.elapsedRealtime() - origin);
    audio = null;
  }

  @Override
  public void onCreate(Bundle args) {
    super.onCreate(args);
    capture = args != null && "yes".equals(args.getString("capture"));
    english = args != null && "yes".equals(args.getString("english"));
    tour = args != null && "yes".equals(args.getString("tour"));
    gameplay = args != null && "yes".equals(args.getString("gameplay"));
    arrival = args != null && "yes".equals(args.getString("arrival"));
    openings = args != null && "yes".equals(args.getString("openings"));
    start();
  }

  @Override
  public void onStart() {
    try {
      Intent intent = new Intent(getTargetContext(), MainActivity.class);
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
      Activity activity = startActivitySync(intent);
      sleep(1800);
      runOnMainSync(
          () -> {
            board =
                (MainActivity.Board)
                    ((ViewGroup) activity.findViewById(android.R.id.content)).getChildAt(0);
            game = board.game;
            w = game.w;
            h = game.h;
            scale = board.scale;
            result.putString("viewport", w + "x" + h + " insets " + board.safe.toShortString());
          });
      if (board.mixer.failure != null) throw board.mixer.failure;
      audio = new Tap(board.mixer.device, getTargetContext().getFilesDir(), capture);
      origin = SystemClock.elapsedRealtime();
      board.mixer.device = audio;
      if (game.page == Game.Page.INTRO) {
        if (openings || arrival) {
          if (arrival && game.opening.style != Opening.SHOWCASE)
            throw new AssertionError("Feature was not the default");
          watch(Game.Page.HOME, 0);
          sleep(1350);
        } else tap(SKIP);
      } else if (arrival) throw new AssertionError("Use an unused profile for the automatic film");
      expect(Game.Page.HOME);
      if (english != game.english) tap(LANGUAGE);
      if (openings) {
        tap(FILMS);
        expect(Game.Page.GALLERY);
        sleep(1200);
        for (int i = 0; i < Opening.LENGTH.length; i++) {
          tap(Layout.FILM_OPTIONS[i]);
          if (game.opening.style != i) throw new AssertionError("Selection");
          tap(PREVIEW);
          expect(Game.Page.INTRO);
          if (Opening.feature(i)) {
            watch(Game.Page.HOME, i + 1);
            sleep(680);
            tap(FILMS);
          } else watch(Game.Page.GALLERY, i + 1);
          sleep(330);
        }
        tap(AUTOPLAY);
        if (!game.opening.everyLaunch) throw new AssertionError("Toggle auto");
        tap(AUTOPLAY);
        tap(SCORE);
        tap(PREVIEW);
        sleep(580);
        tap(SKIP);
        expect(Game.Page.GALLERY);
        tap(SCORE);
        tap(GALE);
        tap(BACK);
        expect(Game.Page.HOME);
        stopTap();
        if (board.mixer.failure != null) throw board.mixer.failure;
        finish(Activity.RESULT_OK, result);
        return;
      }
      if (tour) {
        sleep(1100);
        tap(SETTINGS);
        sleep(950);
        tap(english ? ZH : EN);
        sleep(800);
        tap(SEA_LESS);
        exerciseSlider();
        sleep(640);
        tap(SEA_MORE);
        tap(FX_MORE);
        tap(CONTRAST);
        sleep(600);
        tap(FILMS);
        sleep(710);
        tap(LOG);
        sleep(680);
        tap(STORM);
        sleep(750);
        tap(GALE);
        tap(BACK);
        expect(Game.Page.SETTINGS);
        tap(CLOSE);
        sleep(900);
        tap(LANGUAGE);
        sleep(940);
      }
      if (gameplay) {
        sleep(2180);
        result.putLong("guide", SystemClock.elapsedRealtime() - origin);
      }
      if (game.english != english) throw new AssertionError("Language toggle");
      tap(SAIL);
      if (game.page == Game.Page.CHART) {
        tap(GUIDE);
      }
      for (int i = 0; i < Game.LESSONS; i++) {
        expect(Game.Page.GUIDE);
        sleep(gameplay ? (i == 0 || i == 3 ? 2360 : 2930) : 1100);
        tap(NEXT);
      }
      if (game.page == Game.Page.CHART) {
        tap(AREA1);
        tap(LAUNCH);
      }
      for (int i = 0; i < 3; i++) {
        expect(Game.Page.PLAY);
        if (gameplay) result.putLong("start" + i, SystemClock.elapsedRealtime() - origin);
        if (i == 0 && !gameplay) {
          sleep(900);
          tap(PAUSE);
          expect(Game.Page.PAUSED);
          sleep(1150);
          if (tour) {
            double t = game.battle.time;
            tap(SETTINGS);
            if (!capture) {
              tap(FILMS);
              tap(PREVIEW);
              sleep(870);
              tap(SKIP);
              tap(BACK);
              expect(Game.Page.SETTINGS);
            }
            tap(english ? ZH : EN);
            sleep(600);
            tap(CLOSE);
            expect(Game.Page.PAUSED);
            if (game.battle.time != t) throw new AssertionError("Combat ran behind settings");
            sleep(900);
          }
          tap(RESUME);
        }
        if (gameplay) practice(i);
        else sail(i);
        expect(i == 2 ? Game.Page.COMPLETE : Game.Page.WON);
        result.putString(
            "stage" + i,
            "HP "
                + game.battle.player.hp
                + ", time "
                + game.battle.time
                + ", stars "
                + game.battle.stars()
                + ", salvos "
                + game.battle.salvos
                + ", hits "
                + game.battle.hits);
        sleep(gameplay ? (i == 2 ? 3380 : 2240) : 950);
        tap(PRIMARY);
      }
      expect(Game.Page.HOME);
      tap(SAIL);
      expect(Game.Page.CHART);
      if (gameplay) result.putLong("chart", SystemClock.elapsedRealtime() - origin);
      sleep(gameplay ? 1540 : 900);
      if (tour || gameplay) {
        tap(AREA2);
        sleep(1120);
        if (tour) {
          tap(AREA1);
          sleep(1160);
        }
        tap(AREA3);
        sleep(960);
      }
      tap(BACK);
      if (english != game.english) tap(LANGUAGE);
      expect(Game.Page.HOME);
      if (gameplay) result.putLong("night", SystemClock.elapsedRealtime() - origin);
      tap(NIGHT);
      expect(Game.Page.GUIDE);
      sleep(gameplay ? 2400 : 1000);
      tap(NEXT);
      expect(Game.Page.PLAY);
      if (gameplay) result.putLong("start3", SystemClock.elapsedRealtime() - origin);
      sailNight();
      expect(Game.Page.WON);
      result.putInt("relics", game.battle.dive.collected);
      result.putInt("expeditions", game.dives);
      sleep(gameplay ? 1950 : 1200);
      tap(SECONDARY);
      expect(Game.Page.HOME);
      sleep(gameplay ? 2300 : 650);
      stopTap();
      if (board.mixer.failure != null) throw board.mixer.failure;
      if (abs(result.getLong("frames") * 1000. / Soundscape.RATE / result.getLong("elapsed") - 1)
          > .05) throw new AssertionError("Audio clock drift exceeds 5%");
      finish(Activity.RESULT_OK, result);
    } catch (Throwable t) {
      stopTap();
      result.putString("error", android.util.Log.getStackTraceString(t));
      finish(Activity.RESULT_CANCELED, result);
    }
  }

  void exerciseSlider() {
    runOnMainSync(
        () -> {
          game.layout.arrange();
          Layout.Slot bar = game.layout.get(FX_LEVEL);
          int initial = game.fxVolume;
          send(MotionEvent.ACTION_DOWN, bar.x, bar.y);
          send(MotionEvent.ACTION_MOVE, bar.x - 110, bar.y);
          if (game.fxVolume != 0) throw new AssertionError("Slider minimum");
          send(MotionEvent.ACTION_CANCEL, bar.x, bar.y);
          if (game.fxVolume != initial) throw new AssertionError("Interrupted slider");
          send(MotionEvent.ACTION_DOWN, bar.x - 2 * Layout.STEP, bar.y);
        });
    for (int i = 1; i <= 3; i++) {
      sleep(190);
      int step = i;
      runOnMainSync(
          () -> {
            Layout.Slot bar = game.layout.get(FX_LEVEL);
            send(MotionEvent.ACTION_MOVE, bar.x + (step - 2) * Layout.STEP, bar.y);
            if (game.fxVolume != step + 1) throw new AssertionError("Slider tracking");
          });
    }
    sleep(150);
    runOnMainSync(
        () -> {
          Layout.Slot bar = game.layout.get(FX_LEVEL);
          send(MotionEvent.ACTION_UP, bar.x + Layout.STEP, bar.y);
          if (game.store.read("effectsVolume", -1) != 4)
            throw new AssertionError("Slider persistence");
          result.putString("volume", "cancel, drag and release");
        });
  }

  void watch(Game.Page destination, int n) {
    long start = SystemClock.elapsedRealtime(),
        limit = start + Opening.LENGTH[game.opening.style] * 1000L + 15000;
    double initial = game.opening.time;
    long[] last = {0}, worst = {0}, draws = {0};
    boolean[] done = {false};
    while (!done[0] && SystemClock.elapsedRealtime() < limit) {
      runOnMainSync(
          () -> {
            if (board.last != last[0]) {
              if (last[0] != 0) worst[0] = Math.max(worst[0], board.last - last[0]);
              last[0] = board.last;
              draws[0]++;
            }
            done[0] = game.page != Game.Page.INTRO;
          });
      if (!done[0]) sleep(12);
    }
    expect(destination);
    long elapsed = SystemClock.elapsedRealtime() - start;
    result.putString(
        "film" + n,
        elapsed
            + " ms, "
            + draws[0]
            + " sampled frames, longest gap "
            + (worst[0] / 1000000)
            + " ms");
    if (abs(initial + elapsed * .001 - Opening.LENGTH[game.opening.style]) > 1.5)
      throw new AssertionError("Timeline drift");
  }

  void expect(Game.Page page) {
    if (game.page != page) throw new AssertionError("Expected " + page + " but got " + game.page);
  }

  void tap(Layout.Action action) {
    runOnMainSync(
        () -> {
          game.layout.arrange();
          Layout.Slot slot = game.layout.get(action);
          if (!slot.enabled || !slot.visible)
            throw new AssertionError("No " + action + " on " + game.page);
          send(MotionEvent.ACTION_DOWN, slot.x, slot.y);
          send(MotionEvent.ACTION_UP, slot.x, slot.y);
        });
    sleep(220);
  }

  // Keep only input timing and outcome data, so subtitle cues can be checked against the
  // same continuous take. All coordinates below are passed through the normal touch listener.
  void practice(int index) {
    PracticeHelm helm = new PracticeHelm();
    StringBuilder events = new StringBuilder();
    int[] last = {-1, -1, -1, -1, -1, -1};
    long until = SystemClock.uptimeMillis() + 85000;
    boolean[] done = {false};
    double left = 110, right = w - 110, y = h - 105;
    runOnMainSync(() -> send(MotionEvent.ACTION_DOWN, left, y));
    while (!done[0] && SystemClock.uptimeMillis() < until) {
      runOnMainSync(
          () -> {
            Battle b = game.battle;
            long stamp = SystemClock.elapsedRealtime() - origin;
            int[] stats = {
              b.hits, b.player.hp, b.disrupted, b.towed.size(), b.armor(), b.enemies.size()
            };
            if (!java.util.Arrays.equals(last, stats)) {
              events.append(stamp).append("=").append(java.util.Arrays.toString(stats)).append(";");
              System.arraycopy(stats, 0, last, 0, stats.length);
            }
            double x = left + helm.leftX, v = y + helm.leftY;
            if (b.ended || game.page != Game.Page.PLAY) {
              if (game.trigger == 1) send(MotionEvent.ACTION_POINTER_UP | 256, x, v, right, y);
              send(MotionEvent.ACTION_UP, x, v);
              result.putLong("end" + index, stamp);
              done[0] = true;
              return;
            }
            helm.sample(b);
            x = left + helm.leftX;
            v = y + helm.leftY;
            double rx = right + helm.rightX, ry = y + helm.rightY;
            if (helm.press) send(MotionEvent.ACTION_POINTER_DOWN | 256, x, v, right, y);
            if (game.trigger == 1) {
              send(MotionEvent.ACTION_MOVE, x, v, rx, ry);
              if (helm.dash) {
                send(MotionEvent.ACTION_POINTER_DOWN | 512, x, v, rx, ry, game.boostX(), h - 72);
                send(MotionEvent.ACTION_POINTER_UP | 512, x, v, rx, ry, game.boostX(), h - 72);
              }
              if (helm.release) {
                events.append(stamp).append("@").append(Math.round(1000 * b.focus)).append(";");
                send(MotionEvent.ACTION_POINTER_UP | 256, x, v, rx, ry);
              }
            } else {
              send(MotionEvent.ACTION_MOVE, x, v);
              if (helm.dash) {
                send(MotionEvent.ACTION_POINTER_DOWN | 256, x, v, game.boostX(), h - 72);
                send(MotionEvent.ACTION_POINTER_UP | 256, x, v, game.boostX(), h - 72);
              }
            }
          });
      sleep(39);
    }
    result.putString("events" + index, events.toString());
    result.putInt("waves" + index, game.battle.disrupted);
    sleep(1100);
  }

  void sail(int index) {
    long end = SystemClock.uptimeMillis() + 85000;
    double[] stick = {110, h - 105};
    double[] aim = {w - 110, h - 105};
    boolean[] done = {false}, held = {false};
    double[] nextBoost = {5.25};
    runOnMainSync(() -> send(MotionEvent.ACTION_DOWN, stick[0], stick[1]));
    while (!done[0] && SystemClock.uptimeMillis() < end) {
      runOnMainSync(
          () -> {
            Battle b = game.battle;
            if (b.ended || game.page != Game.Page.PLAY) {
              done[0] = true;
              return;
            }
            Battle.Body n = b.nearest();
            double a;
            if (b.mission == Mission.RESCUE) {
              Battle.Body target = b.boats.isEmpty() ? b.harbor : b.boats.get(0);
              a = b.player.bearing(target);
            } else {
              double d = b.player.range(n);
              a = b.player.bearing(n) - (d > 315 ? .55 : d < 135 ? 1.92 : 1.48);
            }
            stick[0] = 110 + 60 * cos(a);
            stick[1] = h - 105 + 60 * sin(a);
            if (n == null || b.mission == Mission.RESCUE) {
              send(MotionEvent.ACTION_MOVE, stick[0], stick[1]);
              return;
            }
            double lead = b.leadTime(n);
            double direction =
                atan2(
                    n.y + sin(n.angle) * n.speed * lead - b.player.y,
                    n.x + cos(n.angle) * n.speed * lead - b.player.x);
            aim[0] = w - 110 + 60 * cos(direction);
            aim[1] = h - 105 + 60 * sin(direction);
            if (!held[0] && b.player.cd < 1.3) {
              send(MotionEvent.ACTION_POINTER_DOWN | 256, stick[0], stick[1], w - 110, h - 105);
              held[0] = true;
            }
            if (held[0]) {
              send(MotionEvent.ACTION_MOVE, stick[0], stick[1], aim[0], aim[1]);
              if (index == 2 && b.time > nextBoost[0]) {
                send(
                    MotionEvent.ACTION_POINTER_DOWN | 512,
                    stick[0],
                    stick[1],
                    aim[0],
                    aim[1],
                    w - 243,
                    h - 72);
                send(
                    MotionEvent.ACTION_POINTER_UP | 512,
                    stick[0],
                    stick[1],
                    aim[0],
                    aim[1],
                    w - 243,
                    h - 72);
                nextBoost[0] += 6;
              }
              if (b.focus >= Battle.FOCUS_TIME
                  && b.player.cd == 0
                  && !(index == 0 && b.time > 3.25 && b.disrupted == 0 && b.time < 7.9)) {
                send(MotionEvent.ACTION_POINTER_UP | 256, stick[0], stick[1], aim[0], aim[1]);
                held[0] = false;
              }
            } else send(MotionEvent.ACTION_MOVE, stick[0], stick[1]);
          });
      sleep(38);
    }
    runOnMainSync(
        () -> {
          if (held[0])
            send(MotionEvent.ACTION_POINTER_UP | 256, stick[0], stick[1], aim[0], aim[1]);
          send(MotionEvent.ACTION_UP, stick[0], stick[1]);
        });
    result.putInt("waves" + index, game.battle.disrupted);
    sleep(1100);
  }

  void sailNight() {
    long deadline = SystemClock.uptimeMillis() + 50000;
    boolean[] done = {false}, sailing = {false};
    double[] stick = {110, h - 105};
    while (!done[0] && SystemClock.uptimeMillis() < deadline) {
      runOnMainSync(
          () -> {
            Battle b = game.battle;
            if (b.ended || game.page != Game.Page.PLAY) {
              if (sailing[0]) send(MotionEvent.ACTION_UP, stick[0], stick[1]);
              done[0] = true;
              return;
            }
            double x = b.harbor.x, y = b.harbor.y;
            if (!b.dive.complete()) {
              double closest = Double.POSITIVE_INFINITY;
              for (Dive.Site point : b.dive.sites)
                if (!point.recovered) {
                  double d = hypot(point.x - b.player.x, point.y - b.player.y);
                  if (d < closest) {
                    closest = d;
                    x = point.x;
                    y = point.y;
                  }
                }
            }
            double dist = hypot(x - b.player.x, y - b.player.y);
            if (dist < 36) {
              if (sailing[0]) send(MotionEvent.ACTION_UP, stick[0], stick[1]);
              sailing[0] = false;
            } else {
              if (!sailing[0]) send(MotionEvent.ACTION_DOWN, 110, h - 105);
              double force = min(gameplay ? 55 + 4 * sin(b.time * 2.3) : 60, dist * .84);
              stick[0] = 110 + force * (x - b.player.x) / dist;
              stick[1] = h - 105 + force * (y - b.player.y) / dist;
              send(MotionEvent.ACTION_MOVE, stick[0], stick[1]);
              sailing[0] = true;
            }
          });
      sleep(38);
    }
    sleep(1100);
  }

  void send(int action, double... xy) {
    int count = xy.length / 2;
    MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[count];
    MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[count];
    for (int i = 0; i < count; i++) {
      props[i] = new MotionEvent.PointerProperties();
      props[i].id = i;
      props[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
      coords[i] = new MotionEvent.PointerCoords();
      coords[i].x = board.safe.left + (float) xy[i * 2] * scale;
      coords[i].y = board.safe.top + (float) xy[i * 2 + 1] * scale;
      coords[i].pressure = 1;
      coords[i].size = 1;
    }
    long time = SystemClock.uptimeMillis();
    if (action == MotionEvent.ACTION_DOWN) downTime = time;
    MotionEvent e =
        MotionEvent.obtain(
            downTime,
            time,
            action,
            count,
            props,
            coords,
            0,
            0,
            1,
            1,
            0,
            0,
            InputDevice.SOURCE_TOUCHSCREEN,
            0);
    board.dispatchTouchEvent(e);
    e.recycle();
  }
}
