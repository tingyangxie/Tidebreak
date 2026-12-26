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
        sleep(3200);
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
                + game.battle.stars());
        sleep(2400);
        tap(w / 2. + 126, h / 2. + 142);
      }
      expect(Game.Page.HOME);
      tap(w * .27, h / 2. + 46);
      expect(Game.Page.CHART);
      sleep(2200);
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
    double fireX = w - 98, fireY = h - 99;
    double[] stick = {110, h - 105};
    runOnMainSync(
        () -> {
          send(MotionEvent.ACTION_DOWN, fireX, fireY);
          send(MotionEvent.ACTION_POINTER_DOWN | 256, fireX, fireY, stick[0], stick[1]);
        });
    boolean[] done = {false};
    double[] nextBoost = {4.9};
    while (!done[0] && SystemClock.uptimeMillis() < end) {
      runOnMainSync(
          () -> {
            Battle b = game.battle;
            if (b.ended || game.page != Game.Page.PLAY) {
              done[0] = true;
              return;
            }
            Battle.Body n = b.nearest();
            double d = b.player.range(n);
            double a =
                b.player.bearing(n)
                    + (index == 1 ? 1 : -1) * (d > 320 ? .5 : d < 125 ? 1.95 : 1.45);
            stick[0] = 110 + 60 * cos(a);
            stick[1] = h - 105 + 60 * sin(a);
            send(MotionEvent.ACTION_MOVE, fireX, fireY, stick[0], stick[1]);
            if (index == 2 && b.time > nextBoost[0]) {
              send(
                  MotionEvent.ACTION_POINTER_DOWN | 512,
                  fireX,
                  fireY,
                  stick[0],
                  stick[1],
                  w - 224,
                  h - 77);
              send(
                  MotionEvent.ACTION_POINTER_UP | 512,
                  fireX,
                  fireY,
                  stick[0],
                  stick[1],
                  w - 224,
                  h - 77);
              nextBoost[0] += 6;
            }
          });
      sleep(44);
    }
    runOnMainSync(
        () -> {
          send(MotionEvent.ACTION_POINTER_UP | 256, fireX, fireY, stick[0], stick[1]);
          send(MotionEvent.ACTION_UP, fireX, fireY);
        });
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
