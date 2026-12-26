package io.tidebreak;

import static android.os.SystemClock.sleep;
import static java.lang.Math.*;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.*;

/** Device test in a separate APK. Only sends touch events. Never changes game state directly. */
public class VoyageTest extends Instrumentation {
  MainActivity.Board board;
  Game game;
  Bundle result = new Bundle();
  long downTime;
  int w, h;
  float scale;
  final StringBuilder effects = new StringBuilder();

  @Override
  public void onCreate(Bundle args) {
    super.onCreate(args);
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
            // Log cue times so a silent emulator recording can use the game's own audio.
            Battle.Audio original = game.audio;
            long origin = SystemClock.elapsedRealtime();
            game.audio =
                id -> {
                  effects
                      .append(SystemClock.elapsedRealtime() - origin)
                      .append(',')
                      .append(id)
                      .append(' ');
                  original.play(id);
                };
            w = game.w;
            h = game.h;
            scale = board.scale;
          });
      expect(Game.Page.HOME);
      tap(w * .27, h / 2. + 46);
      if (game.page == Game.Page.CHART) {
        tap(w - 74, 45);
      }
      for (int i = 0; i < 3; i++) {
        expect(Game.Page.GUIDE);
        sleep(1100);
        tap(w / 2. + 216, h / 2. + 149);
      }
      if (game.page == Game.Page.CHART) tap(w / 2. - 258, h / 2. + 17);
      for (int i = 0; i < 3; i++) {
        expect(Game.Page.PLAY);
        if (i == 0) {
          sleep(900);
          tap(w - 50, 43);
          expect(Game.Page.PAUSED);
          sleep(1150);
          tap(w / 2., h / 2. - 40);
        }
        sail(i);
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
        sleep(950);
        tap(w / 2. + 126, h / 2. + 142);
      }
      expect(Game.Page.HOME);
      tap(w * .27, h / 2. + 46);
      expect(Game.Page.CHART);
      sleep(900);
      tap(64, 45);
      expect(Game.Page.HOME);
      tap(w * .27 - 84, h / 2. + 118);
      expect(Game.Page.GUIDE);
      sleep(1000);
      tap(w / 2. + 216, h / 2. + 149);
      expect(Game.Page.PLAY);
      sailNight();
      expect(Game.Page.WON);
      result.putInt("relics", game.battle.dive.collected);
      result.putInt("expeditions", game.dives);
      sleep(1200);
      tap(w / 2. - 126, h / 2. + 142);
      expect(Game.Page.HOME);
      sleep(650);
      result.putString("effects", effects.toString());
      finish(Activity.RESULT_OK, result);
    } catch (Throwable t) {
      result.putString("error", android.util.Log.getStackTraceString(t));
      finish(Activity.RESULT_CANCELED, result);
    }
  }

  void expect(Game.Page page) {
    if (game.page != page) throw new AssertionError("Expected " + page + " but got " + game.page);
  }

  void tap(double x, double y) {
    runOnMainSync(
        () -> {
          send(MotionEvent.ACTION_DOWN, x, y);
          send(MotionEvent.ACTION_UP, x, y);
        });
    sleep(220);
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
              double force = min(60, dist * .84);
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
      coords[i].x = (float) xy[i * 2] * scale;
      coords[i].y = (float) xy[i * 2 + 1] * scale;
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
