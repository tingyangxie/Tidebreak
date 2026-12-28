package io.tidebreak;

import static io.tidebreak.Battle.clamp;
import static io.tidebreak.Cinema.*;
import static io.tidebreak.Opening.FPS;
import static io.tidebreak.Passage.*;
import static io.tidebreak.Surface.*;
import static java.lang.Math.*;

/** The long take out of port and the matching shot back into the interactive title. */
final class Gale {
  final Cinema c;
  final Renderer r;
  final Stormfront storm;
  final Broadside action;

  Gale(Cinema cinema) {
    c = cinema;
    r = c.r;
    storm = c.storm;
    action = new Broadside(c);
  }

  void poster(double t) {
    double w = c.w, h = c.h;
    dusk(t, w * .60, h * .617, 1);
    bank(t, .52, true);
    storm.vessel(w * .84, h * .694, w / 720, t, true, .41);
    storm.vessel(w * .36, h * .849, min(w / 315, 2.1), t, false, .47, .30, 0);
    c.roller(t, h * .74, 2.53, true);
    c.edges(.34);
  }

  void draw(double t) {
    double a = c.calm ? t * .29 : t;
    if (c.o.frame < OVERHEAD) departure(t, a);
    else if (c.o.frame < DECK) action.above(t, a);
    else if (c.o.frame < HOME) action.battle(t, a);
    else home(t);
    action.transitions(t, a);
    c.edges(.34 * (1 - ease(t, 30, 33)));
  }

  private void dusk(double t, double x, double horizon, double opacity) {
    if (opacity <= 0) return;
    double s = max(c.h / 372, c.w / 756);
    double left = clamp(x - 492 * s, c.w - 1024 * s, 0);
    double y = horizon - 284 * s;
    c.s.alpha(opacity);
    c.s.image(SQUALL, 0, 0, 1024, 448, left, y, 1024 * s, 448 * s);
    c.s.alpha(1);
    for (int j = 0; j < 80; j++) {
      double pulse = .5 + .5 * cos(2.51 * t + j * 15.87);
      double dx = 465 + sin(j * 52.9) * (34 + j * .59);
      double v = horizon + s * (2 + j * 41 % 129);
      r.box(left + s * dx, v, s * (2 + 18 * pulse), s, tint(0xffcc74, opacity * pulse * .59));
    }
    c.glow(left + 492 * s, y + 216 * s, s * 95, .27 * opacity);
  }

  private void bank(double a, double opacity, boolean high) {
    if (opacity < .001) return;
    double h = c.h, w = c.w;
    double k = max(w / 810., h / 517);
    double travel = high ? ease(a, 4.8, 16) : ease(a, 3.1, 10.74);
    double x = mix(.52 * w, w - 1240 * k, travel);
    double y = h * (high ? -.22 : -.136) + h * .072 * travel;
    c.s.alpha(opacity);
    c.s.image(SQUALL, 0, high ? 736 : 448, 1280, 288, x, y, 1280 * k, 288 * h / 506);
    c.s.alpha(1);
  }

  // Keep the horizon fixed through the change of light. The lighthouse and blue ship
  // face the same way as the ships in the duel until the homeward leg.
  private double light(double t, double a) {
    double w = c.w, h = c.h;
    double pull = c.calm ? .79 : ease(t, -.43, 4.85);
    double pan = c.calm ? .75 : ease(t, .24, 7.3);
    double size = max(w / 723, h / 360) * mix(2.05, 1.071, pull);
    double x = clamp(w * mix(.418, -.098, pan) - 162 * size, w - 880 * size, 0);
    double y = clamp(h * mix(.379, .214, pull) - 86 * size, h - 360 * size, 0);
    double lamp = x + 162 * size, top = y + 86 * size;
    double dusk = ease(t, 4.7, 7.35), night = ease(t, 7.89, 11.42);
    if (dusk < 1) {
      c.s.push(w, 0, 0);
      c.s.mirror();
      Port.sky(r, w - x - 880 * size, y, size, a + 3);
      c.s.pop();
      c.mist(a, y + 183 * size, 41 * size, .20);
      c.glow(x + 358 * size, y + 151 * size, 130 * size, .23);
      c.veil(0x0a2251, .37 * (1 - ease(t, .5, 2.12)));
      double beam = .84 * (1 - ease(t, 1.3, 3.55));
      r.s.sector(lamp, top, w, .11 - .18 * sin(a * 1.4), .058, tint(0xffefbe, .27 * beam));
      c.glow(lamp, top, 44 * size, .24 + .41 * beam);
      c.star(lamp, top, .69 + .31 * beam, 0xfff3aa);
    }
    if (night < 1)
      dusk(
          a,
          mix(x + 358 * size, .624 * w, ease(t, 4.84, 7.40)),
          mix(y + 218 * size, h * .62, ease(t, 4.6, 6)),
          dusk);
    if (night > 0) {
      c.s.opacity(night);
      storm.sky(a, .13 + .56 * ease(t, 8.25, 15.85), 1.08 + .057 * ease(t, 10, 16));
      c.s.opacity(1);
    }
    bank(a, .94 * ease(t, 2.96, 6.79) * (1 - ease(t, 8.3, 11.38)), false);
    bank(a, .94 * ease(t, 5.69, 9.2) * (1 - ease(t, 9.8, 12.35)), true);
    if (t > 5.2) {
      double strength = ease(t, 5.2, 9.93);
      haze(a, h * .56, .46 * strength);
      weatherFront(a, strength * (1 - ease(t, 12.1, 14.5)));
    }
    c.veil(0x0b1736, .34 * ease(t, 6.4, 10.32) * (1 - ease(t, 11.42, 12.23)));
    storm.bolt(.847 * w, h * .571, t - 7.31, false);
    storm.bolt(.784 * w, h * .574, t - SIGHT / (double) FPS, false);
    return mix(y + 218 * size, .62 * h, dusk);
  }

  void haze(double t, double y, double opacity) {
    if (opacity < .001) return;
    double len = c.w * 1.3;
    double z = c.h * .267;
    c.s.alpha(opacity);
    for (double x = -(t * 31 % len); x < c.w; x += len)
      c.s.image(GALE_ART, 704, 384, 320, 128, x, y - z * .5, len + .3, z);
    c.s.alpha(1);
  }

  private void weatherFront(double a, double amount) {
    if (amount < .001) return;
    double len = c.w * 1.1;
    for (double x = -(a * 43 % len); x < c.w; x += len) {
      c.s.alpha(.65 * amount);
      c.s.image(GALE_ART, 704, 262, 320, 122, x, c.h * .106, len + .3, c.h * .538);
    }
    c.s.alpha(1);
  }

  private void surf(double a, double top, double scale, double night) {
    if (night < 1) c.roller(a, top, scale, false);
    if (night <= 0) return;
    c.s.opacity(night);
    c.roller(a, top, scale, true);
    c.s.opacity(1);
  }

  private void crest(double t, double x, double y, double size) {
    if (c.calm || t < 7.68 || t >= 11.25) return;
    double dt = t - 9.17;
    double strength = ease(dt, -1.47, -.37) * (1 - ease(dt, .64, 2.06));
    double k = c.h / 287.;
    double lip = x + 76 * size - c.w * .487 * dt;
    int i = (int) (t * 16) % 16;
    double top = c.h * (.712 - .046 * strength);
    c.s.alpha(strength);
    c.s.image(
        GALE_ART, i % 4 * 320, 1024 + i / 4 * 120, 320, 120, lip - 133 * k, top, 320 * k, 120 * k);
    c.s.alpha(1);
    // The spray leaves the bow with an initial horizontal speed and falls under gravity.
    for (int j = 0; j < 118; j++) {
      double age = dt + .052 - .33 * (j * .618 % 1);
      if (age < 0 || age > .92) continue;
      double velocity = 286 + 135 * sin(j * 5.23);
      double dx = 86 * size - 68 * (j * .571 % 1.0) + (117 * cos(j * 43.41) - 79) * age;
      double dy = -54 - velocity * age + 505 * age * age;
      double v = y + dy;
      if (v > y + 4) continue;
      double d = 1.3 + j % 3;
      r.box(x + dx, v, d, d + (j % 4), tint(j % 4 == 0 ? 0x81d5ff : 0xedffff, (1 - age) * .87));
    }
    if (dt > 0 && dt < .97) {
      double spread = (.21 + dt) * 92 * size;
      c.s.alpha(.74 * sin(PI * dt / .97));
      c.s.image(
          SQUALL,
          1024,
          224,
          256,
          224,
          x + 72 * size - 1.26 * spread,
          y - 74 - spread * .69,
          spread * 2,
          spread);
      c.s.alpha(1);
    }
  }

  private void departure(double t, double a) {
    double w = c.w, h = c.h;
    double horizon = light(t, a);
    double wind = wind(t), rain = rain(t);
    double night = ease(t, 5.32, 10.57);
    double encounter = ease(t, 10.46, 15.69);
    double entry = c.calm ? .91 : ease(t, .90, 5.66);
    double close = c.calm ? .71 : ease(t, 4.33, 10.62);
    double turn = c.calm ? .17 : encounter;
    double x = w * (-.36 + .765 * entry - .117 * close - .085 * turn);
    double y = max(h * (.90 - .093 * entry + .02 * close + .028 * turn), horizon + .119 * h);
    double k = min(w / 440, h / 229) * (1.054 - .235 * close + .291 * turn);
    double motion = (.23 + .82 * wind) * (c.calm ? .14 : 1);
    double ex = w * (.914 - .142 * encounter), ey = h * (.652 + .093 * encounter);
    double es = min(w / 665, h / 365) * (.47 + .64 * encounter);
    if (t > 10.41) {
      double visibility =
          .26 * ease(t, 10.45, 11.52) + .52 * ease(t, 11.52, 11.80) + .22 * ease(t, 11.81, 13.63);
      c.s.opacity(visibility);
      storm.vessel(ex, ey, es, a, true, motion);
      c.s.opacity(1);
      haze(a + 5, h * .545, .48 * (1 - encounter));
    }
    double pitch = sin(a * 1.6) * motion;
    double swell = ease(t, 3.34, 11.23);
    if (swell > 0) {
      double top = h * (.637 + .037 * swell + .014 * pitch);
      if (night < 1) {
        c.s.opacity(swell);
        c.roller(a + .1, top, 1.12 + .67 * swell, false);
        c.s.opacity(1);
      }
      if (night > 0) {
        c.s.opacity(night);
        c.roller(a + .1, top, 1.12 + .67 * swell, true);
        c.s.opacity(1);
      }
    }
    if (x + k * 161 > 0) {
      double rise = c.calm ? 0 : exp(-pow((t - 9.37) / .32, 2));
      double dip = c.calm ? 0 : exp(-pow((t - 9.69) / .23, 2));
      double heel =
          c.calm
              ? 0
              : -.10 * exp(-pow((t - 9.14) / .22, 2)) + .089 * exp(-pow((t - 9.56) / .24, 2));
      c.s.push(x, y + k * (-18 * rise + 6 * dip), heel);
      storm.vessel(0, 0, k, a, false, motion, night, 0);
      c.s.pop();
      // Ink changes before the canvas loses its last glint of warm sunlight.
      c.glow(
          x + .64 * k * 80, y - 103 * k, 121 * k, .21 * ease(t, 2, 4.5) * (1 - ease(t, 5.4, 8.37)));
    }
    double shot = t - WARNING / (double) FPS;
    if (shot >= 0) action.range(ex - 70 * es, ey - 39 * es, shot);
    crest(t, x, y, k);
    double lip = max(horizon + h * .164, h * (.795 + .011 * pitch - .018 * swell));
    if (lip < h) surf(a * 1.12 + 2, lip, 2.15 + wind * .72, night);
    if (rain > 0) storm.rain(a, rain * .92);
    if (t < 6.4) gulls(t, a);
  }

  private void gulls(double t, double a) {
    double w = c.w, h = c.h;
    for (int i = 0; i < 4; i++) {
      double u = (t - i * .27) / 5.37;
      c.bird(
          a + i * .29,
          w * (.05 + u * .87),
          h * (.55 - .39 * u) + 14 * sin(3.3 * i + a * 1.4),
          -.19 + .07 * i,
          .24 + i * .06);
    }
    if (c.calm || t < .76 || t > 3.69) return;
    double u = (t - 1.80) * .61;
    double size = 2.52 * exp(-u * u * 3.85);
    c.bird(a * .76, w * (.51 + u), h * (.432 - u * .26) + sin(a * 3.12) * 31, -.23 + .24 * u, size);
  }

  // No independent title card. Finish on the same clock, composition and wordmark as HOME.
  private void home(double t) {
    boolean gentle = c.calm;
    double w = c.w, h = c.h;
    double a = gentle ? 0 : r.t;
    double pull = gentle ? 1 : ease(t, 28.47, 33.72);
    double zoom = max(w / 880, h / 360);
    if (pull >= 1) Port.home(r);
    else {
      double s = zoom * mix(2.28, 1, pull);
      double finalX = (w - 880 * zoom) * .653 + 718 * zoom;
      double finalY = (h - 360 * zoom) * .40 + 86 * zoom;
      double lx = mix(.683 * w, finalX, pull), ly = mix(.412 * h, finalY, pull);
      Port.sky(r, lx - 718 * s, ly - 86 * s, s, a);
      double shipScale = min(1.94, min(w / 608, h / 334.)) * (1 + .12 * (1 - pull));
      double sea = ly + 132 * s;
      Port.clipper(
          r,
          w * mix(1.33, .715, pull),
          max(h * mix(.984, .869, pull), sea + .136 * h),
          shipScale,
          a,
          1);
      c.s.opacity(ease(t, 29.24, 32.79));
      Port.shade(r);
      c.s.opacity(1);
      haze(a, h * .49, .34 * (1 - pull));
      double light = ease(t, 29.17, 30.24) * (1 - ease(t, 30.38, 32.1));
      if (light > 0)
        c.s.sector(
            lx, ly, w, PI + .23 * sin((t - 29.82) * 1.59), .049, tint(0xffebab, .17 * light));
      storm.rain(t, rain(t) * .40);
      if (t > 29.3 && t < 33.08) {
        for (int j = 0; j < 3; j++) {
          double v = (t - 29.3 - j * .13) / 3.46;
          double k = (.47 + .13 * j) * sin(PI * clamp(v, 0, 1));
          if (k > .005)
            c.bird(
                t * .84 + j * .33,
                w * (1.06 - .92 * v) + 12 * j,
                h * (.379 - .28 * v) + j * 14,
                -.21 + .07 * j,
                k);
        }
      }
    }
    double title = ease(t, 31.58, 32.85);
    if (title <= 0) return;
    c.s.push(r.safeX, r.safeY, 0);
    if (title < 1) {
      double x = c.g.layout.homeX;
      double width = min(c.g.w * .45, 452) + 36;
      double left = x - width * .5;
      c.s.push(0, 0, 0);
      if (!gentle) c.s.clip(left, 0, width * title, h);
      c.s.opacity(gentle ? title : ease(title, 0, .38));
      r.menus.homeTitle();
      c.s.opacity(1);
      c.s.pop();
      if (!gentle) {
        double light = sin(PI * title);
        c.star(left + width * title, c.g.layout.cy - 90, light * 1.18, 0xffef9e);
        c.glow(left + width * title, c.g.layout.cy - 90, 86, light * .75);
      }
    } else r.menus.homeTitle();
    c.s.pop();
  }
}
