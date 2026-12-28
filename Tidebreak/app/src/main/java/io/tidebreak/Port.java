package io.tidebreak;

import static java.lang.Math.*;

/** The horizon, ship and its wake can move independently without shifting the controls. */
final class Port {
  static void home(Renderer r) {
    double w = r.w, h = r.h;
    double s = max(w / 880, h / 360);
    double x = (w - 880 * s) * .653, y = (h - 360 * s) * .40;
    double time = r.game.calm ? 0 : r.t;
    sky(r, x, y, s, time);
    double shipScale = min(1.94, min(w / 608, h / 334.));
    clipper(r, w * .715, h * .869, shipScale, time, 1);
    shade(r);
  }

  static void shade(Renderer r) {
    double w = r.w, h = r.h;
    r.s.shade(0, 0, w * .686, h, 0xff041528, 0x00041729, false);
    r.s.shade(0, 0, w * .55, h, 0xef061a2d, 0x00061a2d, false);
    r.s.shade(0, h * .80, w, h * .2, 0x00061a2d, 0x94051629, true);
  }

  static void sky(Renderer r, double x, double y, double s, double time) {
    Surface a = r.s;
    a.image(Surface.HORIZON, 0, 0, 880, 360, x, y, 880 * s, 360 * s);
    double lamp = x + 718 * s, top = y + 86 * s;
    double light = sin(time * .84);
    if (light < -.39) {
      double power = (-light - .39) * 1.62;
      a.sector(
          lamp,
          top,
          185 * s,
          PI + sin(time * .42) * .14,
          .049,
          ((int) (33 * power) << 24) | 0xffcf80);
    }
    double radius = (23 + 5 * light) * s;
    a.alpha(.42 + .20 * light);
    a.image(8, 0, 0, 96, 96, lamp - radius, top - radius, 2 * radius, 2 * radius);
    a.alpha(1);
    for (int j = 0; j < 7; j++) {
      double v = (j * 57 + time * 8) % 196;
      double bx = x + s * (557 + v * .53 + 22 * sin(j * 5.5 + time * .23)),
          by = y + s * (87 - 29 * sin(v * .016) + 21 * cos(j * 5.5 + time * .29));
      double wing = (1.5 + 1.12 * sin(5 * time + j)) * s;
      double span = (2.8 + j % 3) * s;
      int ink = ((int) (218 * min(1, min(v, 196 - v) / 26)) << 24) | 0x132745;
      for (int side = -1; side <= 1; side += 2) {
        r.line(bx, by, bx + span * .69 * side, by - wing, 1.16 * s, ink);
        r.line(
            bx + span * .69 * side, by - wing, bx + span * side, by - wing + .6 * s, .85 * s, ink);
      }
    }
    for (int i = 0; i < 112; i++) {
      double u = (i * 43.37 + time * (3 + i % 4)) % 391;
      double v = 220 + (i * 31 % 137);
      double m = .5 + .5 * sin(i * 1.89 + time * 2);
      double k = max(0, 1 - abs(u - 130) / 151);
      int alpha = (int) (m * 157 * min(1, min(u, 391 - u) * .035));
      r.box(
          x + (392 + u) * s,
          y + v * s,
          (2 + m * (3 + i % 17)) * s,
          1.1 * s,
          alpha << 24 | (k > .45 ? 0xffffbe : 0x8cecdf));
    }
  }

  static void clipper(Renderer r, double x, double y, double s, double time, double speed) {
    int frame = (int) (time * 7) & 7;
    double wave = sin(time * 1.63);
    y += wave * 2.7 * s;
    x += sin(time * .87) * 2 * s;
    double angle = .013 * sin(time * 1.63 - .88);
    Surface a = r.s;
    // Mirrored, sheared strips are broken up by the foreground crests.
    for (int j = 0; j < 13; j++) {
      double w = s * (158 - 4 * j);
      double dx = x + s * (18 + sin(time * 1.4 + j * .76) * (3 + j * 1.1));
      r.box(
          dx - w * .5,
          y + s * (j * 4 - 1),
          w,
          4.1 * s,
          ((int) (172 * (1 - j / 13.)) << 24) | 0x05142b);
      a.alpha(.35 - .025 * j);
      a.image(
          Surface.CLIPPER,
          frame % 4 * 248 + 33,
          frame / 4 * 192 + 171 - j * 6,
          190,
          5,
          dx - 95 * s,
          y + s * (j * 4 + 1),
          190 * s,
          3 * s);
    }
    a.alpha(1);
    a.push(x, y, angle);
    a.image(
        Surface.CLIPPER,
        frame % 4 * 248,
        frame / 4 * 192,
        248,
        192,
        -124 * s,
        -177 * s,
        248 * s,
        192 * s);
    a.pop();
    for (int j = 0; j < 145; j++) {
      double q = (j * .6180339 + time * .21 * speed) % 1;
      double dx = q * 292 - 84;
      double bow = exp(-pow((dx + 62) / 15, 2));
      double wake = exp(-pow((dx - 81) / 52, 2));
      double height = 2 + bow * 15 + wake * 7;
      double water = sin(q * 22 + time) * 2 + j % 6;
      double lift = (.5 + .5 * sin(7 * time + j * 1.531)) * height;
      double u = x + dx * s, v = y + (water - lift + angle * dx) * s;
      int opacity = (int) (min(1, min(q, 1 - q) * 6) * (.4 + bow * .58 + wake * .49) * 241);
      r.box(
          u,
          v,
          (2 + j % 9) * s,
          (1 + j % 2) * s,
          opacity << 24 | (j % 4 == 0 ? 0x64ddd1 : 0xfffaca));
      if (j % 3 == 0)
        r.box(u + 2 * s, v + 4 * s, (3 + j % 13) * s, 1.8 * s, (opacity / 2) << 24 | 0x32acc9);
      if (bow > .3 || wake > .6) {
        double f = (j * .232 + time * 1.15) % 1;
        double up = sin(f * PI) * lift * 1.86;
        r.box(u + f * (wake - bow) * 17 * s, v - up * s, 1.4 * s, 2 * s, opacity << 24 | 0xfffee0);
      }
    }
  }
}
