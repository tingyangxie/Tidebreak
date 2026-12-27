package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

import java.util.Random;

/** Optional quiet voyage. A stopped ship operates its winch automatically inside a search ring. */
final class Dive {
  static final int[][] ANCHORS = {{-494, -227}, {401, -292}, {485, 181}, {-378, 154}, {-63, -142}};
  static final Words[] NAMES = {Words.RELIC1, Words.RELIC2, Words.RELIC3};
  static final double DISTANCE = 54, WINCH_SECONDS = 1.15;
  final Site[] sites = new Site[NAMES.length];
  int collected, layout;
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
    int[] unused = new int[ANCHORS.length];
    for (int i = 0; i < unused.length; i++) unused[i] = i;
    for (int i = 0; i < sites.length; i++) {
      int pick = i + rng.nextInt(unused.length - i);
      sites[i] = new Site(ANCHORS[unused[pick]], i);
      layout |= 1 << unused[pick];
      unused[pick] = unused[i];
    }
  }

  void avoidRepeat(int previous, Random rng) {
    if (previous != layout || sites.length == ANCHORS.length) return;
    int target = rng.nextInt(sites.length);
    Site old = sites[target];
    int replacement = rng.nextInt(ANCHORS.length - sites.length);
    for (int i = 0; i < ANCHORS.length; i++) {
      if ((previous & (1 << i)) == 0 && replacement-- == 0) {
        sites[target] = new Site(ANCHORS[i], target);
        layout |= 1 << i;
      }
      if (old.x == ANCHORS[i][0] && old.y == ANCHORS[i][1]) layout &= ~(1 << i);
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
        b.message = NAMES[point.icon];
        b.messageTime = 1.65;
        b.sound.play(WINCH);
        b.burst(new Body(point.x, point.y, 0, 0, 1), 0xc5ffdd, 15);
      }
    }
  }
}
