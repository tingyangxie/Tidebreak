package io.tidebreak;

import static io.tidebreak.Cinema.*;
import static io.tidebreak.Surface.*;
import static java.lang.Math.*;

/** Moonlit fleet actions. All spray, embers, falling rain and shot trails use local time. */
final class Stormfront {
  final Cinema c;
  final Renderer r;

  Stormfront(Cinema cinema) {
    c = cinema;
    r = c.r;
  }

  void sky(double t, double pan, double zoom) {
    double s = max(c.w / 960, c.h / 448) * zoom;
    double dx = (c.w - 960 * s) * pan, dy = (c.h - 448 * s) * .54;
    c.s.image(TEMPEST, 0, 0, 960, 448, dx, dy, 960 * s, 448 * s);
    c.mist(t * 1.63, dy + 116 * s, 52 * s, .18);
    c.mist(t * .91 + 13, dy + 221 * s, 55 * s, .21);
    c.mist(t * 1.45 + 5, dy + 247 * s, 88 * s, .26);
    for (int j = 0; j < 32; j++) {
      double f = .5 + .5 * sin(t * 2.35 + j * 17.2);
      r.box(
          dx + (458 + (j * 54) % 180) * s,
          dy + (285 + j * 31 % 118) * s,
          (3 + f * 17) * s,
          1.75 * s,
          tint(0xdafaff, f * .57));
    }
  }

  void vessel(double x, double y, double size, double t, boolean enemy, double level) {
    vessel(x, y, size, t, enemy, level, 1, 0);
  }

  void vessel(
      double x,
      double y,
      double size,
      double t,
      boolean enemy,
      double level,
      double night,
      double damage) {
    int k = (int) (t * 10) % 8;
    double p = t * 2.84 + (enemy ? 1.31 : 0);
    double angle = (enemy ? -1 : 1) * .066 * cos(p - .17) * level;
    y += size * 9 * sin(p) * level;
    angle -= .27 * ease(damage, 0, 2.7);
    y += size * 84 * ease(damage, .32, 3.3);
    for (int j = 0; j < 8; j++) {
      double u = x + sin(t * 4 + j) * 7 * size;
      r.box(u - 74 * size, y + 6 * j * size, 148 * size, 4.3 * size, tint(0x03091a, .68 - j * .08));
      r.box(
          u - (enemy ? -73 : 86) * size,
          y + 6 * j * size,
          17 * size,
          size * 2,
          tint(0xff8239, .63 - j * .076));
    }
    if (!enemy && night < 1) {
      c.s.push(x, y, angle * .58);
      c.s.mirror();
      for (int j = 0; j < 12; j++) {
        double dx = sin(t * 2.5 + j * .79) * (3 + j * .74);
        c.s.alpha((1 - night) * (.42 - .031 * j));
        c.s.image(
            CLIPPER,
            k % 4 * 248 + 27,
            k / 4 * 192 + 171 - j * 6,
            194,
            5,
            (dx - 98) * size,
            (5 * j + 2) * size,
            194 * size,
            (3 + .41 * cos(t * 2 + j)) * size);
      }
      c.s.alpha(1);
      c.s.pop();
    }
    c.s.push(x, y, angle);
    boolean flagship = enemy && c.o.style == Opening.SHOWCASE && c.g.page == Game.Page.INTRO;
    if (damage > 0) {
      int sheet = flagship ? CROSSING : GALE_ART;
      int dx = flagship ? 768 : 704, dy = flagship ? 384 : 0;
      c.s.image(sheet, dx, dy, 248, 192, -124 * size, -177 * size, 248 * size, 192 * size);
      double fall = ease(damage, .04, 1.42);
      c.s.push((16 + 12 * fall) * size, (-109 + 78 * fall * fall) * size, 1.75 * fall);
      c.s.image(sheet, dx, dy + 192, 248, 69, -140 * size, -68 * size, 248 * size, 69 * size);
      c.s.pop();
    } else {
      if (night < 1) {
        c.s.push(0, 0, 0);
        c.s.mirror();
        c.s.image(
            CLIPPER,
            k % 4 * 248,
            k / 4 * 192,
            248,
            192,
            -124 * size,
            -177 * size,
            248 * size,
            192 * size);
        c.s.pop();
        c.s.alpha(night);
      }
      if (night > 0)
        c.s.image(
            flagship ? CROSSING : GUNSHIPS,
            k % 4 * 248,
            k / 4 * 192 + (enemy && !flagship ? 384 : 0),
            248,
            192,
            -124 * size,
            -177 * size,
            248 * size,
            192 * size);
      c.s.alpha(1);
    }
    for (int i = 0; i < 3; i++) {
      double dx = (enemy ? 1 : -1) * (71 + 16 * i) * size;
      c.glow(dx, (-73 - i * 3) * size, size * 14, (.55 + .2 * sin(3 * t + i)) * night);
    }
    c.s.pop();
    for (int j = 0; j < 87; j++) {
      double q = (j * .831 + t * .29) % 1;
      double u = (enemy ? 1 : -1) * (q * 266 - 89);
      double energy = (.32 + .6 * pow(cos(q * 5.38), 4)) * (1 - ease(damage, 0, 1.3));
      double up = (3 + j % 13) * abs(sin(7 * t + j)) * (1 - q) * energy;
      double v = 3 + j % 7 - sin(q * 19) * 2 - 2 * up + angle * u;
      r.box(
          x + size * u,
          y + size * v,
          size * (1 + j % 8),
          size * (1 + j % 2),
          tint(0xc0efff, min(1, (1 - q) * 5) * energy));
    }
  }

  void rain(double t, double intensity) {
    int count = c.calm ? 25 : 170;
    for (int j = 0; j < count; j++) {
      double z = .26 + .74 * (j % 19) / 19.;
      double d = t * (310 + z * 460) + j * 132.07;
      double x = c.w - ((d * .48 + j * 128.518) % (c.w + 56)) + 18;
      double y = d % (c.h + 48) - 28;
      r.line(
          x, y, x - z * 12, y + z * 25, .67 + z * .97, tint(0xa7ddff, (.15 + .39 * z) * intensity));
      double v = (t * 2.81 + j * .38) % 1;
      if (j < 52 && v < .62) {
        double px = j * 147.331 % c.w, py = c.h * (.675 + (j * .23 % .31));
        r.box(px - v * 16, py, 32 * v, 1.46, tint(0xf4ffff, (.59 - v * .8) * intensity));
        r.box(px, py - sin(5 * v) * 5, 2, 3, tint(0xeafbff, (.69 - v) * intensity));
      }
    }
  }

  // Split a persistent main bolt into forks. Brightness decays without strobing.
  void bolt(double x, double y, double age, boolean poster) {
    double strength = poster ? .94 : age < 0 ? 0 : exp(-age * 4.8) * ease(age, 0, .075) * 1.44;
    if (strength < .012) return;
    if (c.calm) strength *= .32;
    double phase = x * .091;
    for (int layer = 0; layer < 3; layer++) {
      double u = x, v = y;
      int color =
          tint(
              layer == 0 ? 0x8379ff : layer == 1 ? 0x65d3ff : 0xffffff,
              strength * (layer == 0 ? .24 : layer == 1 ? .61 : 1));
      for (int j = 0; v >= -12 && j < 60; j++) {
        double a = u + sin(j * 753.14 + phase) * 27 - 5, b = v - 11 - (j % 4) * 2;
        r.line(u, v, a, b, layer == 0 ? 15 : layer == 1 ? 6 : 2.2, color);
        if (j % 7 == 2 && layer > 0) {
          double q = u, z = v;
          for (int k = 0; k < 8; k++) {
            double m = q + 12 + 13 * cos(387 * k + j), n = z - 7 + 12 * sin(75 * k + j);
            r.line(
                q,
                z,
                m,
                n,
                layer == 1 ? 3 : 1.25,
                tint(0xc3eaff, strength * (layer == 1 ? .4 : .95)));
            q = m;
            z = n;
          }
        }
        u = a;
        v = b;
      }
    }
    r.dot(x, y, 40 * strength, tint(0xa9faff, .17 * strength));
    c.star(x, y, strength, 0xffffff);
    if (!poster) c.veil(0x88aefc, .136 * strength);
  }

  void burst(double x, double y, double age, double size, boolean explosion) {
    if (age < 0 || age > 1.45) return;
    boolean feature = c.g.page == Game.Page.INTRO && c.o.style == Opening.GALE;
    if (feature) c.s.opacity(ease(age, -.014, .059));
    double energy = max(0, 1 - age * .88);
    double pulse = exp(-age * 6);
    int n = explosion ? 114 : 54;
    for (int j = 0; j < 16; j++) {
      double k = sin(j * 3334);
      double dx = (k * 68 - 62) * age;
      double dy = (cos(j * 3.73) * 38 - 85) * age;
      double radius = (13 + 57 * age) * (.62 + .4 * cos(j * 83));
      int shade = j % 3 == 0 ? 0x9eb3c2 : 0x393a5c;
      r.dot(x + size * dx, y + size * dy, size * radius, tint(shade, .42 * energy));
    }
    c.glow(x, y, (explosion ? 302 : 185) * size, energy * .95);
    c.glow(x, y, 97 * size, pulse);
    for (int j = 0; j < n; j++) {
      double q = (j * .48371) % 1;
      double live = max(0, 1 - age / (.36 + .82 * q));
      if (live <= 0) continue;
      double direction = j * 2.4001;
      double speed = (105 + 251 * q) * (explosion ? 1 : .73);
      double u = cos(direction) * speed - 45;
      double v = sin(direction) * speed - 98;
      double px = x + size * u * age, py = y + size * (v * age + 186 * age * age);
      int color = j % 9 == 0 ? 0x0a0c1a : j % 4 == 0 ? 0xff7635 : 0xffdf87;
      r.line(
          px,
          py,
          px - u * .026 * size,
          py - (v + 372 * age) * .026 * size,
          size * (j % 9 == 0 ? 5 : 1.84),
          tint(color, live));
    }
    if (explosion && feature) {
      int i = (int) (age * 30);
      if (i < 24) {
        double z = size * 2.18;
        c.s.image(
            GALE_ART,
            1024 + i % 3 * 84,
            i / 3 * 84,
            84,
            84,
            x - 42 * z,
            y - 48 * z,
            84 * z,
            84 * z);
      }
    } else if (age < .65) {
      double radius = size * (22 + 48 * age) * (1 - age / .65);
      r.dot(x, y, radius, tint(0xff8942, .87 * energy));
      r.dot(x + 3, y - 3, radius * .58, tint(0xffed9e, energy));
    }
    c.star(x, y, pulse * 1.44, 0xffecd2);
    if (feature) c.s.opacity(1);
  }

  void poster(double t) {
    sky(t, .26, 1.03);
    bolt(c.w * .69, c.h * .53, .04, true);
    vessel(c.w * .79, c.h * .73, 1.13, t, true, .4);
    vessel(c.w * .32, c.h * .85, 1.97, t, false, .4);
    c.roller(t, c.h * .73, 2.34, true);
    burst(c.w * .53, c.h * .73, .094, .85, true);
    rain(t, .72);
    c.edges(.28);
  }

  void draw(double time) {
    double w = c.w, h = c.h;
    double t = c.calm ? time * .41 : time, motion = c.calm ? .16 : 1;
    if (time < 167. / 60.) {
      double f = c.calm ? .5 : ease(t, -.36, 3.21);
      sky(t, .21 + .56 * f, 1.08 + .075 * f);
      bolt(w * .722, h * .485, time - .35, false);
      vessel(w * (.84 - .109 * f), h * .733, min(w / 700, 1.48), t, true, motion);
      c.roller(t, h * .684, 1.54, true);
      double x = w * (.128 + .16 * f), y = h * .855, scale = min(w / 472, 2.14);
      vessel(x, y, scale, t, false, motion);
      if (time >= 2.54) {
        burst(x + 56 * scale, y - 34 * scale, time - 2.54, 1.19, false);
        burst(x + 32 * scale, y - 30 * scale, time - 2.63, .97, false);
      }
      c.roller(t + 1.46, h * .796, 2.97, true);
      rain(t, .95);
    } else if (time < 481. / 60. && c.o.voyage != null) {
      Battle b = c.o.voyage;
      Battle.Body p = b.player, e = b.enemies.get(0);
      double focus = .46 + .24 * ease(time, 6.27, 6.73) - .24 * ease(time, 6.94, 7.51);
      double x = mix(p.x, e.x, focus), y = mix(p.y, e.y, focus);
      double zoom = 1.39 + .38 * ease(time, 2.8, 5.4) + .49 * ease(time, 6.27, 7.14);
      zoom = min(zoom, (h * .85) / (abs(e.y - p.y) + 112));
      c.live(x, y, zoom, -.094 + .151 * ease(time, 3.21, 7.3));
      c.mist(t * 2 + 4, h * .14, h * .35, .15);
      rain(t, c.calm ? .31 : .62);
      c.edges(.44);
    } else if (time < 10.16) {
      double p = ease(time, 8.01, 9.85);
      sky(t, .69, 1.16);
      double y = h * .799, x = w * (.804 - .026 * p), size = min(2.06, w / 467);
      vessel(x, y, size, t, true, motion);
      c.roller(t, h * .737, 2.5, true);
      double sx = w * .129, sy = h * .868;
      vessel(sx, sy, size * 1.26, t, false, motion);
      double tx = x - 40 * size, ty = y - 47 * size;
      for (int j = 0; j < 3; j++) {
        double b = time - 8.62 - j * .081;
        double ax = sx + (68 - j * 17) * size, ay = sy - 44 * size;
        double f = b / .455;
        burst(ax, ay, b, .93, false);
        if (f > 0 && f < 1) {
          double u = mix(ax, tx, f), v = mix(ay, ty, f) - sin(PI * f) * (44 + j * 14);
          r.line(u, v, u - 54, v + 18 * cos(PI * f), 6, 0xb3ff7a35);
          r.dot(u, v, 7, 0xffffcc7d);
          r.dot(u + 1, v - 1, 4, 0xffffffff);
          c.glow(u, v, 46, .88);
        }
        burst(tx + j * 19, ty - j * 16, b - .455, 1.27 - .14 * j, true);
      }
      c.roller(t * .97 + 4, h * .833, 2.88, true);
      rain(t, 1);
      bolt(w * .59, h * .53, time - 9.77, false);
    } else {
      sky(t, .48, 1.08);
      double scale = min(w / 896, 1.51);
      vessel(w * .77, h * .81, scale * .98, t, true, motion);
      vessel(w * .25, h * .844, scale * 1.28, t, false, motion);
      c.roller(t * 1.27, h * .715, 2.05, true);
      c.roller(t + 1.1, h * .823, 3.12, true);
      c.veil(0x07132a, .37);
      double f = ease(time, 10.16, 10.58);
      double len = min(w * .64, 702) * (1 + (c.calm ? 0 : .21 * (1 - f)));
      c.s.alpha(f);
      c.s.image(STEEL, 0, 0, 214, 46, c.cx - len / 2, h * .405 - len * .1075, len, len * .215);
      c.s.alpha(1);
      double z = ease(time, 10.52, 10.94);
      if (c.g.english)
        r.label(c.g.t(Words.STORM_SUB), c.cx, h * .405 + len * .156, 22, tint(0xc7f6ff, z));
      else r.callsign(c.cx, h * .405 + len * .156, 200, 0, z);
      rain(t, .51);
      for (int j = 0; j < 54; j++) {
        double p = (j * .8757 + t * .29) % 1;
        double u = (j * .4723 + p * .18) % 1 * w;
        r.box(
            u,
            h * (.9 - p * .76),
            1 + j % 3,
            1 + j % 5,
            tint(j % 2 == 1 ? 0xf18241 : 0xffd590, .71 * sin(PI * p)));
      }
      if (!c.calm)
        c.star(
            c.cx + len * (.38 - .72 * ease(time, 10.5, 11.88)),
            h * .335,
            .92 * sin(ease(time, 10.5, 11.88) * PI),
            0xe0fbff);
    }
    c.veil(0xfaaa6b, (c.calm ? .21 : .72) * (1 - ease(abs(time - 167. / 60.), 0, .19)));
    c.veil(0x070e20, .91 * (1 - ease(abs(time - 481. / 60.), 0, .26)));
    c.veil(0x131537, .95 * (1 - ease(abs(time - 10.16), 0, .26)));
    c.edges(.43);
  }
}
