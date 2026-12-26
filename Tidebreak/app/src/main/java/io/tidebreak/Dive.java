package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

import java.util.Random;

/** Optional quiet voyage. A stopped ship operates its winch automatically inside a search ring. */
final class Dive {
  static final int[][] ANCHORS = {{-245, -75}, {163, -108}, {193, 54}, {-170, 53}, {-37, -106}};
  static final String[] NAMES = {"黄铜六分仪", "月光珍珠", "翡翠王冠"};
  static final double DISTANCE = 54, WINCH_SECONDS = 1.15;
  final Site[] sites = new Site[NAMES.length];
  int collected;
  boolean waiting;

  static final class Site {
    final int x, y, icon;
    double progress, rise;
    boolean recovered;

    Site(int[] anchor, int icon) {
      x = anchor[0];
      y = anchor[1];
      this.icon = icon;
    }
  }

  Dive(Random rng) {
    int[][] possible = ANCHORS.clone();
    for (int i = 0; i < sites.length; i++) {
      int pick = i + rng.nextInt(possible.length - i);
      sites[i] = new Site(possible[pick], i);
      possible[pick] = possible[i];
    }
  }

  boolean complete() {
    return collected == sites.length;
  }

  void step(Battle b) {
    waiting = false;
    for (Site point : sites) {
      if (point.recovered) {
        point.rise = max(0, point.rise - STEP);
        continue;
      }
      boolean inside = hypot(point.x - b.player.x, point.y - b.player.y) <= DISTANCE;
      if (!inside || b.player.speed > 20) {
        point.progress = max(0, point.progress - STEP * 1.35);
        waiting |= inside;
        continue;
      }
      point.progress = min(1, point.progress + STEP / WINCH_SECONDS);
      if (point.progress >= 1) {
        point.recovered = true;
        point.rise = 1.4;
        collected++;
        b.message = "打捞成功  ·  " + NAMES[point.icon];
        b.messageTime = 1.65;
        b.sound.play(HEAL);
        b.burst(new Body(point.x, point.y, 0, 0, 1), 0xc5ffdd, 15);
      }
    }
  }
}
