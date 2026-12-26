import static java.lang.Math.*;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * One crossing, 16 frames. Draw k behind the ship and k+16 in front, each at the waterline before
 * hull heave. Both use anchor (64,52) in a 128x96 cell, eight columns per row. Gravity acts down
 * the screen, independent of the ship's heading. Frames 0..5 raise the first wall, 6..10 throw
 * spray and catch the descending hull, and 11..15 leave a short wash. A single pass takes about
 * 0.85 seconds. Run java art/SurfArt.java in the project directory with JDK 17.
 */
public class SurfArt {
  static final int W = 128, H = 96, X = 64, Y = 52;
  static final int[] WATER = {
    0x42084370,
    0x59107999,
    0x7519aec2,
    0x8f22d5d6,
    0xaf51e5e5,
    0xb887f2ea,
    0xd6abfbf1,
    0xecd6fff9,
    0xfff5fff9
  };
  final double[] pigment = new double[W * H];
  final BufferedImage atlas = new BufferedImage(W * 8, H * 4, BufferedImage.TYPE_INT_ARGB);

  static double clamp(double x) {
    return max(0, min(1, x));
  }

  static double smooth(double x) {
    x = clamp(x);
    return x * x * (3 - 2 * x);
  }

  // The two scales travel with the sheet, so the lace tears without re-rolling the noise.
  static double foam(double x, double y) {
    return .47 * sin(1.74 * x + .71 * y + .88 * cos(y))
        + .31 * cos(x * 3.32 - y * 2.01)
        + .22 * sin(5.8 * x + y * 4.2);
  }

  // Multiple streamlets occupy the same fluid. Select a tone once per pixel to
  // avoid painting each intersection solid white.
  void dab(double x, double y, double rx, double ry, double light) {
    if (light <= 0 || rx <= 0 || ry <= 0) return;
    int i0 = (int) ceil(x - rx),
        i1 = (int) floor(x + rx),
        j0 = (int) ceil(y - ry),
        j1 = (int) floor(y + ry);
    for (int j = j0; j <= j1; j++)
      for (int i = i0; i <= i1; i++) {
        double u = (i - x) / rx, v = (j - y) / ry;
        if (u * u + v * v > 1 || i + X < 0 || i + X >= W || j + Y < 0 || j + Y >= H) continue;
        int k = (j + Y) * W + i + X;
        pigment[k] = max(pigment[k], light);
      }
  }

  // The leading lip lifts along a row of ballistic paths. Later fluid leaves the
  // hull more slowly, letting a hollow open underneath the curling white rim.
  void sheet(
      int side, double t, double origin, double waterline, double lift, double life, double seed) {
    if (t <= 0 || t > life) return;
    double p = t / life;
    for (int i = 0; i <= 90; i++) {
      double u = i / 90.;
      double ridge = pow(sin(PI * pow(u, 1.25)), .54);
      double fold = foam(3.3 * u, seed);
      double height = lift * (.09 + ridge * (.68 + .26 * fold + .21 * u));
      double duration = .57 + .43 * sqrt(height / lift);
      double tip = (p - .055 - .070 * (1 - u) * (1 - u)) / duration;
      if (tip <= 0 || tip >= 1.04) continue;
      double length = min(tip, .34 * (1 - smooth((tip - .42) / .55)));
      if (length < .002) continue;
      for (int j = 0; j <= 72; j++) {
        double tail = j / 72., age = tip - length * tail;
        double h = 4 * age * (1 - age);
        double lobe = foam(u * 7 + seed, tail * 1.8 + tip * .40);
        double filigree = foam(u * 15, tail * 4 + seed);
        double tear = smooth((tip - .24) / .55);
        double air = tail * (.65 + tear) + tear * 1.35 - .39 * lobe - .28 * filigree;
        if (air > 1.17) continue;
        double sweep = 1 - pow(1 - age, 2);
        double x =
            origin
                + u * (9 + 15 * sweep)
                + (11 + 3 * u) * sweep
                + (5 + lift * .25) * h * ridge
                - 3 * tail;
        x += (height - .54 * lift) * .28 * h * (1 - .75 * tail) + 1.4 * lobe * ridge;
        double y =
            waterline
                + 2 * u
                - 2.5 * fold
                - height * h * (1 - .72 * tail)
                + 1.3 * lobe
                + 2.6 * u * side;
        double rim = 1 - smooth(tail * 5);
        double light =
            .21
                + .18 * lobe
                + .14 * filigree
                + (.53 + .13 * filigree) * rim
                + .17 * h
                - .15 * tail
                - .25 * tear;
        double radius = .72 + (.53 + .36 * lobe) * rim * (1 - tear);
        dab(side * x + 2.8 * age * age, y, radius, radius, light);
      }
    }
  }

  // Foam dragged along the hull, then spread in broken, shallow arcs by the
  // return flow. The port and starboard currents have slightly different timing.
  void swash(int side, double p, double near, double reach, double depth, double seed) {
    if (p <= 0 || p >= 1) return;
    double force = smooth(p / .18) * (1 - smooth((p - .34) / .68));
    double sweep = 1 - pow(1 - p, 2);
    for (int j = 0; j < 168; j++) {
      double u = j / 167.;
      double a = u * reach;
      double ripple = foam(.16 * a, seed + p);
      double cut = foam(.51 * a, seed - p);
      double x = side * (u * (reach - 20 + sweep * 20) - 4 + 2 * sweep);
      double y =
          near
              + sweep * depth
              - (9 + 4 * sweep) * u * u * u
              + 2.6 * ripple
              + 1.5 * sin(u * 10 + seed - p * 5);
      double size = force * sqrt(1 - u * u) * (.62 + .31 * ripple + .17 * cut);
      double strength =
          (.87 - .34 * p + .28 * ripple + .33 * cut) * min(1, force * 2.6) * smooth((1 - u) / .13);
      if (strength < .15 + .35 * p * p) continue;
      dab(x, y + 2, 4 * size, 5.1 * size, .10 * force);
      dab(x, y, 4 * size, 3.9 * size, .30 * force);
      dab(x, y - 1, 3.2 * size, 2.6 * size, .48 * strength);
      dab(x, y - 1.7, 1.1 * size + .45, 1.2 * size + .3, strength);
      if (cut > .08) dab(x + side * 3, y + 2.2 + ripple, 2.2 * size, .75, .68 * strength);
      if (ripple > .1) dab(x + side * 5, y + 6.8 + cut, 3.1 * size, .66, .58 * strength);
    }
  }

  // A bead stretches in the direction of travel, rounds off at the apex,
  // and pushes a tiny pair of scudding ripples out on landing.
  void spray(
      int side,
      double t,
      int seed,
      int count,
      double startX,
      double baseY,
      double height,
      double life) {
    Random random = new Random(seed);
    for (int n = 0; n < count; n++) {
      double spread = random.nextDouble();
      double f = .22 + .78 * random.nextDouble();
      double h = height * f;
      double origin = startX + spread * 13;
      double y0 = baseY + random.nextDouble() * 7;
      double carry = (52 - origin) * (.12 + .88 * sqrt(random.nextDouble()));
      double radius = .43 + pow(random.nextDouble(), 2) * .80;
      double delay = .135 * random.nextDouble();
      double duration = life * sqrt(f);
      double u = (t - delay) / duration;
      if (u <= 0 || u > 1.38) continue;
      double v = min(1, u);
      double x = side * (origin + v * (2 - v) * carry) + 3 * v * v;
      double y = y0 + 6 * v - 4 * h * v * (1 - v);
      if (u < 1) {
        double length = min(.025, v) * (.53 + radius * .46);
        for (int i = 4; i >= 0; i--) {
          double s = i * length / 4;
          double r = radius * (1 - i * .10);
          double tx = x - (side * carry * (2 - 2 * v) + 6 * v) * s,
              ty = y - (6 - 4 * h * (1 - 2 * v)) * s;
          dab(tx, ty + .6, r + .24, r + .24, .37);
          dab(tx, ty, r, r, 1.06 - .12 * i);
        }
      } else {
        double d = (u - 1) / .38;
        for (int k = -1; k <= 1; k += 2)
          dab(x + k * d * 5, y + .9 * d, 1.6 * radius, .72, (1 - d) * .83);
      }
    }
  }

  // Water drawn up the planks as the bow climbs. It drains into short
  // horizontal filaments, then flattens against the hull on re-entry.
  void pressure(int side, double t) {
    double f = smooth(t / .15) * (1 - smooth((t - .63) / .21));
    for (int i = 0; i < 90; i++) {
      double u = i / 89.;
      double x = side * (34 * u - 1);
      double curl = foam(4 * u - 2 * t, side * 1.8 + 3 * t),
          pocket = foam(11 * u - t, side + 4 * t);
      double y = 10 - 6 * sin(PI * clamp(t / .65)) + 1.9 * curl - u * u;
      double strength = f * (.41 + .28 * curl + .32 * pocket) * smooth((1 - u) / .28);
      if (strength < .09) continue;
      dab(x, y + 2, 1.35, 4.4, strength * .46);
      dab(x, y, 1.2, 1.5, strength * .70);
      if (pocket > -.12) dab(x, y - .8, .98, .70, strength);
      if (curl > .21) dab(x + 2, y + 4, 2.8, .6, .6 * strength);
    }
  }

  void frame(int k) {
    Arrays.fill(pigment, 0);
    boolean front = k >= 16;
    double t = (k % 16 + .6) / 16;
    for (int s = -1; s <= 1; s += 2) {
      double clock = t - (s == 1 ? .073 : 0);
      if (!front) {
        swash(s, clock / .97, -1, 58, 4, s + 1.3);
        sheet(s, clock, 14, -4, s < 0 ? 25 : 23, s < 0 ? .63 : .67, 2.7 * s);
        sheet(s, clock - .10, 18, 2, s < 0 ? 11 : 15, .50, 3.8 * s);
        spray(s, clock, 200 + s, 61, 17, -5, s < 0 ? 40 : 35, .69);
        spray(s, clock - .12, 250 + s, 13, 30, -8, s < 0 ? 32 : 24, .52);
      } else {
        pressure(s, clock);
        swash(s, clock / .83, 8, 53, 10, s * 1.7);
        sheet(s, clock - .05, 15, 9, 10, .42, s * 1.8);
        spray(s, clock - .043, 300 + s, 18, 15, 4, s < 0 ? 18 : 16, .46);
        swash(s, (clock - .405) / .61, 9, 57, 18, s * 2.6);
        sheet(s, clock - .415, 11, 12, 9, .34, s * 4.9);
        spray(s, clock - .41, 400 + s, 24, 10, 10, 14, .34);
      }
    }
    double fade = smooth(t / .14) * (1 - smooth((t - .76) / .24));
    for (int y = 0; y < H; y++)
      for (int x = 0; x < W; x++) {
        double w = pigment[y * W + x];
        if (w <= 0) continue;
        int color = WATER[(int) round(clamp(w) * (WATER.length - 1))];
        int alpha = (int) round((color >>> 24) * fade * clamp(w * 10));
        if (alpha > 0) atlas.setRGB(k % 8 * W + x, k / 8 * H + y, alpha << 24 | color & 0xffffff);
      }
  }

  public static void main(String[] args) throws Exception {
    System.setProperty("java.awt.headless", "true");
    SurfArt art = new SurfArt();
    for (int k = 0; k < 32; k++) art.frame(k);
    ImageIO.write(art.atlas, "png", new File("app/src/main/assets/surf.png"));
  }
}
