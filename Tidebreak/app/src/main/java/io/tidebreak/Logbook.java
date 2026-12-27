package io.tidebreak;

import static io.tidebreak.Battle.clamp;
import static io.tidebreak.Cinema.*;
import static io.tidebreak.Surface.*;
import static java.lang.Math.*;

/** Red ink on vellum. The camera follows the same cubic course the pilot draws. */
final class Logbook {
  private static final int RED = 0xff9a281d,
      INK = 0xff39232a,
      PAPER = 0xfff7dfac,
      BRASS = 0xffcd7935;
  private final Cinema c;
  private final Renderer r;
  private double x, y;

  Logbook(Cinema cinema) {
    c = cinema;
    r = c.r;
  }

  private static double cubic(double a, double b, double u, double v, double f) {
    double t = 1 - f;
    return t * t * t * a + 3 * t * t * f * b + 3 * t * f * f * u + f * f * f * v;
  }

  void route(double f) {
    if (f < 1) {
      x = cubic(204, 388, 418, 533, f);
      y = cubic(437, 459, 301, 269, f);
    } else {
      x = cubic(533, 709, 855, 962, f - 1);
      y = cubic(269, 305, 466, 282, f - 1);
    }
  }

  void compass(double t) {
    double v = c.calm ? 0 : -.92 + 7.78 * ease(t, 0, 2) + .34 * sin(t * 14) * exp(-t * .96);
    c.s.push(211, 186, v);
    for (int j = -1; j <= 1; j += 2) {
      for (int k = 0; k < 10; k++) {
        double y = (k * 9 + 5) * j;
        r.line(3, y + 1, 4, y + j * 8, 9 - k, 0x75362523);
        r.line(0, y, 0, y + j * 8, 10 - k, INK);
        r.line(-1, y, -1, y + j * 8, 7.5 - k * .76, j == 1 ? 0xff244d54 : RED);
        r.line(-2 + k * .2, y, -2 + k * .2, y + j * 8, 1, j == 1 ? 0xff73a699 : 0xffef8054);
      }
    }
    r.dot(0, 0, 13, INK);
    r.dot(0, 0, 11, BRASS);
    r.ring(0, 0, 7, 1.2, PAPER);
    r.dot(0, 0, 4, INK);
    r.dot(-2, -2, 2, PAPER);
    c.s.pop();
  }

  void cross(double f, double t) {
    route(f);
    double s = 9 + 5 * exp(-max(0, t) * 6);
    r.dot(x, y, s + 6, 0xa5ffe7aa);
    r.ring(x, y, s + 6, 1.5, INK);
    for (int d = -1; d <= 1; d += 2) r.line(x - s, y - d * s, x + s, y + d * s, 3.4, RED);
    if (t > 0 && t < .56 && !c.calm) r.ring(x, y, s + 5 + 38 * t, 3, tint(RED, .73 - t * 1.3));
  }

  void map(double t, double progress, boolean poster) {
    c.s.image(JOURNAL, 0, 0, 1152, 648, 0, 0, 1152, 648);
    int k = (int) (t * (c.calm ? 1 : 5)) % 12;
    c.s.image(ENGRAVINGS, k % 4 * 432, k / 4 * 244, 432, 244, 526, 343, 432, 244);
    compass(t);
    // A light traveling over the fibers, crossing the grid rather than rotating the page.
    double x0 = (t * .12 % 1) * 2048 - 480;
    if (!c.calm) {
      c.s.shade(x0 - 416, 0, 416, 648, 0x00ffdd91, 0x36fff4ca, false);
      c.s.shade(x0, 0, 328, 648, 0x36fff4ca, 0x00ffdd91, false);
    }
    double px = 0, py = 0;
    for (int i = 0; i <= 96 && i / 48. <= progress; i++) {
      route(i / 48.);
      if ((i & 1) == 1) {
        r.line(px, py, x, y, 6, 0x84ffe5a4);
        r.line(px, py, x, y, 3.7, RED);
      }
      px = x;
      py = y;
    }
    cross(0, t - 2.03);
    cross(1, t - 4.13);
    cross(2, t - 7.98);
    if (progress > 0 && progress < 2 || poster) {
      route(progress);
      double size = poster ? 1.16 : 1.08 - .42 * ease(t, 7.65, 8.37);
      c.s.push(x, y - 29 * size, c.calm ? 0 : sin(t * 4) * .064);
      c.s.image(ENGRAVINGS, 0, 732, 144, 128, -63 * size, -69 * size, 144 * size, 128 * size);
      c.s.pop();
      if (!poster) c.star(x + 19 * size, y - 69 * size, .48 + .24 * sin(t * 4.6), 0xfffcbe);
    }
  }

  void frame(double scale, double u, double v, double angle) {
    c.s.push(c.cx, c.cy, c.calm ? 0 : angle);
    c.s.scale(scale);
    double halfX = c.cx / scale, halfY = c.cy / scale;
    u = clamp(u, halfX, 1152 - halfX);
    v = clamp(v, halfY, 648 - halfY);
    c.s.push(-u, -v, 0);
  }

  void poster(double t) {
    double scale = max(c.w / 936, c.h / 591);
    frame(scale, 536, 312, 0);
    map(t + 3, 1.17, true);
    c.s.pop();
    c.s.pop();
  }

  void draw(double t) {
    double z = max(c.w / 1152, c.h / 648);
    double f = ease(t, 1.46, 4.07) + ease(t, 4.16, 8.21);
    route(f);
    double slide = ease(t, .89, 2.26), pan = ease(t, 7.23, 9.23);
    double lookX = mix(mix(212, x + 38, slide), 576, pan);
    double lookY = mix(mix(188, y - 11, slide), 324, pan);
    double zoom = 2.19 - .78 * ease(t, .13, 2.85) + .19 * sin(PI * ease(t, 3.45, 6.98)) - .41 * pan;
    if (c.calm) {
      zoom = 1;
      lookX = 576;
      lookY = 324;
    }
    double roll = (1 - pan) * (.026 * sin(t * .78) - .041);
    c.veil(0x281d20, 1);
    frame(z * zoom, lookX, lookY, roll);
    map(t, f, false);
    c.s.pop();
    c.s.pop();
    double edge = c.calm ? 0 : .21;
    c.s.shade(0, 0, c.w * .24, c.h, tint(INK, edge), 0x0039232a, false);
    c.s.shade(c.w * .76, 0, c.w * .24, c.h, 0x0039232a, tint(INK, edge), false);
    if (t < 2.22) {
      double amt = ease(t, .23, .65) * (1 - ease(t, 1.58, 2.22));
      double label = c.w * .711;
      r.ui.slab(label, c.h * .5, 218, 62, 8, tint(INK, amt * .94));
      r.label(c.g.t(Words.LOG_PAGE), label, c.h * .5 - 2, 26, tint(PAPER, amt));
      r.box(label - 92, c.h * .5 - 24, 184, 1, tint(BRASS, amt));
      r.box(label - 92, c.h * .5 + 23, 184, 1, tint(BRASS, amt));
    }
    double open = ease(t, 8.25, 8.93);
    if (open > 0) {
      c.veil(0x301824, open * .43);
      double size = min(c.w / 1024, c.h / 540);
      c.s.push(c.cx, c.cy - (1 - open) * (c.calm ? 0 : 36), 0);
      c.s.scale(size);
      c.s.clip(-444 * open, -208, 888 * open, 422);
      c.s.image(ENGRAVINGS, 304, 732, 880, 260, -440, -130, 880, 260);
      if (t > 8.68) {
        double opacity = ease(t, 8.7, 9.25);
        String name = c.g.t(c.g.english ? Words.LOG_ROUTE : Words.TITLE);
        r.label(name, 0, 61, c.g.english ? 22 : 28, tint(INK, opacity));
      }
      c.s.pop();
      double stamp = ease(t, 9.06, 9.37);
      if (stamp > 0) {
        double q = size * (.94 + (1 - stamp) * (c.calm ? 0 : 1.75));
        c.s.push(c.cx + 288 * size, c.cy + 81 * size, -.27);
        c.s.alpha(stamp);
        c.s.image(ENGRAVINGS, 144, 732, 148, 148, -74 * q, -74 * q, 148 * q, 148 * q);
        c.s.alpha(1);
        c.s.pop();
        if (t >= 9.36 && t < 9.95 && !c.calm) {
          double p = (t - 9.36) / .59;
          for (int j = 0; j < 25; j++) {
            double radius = (60 + (30 + j % 6 * 9) * p) * size;
            r.dot(
                c.cx + 288 * size + cos(j * 2.4) * radius,
                c.cy + 81 * size + sin(j * 2.4) * radius,
                (1 - p) * (1 + j % 5),
                RED);
          }
        }
      }
    }
  }
}
