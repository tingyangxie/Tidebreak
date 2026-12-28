package io.tidebreak;

import static io.tidebreak.Cinema.*;
import static io.tidebreak.Opening.FPS;
import static io.tidebreak.Passage.*;
import static io.tidebreak.Surface.*;
import static java.lang.Math.*;

/** Water-level exchange and the high angle that follows the real simulated salvo. */
final class Broadside {
  final Cinema c;
  final Renderer r;
  final Stormfront storm;

  Broadside(Cinema c) {
    this.c = c;
    r = c.r;
    storm = c.storm;
  }

  void above(double t, double a) {
    Battle b = c.o.voyage;
    Battle.Body p = b.player, e = b.enemies.get(0);
    double v = t - OVERHEAD / (double) FPS;
    double focus =
        .453 + .033 * ease(v, .3, 2.84) + .11 * ease(v, 3.45, 4.11) - .17 * ease(v, 4.32, 5.43);
    double x = mix(p.x, e.x, focus), y = mix(p.y, e.y, focus);
    double span = max(abs(p.y - e.y) + 127, (abs(p.x - e.x) + 150) * c.h / c.w);
    double zoom = 1.46 + .38 * ease(v, .1, 2.51) + .58 * ease(v, 3.31, 4.92);
    zoom = min(zoom, c.h * .87 / span);
    c.live(x, y, zoom, -.076 + .14 * ease(v, .27, 4.2));
    c.gale.haze(a, c.h * .24, .26);
    storm.rain(a, c.calm ? .27 : .64);
    c.edges(.18);
  }

  void range(double x, double y, double age) {
    storm.burst(x, y, age, .99, false);
    double f = age * FPS / (SPRAY - WARNING);
    if (f < 1) tracer(x, y, c.w * .407, c.h * .805, f, 69, -1);
  }

  private void tracer(double ax, double ay, double bx, double by, double f, double rise, int sign) {
    double x = mix(ax, bx, f), y = mix(ay, by, f) - sin(PI * f) * rise;
    double dx = -sign * 51, dy = (ay - by + PI * cos(PI * f) * rise) * 51 / abs(ax - bx);
    for (int i = 4; i >= 1; i--) {
      double q = i * .35;
      r.line(x, y, x + dx * q, y + dy * q, i * 2, tint(i > 1 ? 0xff8429 : 0xffed95, .42 / q));
    }
    r.dot(x, y, 6.5, 0xffffcd7d);
    r.dot(x + 1, y - 1, 3.7, 0xffffffff);
    c.glow(x, y, 53, .88);
  }

  void battle(double t, double a) {
    double w = c.w, h = c.h;
    double motion = c.calm ? .11 : 1;
    double age = t - HIT / (double) FPS, delay = t - SALVO / (double) FPS;
    double track = c.calm ? .45 : ease(t, 21.52, 24.38);
    double impact = ease(age, -.86, 1.48);
    double recoil = motion * (ease(delay, 0, .36) - ease(delay, .41, 1.41));
    double tilt = sin(a * 2.01) * motion;
    storm.sky(a, .25 + .47 * track, 1.08 + .12 * impact);
    storm.bolt(w * .57, h * .522, t - 22.35, false);
    double x = w * (.856 - .096 * track - .077 * impact);
    double y = h * (.743 + .035 * track + .029 * impact);
    double size = min(w / 505, h / 254) * (.68 + .17 * track + .24 * impact);
    double fall = max(0, age - .13);
    storm.vessel(x, y, size, a, true, motion, 1, fall);
    if (age > .03) burning(x, y, size, age);
    c.roller(a, h * (.706 + .013 * tilt), 2.03, true);
    double px = w * (.032 + .21 * track - .207 * impact) - 19 * recoil;
    double py = h * .89 + 7 * recoil;
    double us = min(w / 367, h / 205) * (1.09 - .19 * track + .11 * impact);
    storm.vessel(px, py, us, a, false, motion);

    for (int j = 0; j < 3; j++) {
      double shot = delay - j * GAP / (double) FPS;
      if (shot < 0) continue;
      double sx = px + (61 - j * 27) * us, sy = py - (43 + j * 2.7) * us;
      double tx = x + (j * 25 - 38) * size, ty = y - (47 + j * 19) * size;
      if (shot < 1.4) {
        storm.burst(sx, sy, shot, .89, false);
        gleam(sx, py, shot, 1.37);
      }
      double f = shot * FPS / (HIT - SALVO);
      if (f < 1) tracer(sx, sy, tx, ty, f, 53 + j * 15, 1);
      else {
        double dt = shot - (HIT - SALVO) / (double) FPS;
        storm.burst(tx, ty, dt, j == 1 ? 1.44 : 1.03, true);
        gleam(tx, y, dt, 2.13);
      }
    }
    c.roller(a * 1.071 + 3, h * (.808 + .012 * tilt), 2.72, true);
    storm.rain(a, rain(t) * .91);
  }

  private void gleam(double x, double y, double age, double strength) {
    if (age > 1.45) return;
    double power = strength * exp(-age * 3.71) * ease(age, -.01, .072);
    c.glow(x, y - 47, 144, power * .52);
    for (int i = 0; i < 14; i++) {
      double dx = 27 * cos(i * 27.18 + age * 5.52);
      r.box(
          x + dx - i * 1.7, y + i * 5.34, 31 + dx, 2.91, tint(0xff9038, power * (.66 - i * .046)));
    }
  }

  private void puff(double x, double y, double radius, double opacity, boolean smoke) {
    if (opacity <= .004 || radius <= 0) return;
    c.s.alpha(min(1, opacity));
    c.s.image(
        SQUALL,
        1024,
        smoke ? 0 : 224,
        256,
        224,
        x - radius,
        y - radius * .875,
        radius * 2,
        radius * 1.75);
    c.s.alpha(1);
  }

  private void burning(double x, double y, double s, double age) {
    double force = ease(age, 0, .41) * (1 - ease(age, 1.7, 3.59));
    double sy = y + s * 57 * ease(age, .5, 3.07);
    for (int j = 0; j < 11; j++) {
      double a = (j * .1857 + age * .314) % 1;
      double dx = -a * a * 151 + sin(j * 47.33) * 39;
      double dy = -44 - a * 130;
      puff(x + dx * s, sy + dy * s, s * (43 + 68 * a), sin(PI * a) * force * .88, true);
    }
    for (int j = 0; j < 27; j++) {
      double v = (age * 1.22 + j * .58491) % 1;
      double u = x + s * (63 * cos(j * 1.51) - 13 - 16 * v * v);
      double up = (21 + 26 * sin(j * 73.4) + 16 * cos(j * 23.2)) * v;
      double py = sy - s * (34 + up + 11 * sin(12 * j));
      double f = min(1, (1 - v) * 2.3) * force;
      r.box(u, py, s * (2 + (j % 4)), s * (8 + (j % 6)), tint(0xff6627, f));
      r.box(u, py + 4 * s, s * 2, s * 4, tint(0xffdf71, .95 * f));
      if (j % 4 == 0) c.glow(u, py, 45 * s, .77 * f);
    }
    for (int j = 0; j < 66; j++) {
      double q = j * .65331 % 1;
      double v = (age - .4 * q);
      if (v < 0 || v > 2.8) continue;
      double u = x + s * (53 * cos(57.82 * j) + (-64 + 39 * cos(54.1 * j)) * v);
      double py = y - s * (41 + (28 + 46 * q) * v + 11 * sin(2 * j + 3 * v));
      double f = .85 * sin(PI * v / 2.8);
      r.box(u, py, 2 + j % 3, 2 + j % 4, tint(0xffbd5b, f));
      if (j % 5 == 0) c.glow(u, py, 16, f);
    }
  }

  void transitions(double t, double a) {
    if (t >= SPRAY / (double) FPS && t < 17.26) splash(t, a);
    double shift = t - DECK / (double) FPS;
    if (abs(shift) < .84) flag(shift);
    if (t > 25.98 && t < 31.56) beacon(t);
  }

  private void splash(double t, double a) {
    double age = t - SPRAY / (double) FPS;
    double w = c.w, h = c.h;
    double x = w * .407;
    // Droplets race past the crest. The bulk of the water hides the change of angle.
    for (int j = 0; j < 108; j++) {
      double dt = age - (j % 11) * .023;
      if (dt < 0 || dt > 1.53) continue;
      double f = j * .4793 % 1;
      double px = x + w * (.21 + .49 * f) * sin(j * 532.2) * dt;
      double v = h * (.805 - (.91 + 2.1 * f) * dt + 1.57 * dt * dt);
      double size = 1 + j % 4;
      r.line(
          px,
          v,
          px - 8 * sin(j * 532.2),
          v + 17 - 26 * dt,
          size,
          tint(0xd9f9ff, .91 * (1 - dt / 1.55)));
    }
    double u = t - OVERHEAD / (double) FPS;
    double fade = 1 - ease(u, .005, .73);
    for (int i = 0; i < 9; i++) {
      double q = ease(age, .01, .6 + i * .035);
      double off = cos(i * 16.6) * .45 * q;
      puff(
          x + off * w,
          h * (.81 - q * (.32 + .55 * (1 - abs(off)))),
          h * (.01 + q * .59),
          fade * .88,
          false);
    }
    if (c.calm) {
      c.veil(0x32668b, 1 - ease(abs(u), .04, .53));
      return;
    }
    if (abs(u) > .58) return;
    // Expand from the impact point into the lens, then look through the falling mist.
    double rise = ease(u, -.56, .003);
    double width = w * (.071 + 1.25 * rise + .79 * max(u, 0));
    double height = h * (.47 + 1.91 * rise + max(0, u));
    double top = h * (.78 - 1.36 * rise - .54 * max(0, u));
    double alpha = ease(u, -.55, -.06) * (1 - ease(u, .015, .42));
    c.s.alpha(alpha);
    c.s.image(GALE_ART, 0, 0, 704, 512, x - width * .431, top, width, height);
    c.s.alpha(1);
    if (u < 0) c.mist(a * 3 + 13, top + height * .25, h * .26, .19 * alpha);
    c.gale.haze(a * 2, h * (.68 - .71 * rise + .84 * u), .5 * alpha);
    for (int j = 0; j < 35; j++) {
      double z = j * .3131 % 1;
      double px = x + w * (.94 * z - .37);
      double py = h * ((.897 * j) % 1 + .67 * u + u * u * 1.84);
      double f = (1 - ease(abs(u), .045, .55)) * (.17 + .22 * z);
      r.line(px, py, px + 9, py - 18 - 39 * z, 1.8 + 1.7 * z, tint(0xd9f7ff, f));
    }
  }

  private void flag(double d) {
    if (c.calm) {
      c.veil(0x0a203a, 1 - ease(abs(d), .04, .53));
      return;
    }
    double w = c.w, h = c.h;
    double size = max(h / 405, w / 651);
    double x = w * (.51 - d * 2.49);
    // Two stays at different distances bracket the heavy, much slower-moving cloth.
    if (abs(d) > .79) return;
    double stay = w * (.023 - 2.81 * d);
    r.line(stay + 83, 0, stay - 81, h, 5, 0xc2051020);
    r.line(stay + 80, 0, stay - 84, h, 1, 0xc270a1b4);
    c.s.push(x, h * .48 + d * 53, -.107 + .11 * sin(4.85 * d));
    c.s.image(GALE_ART, 0, 512, 1024, 512, -size * 512, -size * 256, 1024 * size, 512 * size);
    c.s.pop();
    double rope = w * (1.17 - 3.17 * d);
    r.line(rope + 142, 0, rope - 68, h, 8, 0xf7060d1d);
    r.line(rope + 138, 0, rope - 72, h, 1.8, 0xc267604e);
  }

  private void beacon(double t) {
    double w = c.w, h = c.h;
    double u = t - HOME / (double) FPS;
    double in = ease(t, 26.46, 28.48);
    double out = 1 - ease(t, 28.55, 30.23);
    double opacity = in * out;
    // Ember and lantern share a screen coordinate through the eye of the smoke.
    double x = w * .683;
    double rise = ease(t, 26.02, 28.42);
    double y = h * mix(.71, .412, rise);
    c.veil(0x10182b, opacity);
    if (opacity > 0)
      for (int j = 0; j < 7; j++) {
        double f = j * .781 % 1;
        double dx = (.093 + f * .97 - u * .146);
        double py = .53 + sin(j * 75.82) * .31 - .16 * u;
        puff(w * dx, h * py, h * (.55 + .23 * f), opacity * .86, true);
      }
    double pull = c.calm ? 1 : ease(t, 28.47, 33.72);
    double zoom = max(w / 880, h / 360);
    x = mix(x, (w - 880 * zoom) * .653 + 718 * zoom, pull);
    y = mix(y, (h - 360 * zoom) * .40 + 86 * zoom, pull);
    double light = ease(t, 26.07, 26.82) * (1 - ease(t, 29.49, 31.56));
    if (light > 0) {
      double dx = sin(5.81 * u) * 43 * (1 - rise);
      c.glow(x + dx, y, 132 * light, .95 * light);
      c.glow(x + dx, y, 67 * light, .84 * light);
      c.star(x + dx, y, light * (.56 + .68 * rise), 0xffeb8c);
    }
  }
}
