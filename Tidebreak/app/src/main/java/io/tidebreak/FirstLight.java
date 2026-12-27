package io.tidebreak;

import static io.tidebreak.Battle.clamp;
import static io.tidebreak.Cinema.*;
import static java.lang.Math.*;

/** Dawn. A sweep from the beacon to the hull, then a crest matches the game's overhead shot. */
final class FirstLight {
  final Cinema c;
  final Renderer r;

  FirstLight(Cinema cinema) {
    c = cinema;
    r = c.r;
  }

  void poster(double t) {
    panorama(1.03, c.w * .85, c.h * .245, t);
    Port.clipper(r, c.w * .475, c.h * .85, min(c.w / 324, 2.1), t, .58);
    c.roller(t, c.h * .82, 1.9, false);
    c.edges(.26);
  }

  void panorama(double zoom, double lampX, double lampY, double t) {
    double s = max(c.w / 880, c.h / 360) * zoom;
    double x = clamp(lampX - 718 * s, c.w - 880 * s, 0);
    double y = clamp(lampY - 86 * s, c.h - 360 * s, 0);
    Port.sky(r, x, y, s, t + 3);
    c.mist(t, y + 183 * s, 39 * s, .21);
    double k = .84 + .14 * cos(t * 3.12);
    c.glow(x + 522 * s, y + 151 * s, 132 * s, .17);
    c.glow(x + 718 * s, y + 87 * s, 46 * s, k * .88);
    c.star(x + 718 * s, y + 87 * s, k, 0xffff96);
  }

  void draw(double t) {
    double w = c.w, h = c.h;
    double a = c.calm ? t * .26 : t;
    if (t < 1.98) {
      double p = c.calm ? .6 : ease(t, -.9, 2.95);
      double base = max(w / 880, h / 360);
      double z = mix(2.12, 1.38, p);
      double lx = w * mix(.58, .755, p), ly = h * mix(.44, .295, p);
      panorama(z, lx, ly, a);
      c.veil(0x142650, .57 * (1 - ease(t, .12, 1.8)));
      double light = ease(t, 0, .47) * (1 - ease(t, 1.14, 1.83));
      r.s.sector(lx, ly, w, PI + .12 - .27 * sin(a * 1.87), .074, tint(0xffed9a, .21 * light));
      c.glow(lx, ly, 44 * z * base, .59 * light);
      c.star(lx, ly, light, 0xffface);
      c.edges(.52);
      for (int j = 0; j < 3; j++) {
        double v = (a + .6 + j * .15) / 3.;
        c.bird(
            a + j * .26,
            w * (.074 + v * .41) - j * 41,
            h * (.65 + .055 * j - .38 * v),
            -.16 + j * .11,
            .25 + .21 * v);
      }
    } else if (t < 4.2) {
      double f = ease(t, 1.86, 4.91);
      double p = c.calm ? .75 : f;
      panorama(1.13, w * (.84 + .12 * p), h * .197, a);
      double s = min(w / 337., h / 185.) * (1.09 - .35 * p);
      Port.clipper(r, w * (.74 - .31 * p), h * (.867 - .047 * p), s, a, 1.36);
      c.roller(a * 1.2, h * .794, 1.94, false);
      c.roller(a * .85 + 3, h * .838, 2.75, false);
      c.edges(.28);
      double u = a - 2;
      for (int j = 0; j < 4; j++)
        c.bird(
            a + j * .34,
            w * (.07 + u * .16) + j * 41,
            h * (.32 - .093 * u) + sin(j * 2.5) * 27,
            .16,
            .23 + j * .046);
    } else if (t < 514. / 60. && c.o.voyage != null) {
      Battle b = c.o.voyage;
      double v = t - 4.2, d = ease(v, 0, 4.1);
      c.live(
          b.player.x - 38, b.player.y - 18, 1.95 - .65 * d + .26 * sin(v * 1.3), .115 - .218 * d);
      c.edges(.47);
      for (int j = 0; j < 4; j++) {
        double x = w * (.24 + j * .076 + .09 * sin(a * .56));
        r.s.sector(
            x, -h * .55, h * 2, 2.14, .023 + .012 * j, tint(0xffefc8, .052 + .017 * sin(a + j)));
      }
      c.mist(a, h * .75, h * .29, .12);
      for (int j = 0; j < 5; j++) {
        double u = a - 4.2 - j * .21;
        c.bird(
            a + j * .32,
            w * (1.03 - u * .38),
            h * (.13 + .107 * u) + sin(j * 2.) * 58,
            -.34,
            .31 + j * .058);
      }
    } else {
      double d = ease(t, 8.36, 12.55);
      panorama(1.06 - .055 * d, w * .86, h * .234, a);
      Port.clipper(
          r, w * (.762 - (c.calm ? 0 : .046 * d)), h * .817, min(h / 331, w / 609.), a, .98);
      c.roller(a, h * .826, 1.99, false);
      c.roller(a * .9 + 2, h * .875, 2.8, false);
      r.s.shade(0, 0, w * .64, h, 0xf9041b2c, 0x00041b2c, false);
      c.edges(.42);
      double x = w * .295;
      c.letter(t, 8.87, x, h * .447, min(617, w * .50), Words.SUN_SUB, 0xffefba);
      if (t > 9.61) {
        double l = ease(t, 9.61, 10.27);
        for (int j = 0; j < 32; j++) {
          double m = (j * .724 + t * .23) % 1;
          double xx = x + w * ((j * .38571) % 1 - .5) * .48, yy = h * (.77 - m * .43);
          r.box(xx, yy, j % 3 + 1, 3, tint(0xffdb7f, l * .75 * sin(m * PI)));
        }
      }
    }
    // A foreground gull crosses the lens as the edit changes scale.
    if (!c.calm && t > 1.22 && t < 2.48) {
      double p = (t - 1.22) / 1.26, s = .35 + pow(p, 3) * 8.;
      c.bird(t * 1.12, w * (1.18 - 1.55 * p), h * (.66 - .47 * p), .29, s);
    }
    double wash = 1 - ease(abs(t - 4.2), 0, .38);
    if (wash > 0 && !c.calm) c.mist(t * 2, h * (.66 - (t - 3.9) * 1.4), h * .66, wash * .84);
    c.veil(0xe1f6ee, wash * (c.calm ? .25 : .85));
    double turn = 1 - ease(abs(t - 514. / 60.), 0, .5);
    c.veil(0xffdfa1, turn * (c.calm ? .33 : .86));
  }
}
