package io.tidebreak;

import static io.tidebreak.Renderer.*;
import static java.lang.Math.*;

/** The chart, environmental clues and collection display for the optional night expedition. */
final class NightView {
  static void moonlight(Renderer r, Battle b) {
    double time = b.time * (r.game.calm ? .5 : 1);
    for (int i = 0; i < 42; i++) {
      double dist = i / 42., f = sin(time * 1.9 + i * 13.48);
      double x = r.ox + 95 + cos(4 + 9.63 * i) * 27 + f * 9;
      double y = r.oy - 287 + round(7.7 * i + 1.8 * sin(time + i * 4.62));
      double width = round(12 + f * 8 + 9 * sin(i * 32.69));
      if (width < 2) continue;
      r.box(
          round(x - width / 2),
          y,
          width,
          1.6,
          ((int) ((1 - dist) * (89 + f * 60)) << 24) | 0xadeefe);
    }
  }

  static void buoys(Renderer r, Battle b) {
    for (Dive.Site point : b.dive.sites) {
      if (point.recovered) continue;
      double x = r.ox + point.x, y = r.oy + point.y;
      double k = Battle.clamp((155 - hypot(point.x - b.player.x, point.y - b.player.y)) / 92, 0, 1);
      double phase = b.time * 1.9 + point.icon;
      if (k > 0) {
        r.dot(x, y, Dive.DISTANCE, ((int) (k * 26) << 24) | 0xfed368);
        r.ring(x, y, Dive.DISTANCE, 1.7, ((int) (k * 234) << 24) | 0xffda79);
      }
      r.s.alpha(.46);
      r.s.image(8, 0, 0, 96, 96, x - 46, y - 62, 92, 92);
      r.s.alpha(1);
      double v = (phase * .28) % 1;
      r.ring(x, y + 7, 14 + 23 * v, 1.6, ((int) ((1 - v) * 138) << 24) | 0xffda79);
      r.icon(3, x, y - 6 + 1.7 * sin(phase), 43);
      r.diamond(x, y - 34, 5, GOLD);
    }
  }

  static void winch(Renderer r, Battle b, boolean film) {
    for (Dive.Site point : b.dive.sites) {
      if (point.recovered && point.rise > 0) {
        double x = r.ox + point.x, y = r.oy + point.y;
        double f = 1 - point.rise / 1.4;
        double lift = y - max(18, min(y - 106, 31 + f * 43));
        if (film) {
          // Let the recovered relic clear the mast before it fades.
          lift = y - 43 - 35 * Cinema.ease(f, 0, .65);
          x += 56 * Cinema.ease(f, 0, .65);
        }
        r.s.alpha(
            film
                ? Cinema.ease(f, 0, .16) * (1 - Cinema.ease(f, .64, .9))
                : min(1, point.rise * 3.3));
        r.s.image(8, 0, 0, 96, 96, x - 60, lift - 60, 120, 120);
        r.icon(point.icon, x, lift, 52);
        r.s.alpha(1);
      } else if (!film && !point.recovered && point.progress > 0) {
        double x = r.ox + b.player.x, y = r.oy + b.player.y;
        r.ring(x, y, 51, 6, 0xb0081b37);
        r.progress(x, y, 51, point.progress, FOAM);
      }
    }
  }
}
