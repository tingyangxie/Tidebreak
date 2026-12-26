import static java.lang.Math.*;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.File;
import java.util.Arrays;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Original tileable bathymetry and pixel art. Run from Tidebreak with java art/Seabed.java. To
 * change the geometry, see chart() and offshore(). All primitives wrap at the map edge.
 */
public final class Seabed {
  static final int N = 1024, MASK = N - 1;
  static final double TAU = PI * 2;
  static final int[][] OCEAN = {
    {0x0c3667, 0x0c4e82, 0x09699a, 0x087fa6, 0x0798b0, 0x20afb7, 0x4cbfc0, 0x7ecfc4, 0xa6d8c2},
    {0x14234b, 0x1b315a, 0x214468, 0x334e75, 0x455e81, 0x637185, 0x897e88, 0xad958e, 0xdba886},
    {0x070f26, 0x0b1835, 0x102442, 0x10304e, 0x143f5d, 0x16516b, 0x276779, 0x437d8d, 0x6797a3},
    {0x0a113e, 0x101b4c, 0x0f2659, 0x0e3563, 0x074768, 0x055d70, 0x05777b, 0x129384, 0x38b7a0}
  };
  final BufferedImage image = new BufferedImage(N, N, BufferedImage.TYPE_INT_RGB);
  final int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
  final int[] veil = new int[N * N];
  final float[] depths = new float[N * N];
  final int stage;
  final int[] palette;
  private Random rng;
  final float[] gradient = new float[256 * 256];

  Seabed(int stage) {
    this.stage = stage;
    palette = OCEAN[stage];
    rng = new Random(82497 + stage * 462);
    for (int i = 0; i < gradient.length; i++) gradient[i] = rng.nextFloat() - .5f;
  }

  static int index(int x, int y) {
    return (x & MASK) + ((y & MASK) << 10);
  }

  int between(int a, int b) {
    return a + rng.nextInt(b - a + 1);
  }

  static int mix(int a, int b, double k) {
    int v = (int) (max(0, min(1, k)) * 256);
    return (((a & 0xff00ff) * (256 - v) + (b & 0xff00ff) * v) >>> 8 & 0xff00ff)
        | (((a & 0xff00) * (256 - v) + (b & 0xff00) * v) >>> 8 & 0xff00);
  }

  static double smooth(double x) {
    return x * x * (3 - 2 * x);
  }

  static double mask(double x) {
    return smooth(min(1, max(0, x)));
  }

  static double square(double x) {
    return x * x;
  }

  double noise(double x, double y, int n) {
    double a = x * n / N, b = y * n / N;
    int u = (int) floor(a), v = (int) floor(b);
    double fx = smooth(a - u), fy = smooth(b - v);
    int i = Math.floorMod(u, n), j = Math.floorMod(v, n), k = (i + 1) % n, h = (j + 1) % n;
    return (gradient[i + 256 * j] * (1 - fx) + gradient[k + 256 * j] * fx) * (1 - fy)
        + (gradient[i + 256 * h] * (1 - fx) + gradient[k + 256 * h] * fx) * fy;
  }

  void dot(int x, int y, int color) {
    pixels[index(x, y)] = color;
  }

  void tint(int x, int y, int color, double alpha) {
    int i = index(x, y);
    pixels[i] = mix(pixels[i], color, alpha);
  }

  void rect(int x, int y, int w, int h, int c) {
    for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) dot(i, j, c);
  }

  void line(int x, int y, int u, int v, int c) {
    int len = max(1, max(abs(u - x), abs(v - y)));
    for (int i = 0; i <= len; i++)
      dot(
          x + (int) round((u - x) * i / (double) len),
          y + (int) round((v - y) * i / (double) len),
          c);
  }

  void ellipse(int x, int y, int r, int h, int c, double alpha) {
    for (int b = -h; b <= h; b++) {
      int l = (int) round(r * sqrt(max(0, 1 - square(b / (h + .2)))));
      for (int a = -l; a <= l; a++) tint(x + a, y + b, c, alpha);
    }
  }

  void polygon(int color, int... xy) {
    int minY = xy[1], maxY = xy[1];
    for (int i = 3; i < xy.length; i += 2) {
      minY = min(minY, xy[i]);
      maxY = max(maxY, xy[i]);
    }
    int[] x = new int[xy.length];
    for (int row = minY; row < maxY; row++) {
      int count = 0;
      for (int i = 0; i < xy.length; i += 2) {
        int j = (i + 2) % xy.length;
        if ((xy[i + 1] <= row) == (xy[j + 1] <= row)) continue;
        x[count++] =
            (int) round(xy[i] + (xy[j] - xy[i]) * (row + .5 - xy[i + 1]) / (xy[j + 1] - xy[i + 1]));
      }
      Arrays.sort(x, 0, count);
      for (int i = 0; i + 1 < count; i += 2) rect(x[i], row, x[i + 1] - x[i], 1, color);
    }
  }

  // Hollow, low-contrast sand ripples below the surface. Every oscillator has an integer period.
  void floorTile() {
    for (int y = 0; y < N; y++)
      for (int x = 0; x < N; x++) {
        int i = index(x, y);
        double fine = noise(x, y, 123) * .6 + noise(y, x, 211) * .4;
        double u = x + 90 * noise(x, y, 5) + 23 * noise(y, x, 16) + 3.4 * noise(x, y, 71);
        double v = y + 112 * noise(y, x, 5) + 21 * noise(x, y, 18) + 3 * noise(y, x, 65);
        double a = TAU * u / N, b = TAU * v / N;
        double bank =
            switch (stage) {
              case 0 -> .32 * sin(2 * b + a - .4 * sin(a * 3)) + .14 * cos(3 * a - 2 * b + .8);
              case 1 -> .26 * sin(b - 2 * a + .44 * cos(b * 4)) + .18 * cos(2 * b + 2 * a);
              case 3 ->
                  -.29 * cos(3 * a + .67 * sin(4 * b))
                      + .11 * sin(b * 4 - a * 3)
                      - .10 * cos(2 * b - a);
              default -> .27 * sin(2 * a + 2 * b + sin(3 * b)) - .17 * cos(a - 3 * b);
            };
        double h =
            .49
                + .67 * bank
                + .40 * noise(u, v, 5)
                + .18 * noise(v, u, 11)
                + .076 * noise(u, v, 25)
                + .028 * fine;
        h += .027 * noise(x, y * 4, 52) + .04 * noise(u, v, 22) + .019 * noise(u, v, 58);
        if (stage == 3) {
          double band = cos(3 * a + sin(2 * b) * .55);
          h = .93 * h + .14 * mask(-band + .16);
        }
        h = min(.97, max(.01, h));
        depths[i] = (float) h;
        double shade = h * 7.65;
        double ridge =
            sin(TAU * (31 * y + 7 * x) / N + 12 * noise(x, y, 6) + 3.5 * noise(y, x, 19));
        shade +=
            (mask((h - .41) * 3.4))
                * (pow((ridge + 1) * .5, 6) - .28)
                * (.25 + .26 * noise(y, x, 8));
        shade += .16 * noise(u, v * 5, 26) + .075 * noise(u, v * 9, 35);
        shade += .055 * fine;
        shade = round(shade * 8) / 8.;
        int k = max(0, min(7, (int) shade));
        pixels[i] = mix(palette[k], palette[k + 1], shade - k);
      }
    for (int i = 0; i < 3600; i++) {
      int x = rng.nextInt(N), y = rng.nextInt(N);
      int c = rng.nextBoolean() ? palette[8] : palette[0], r = between(1, 5);
      tint(x, y, c, .16);
      if (r >= 3) {
        tint(x + 1, y, c, .15);
        tint(x, y + 1, palette[0], .14);
      }
    }
    System.arraycopy(pixels, 0, veil, 0, pixels.length);
  }

  // Irregular stone tops, overhangs, shadows and small fractures.
  void stone(int x, int y, int r) {
    int h = max(2, r * 5 / 8), depth = between(max(1, r / 4), max(1, r / 2));
    int base = stage == 0 ? 0x346f76 : 0x465675;
    int top = mix(base, stage == 0 ? 0xc9d499 : 0xb59787, .27 + rng.nextDouble() * .33);
    int dark = stage == 0 ? 0x085470 : 0x20385b;
    int lit = mix(top, 0xede7b3, .36);
    ellipse(x + 3, y + depth + 3, r + 3, h, dark, .4);
    int u = between(-r / 3, r / 3);
    for (int d = depth; d >= 0; d--) {
      int c = d == 0 ? top : mix(dark, base, .35);
      polygon(
          c,
          x - r,
          y + d - 1,
          x - r / 2,
          y + d - h,
          x + r / 2,
          y + d - h + 1,
          x + r,
          y + d + 1,
          x + r / 2,
          y + d + h,
          x - r / 2 + u,
          y + d + h - 1);
      if (d > 0) line(x - r, y + d - 1, x - r / 2 + u, y + d + h - 1, mix(base, top, .11));
    }
    line(x - r, y - 1, x - r / 2, y - h, lit);
    line(x - r / 2, y - h, x + r / 3, y - h, lit);
    line(x + r / 2, y + h, x + r / 2, y + h + depth - 1, dark);
    polygon(
        mix(top, base, .42),
        x + r / 3,
        y - h + 1,
        x + r,
        y + 1,
        x + r / 2,
        y + h,
        x + u,
        y + h - 1);
    for (int i = 0; i < r; i++) {
      int px = x + between(-r / 2, r / 2), py = y + between(-h / 2, h / 2);
      rect(px, py, between(1, 3), 1, rng.nextBoolean() ? mix(top, base, .5) : lit);
    }
  }

  void fan(int x, int y, int scale, int color) {
    int dark = mix(color, 0x132744, .64), lit = mix(color, 0xffefbc, .72);
    for (int j = -2; j <= 2; j++) {
      int a = x, b = y;
      int len = between(3, 5);
      for (int k = 0; k < len; k++) {
        int nx = a + j * scale + between(-1, 1), ny = b - between(2, 4) * scale;
        line(a, b + 1, nx, ny + 1, dark);
        line(a + 1, b, nx + 1, ny, dark);
        line(a, b, nx, ny, k == 0 ? dark : color);
        if (k > 0) {
          int dx = between(2, 3) * scale * (k % 2 == 0 ? -1 : 1);
          line(nx, ny + 1, nx + dx, ny - 1, dark);
          line(nx, ny, nx + dx, ny - 2, color);
          rect(nx + dx, ny - between(3, 4), scale, 3, color);
          dot(nx + dx, ny - 4, lit);
        }
        a = nx;
        b = ny;
      }
      rect(a, b, 2, 2, lit);
    }
  }

  void kelp(int x, int y, int length) {
    int base = stage == 0 ? 0x1a6965 : 0x204863;
    int tip = stage == 0 ? 0xb8d662 : 0xbb9e83;
    for (int j = -3; j <= 3; j++) {
      int a = x + between(-3, 3), l = between(length / 2, length);
      double phase = rng.nextDouble() * TAU;
      for (int k = 0; k < l; k++) {
        double f = k / (double) l;
        int u = a + (int) round(2.3 * sin(phase + k * .45) + f * (j * 2 - 4));
        int c = mix(base, tip, .67 * f + .12 * rng.nextDouble());
        rect(u, y - k, k < l * .78 ? 3 : 2, 1, c);
        dot(u + 1, y - k, mix(c, tip, .3));
      }
    }
  }

  void shelf(int x, int y, int r, int color) {
    int dark = mix(color, 0x12344f, .72);
    int light = mix(color, 0xffdfb1, .53);
    for (int i = 0; i < 6; i++) {
      int u = x + between(-r, r), v = y - i * r / 4 + between(-1, 1);
      int radius = between(r / 2, r);
      ellipse(u, v + 2, radius, 3, dark, 1);
      ellipse(u, v, radius, 3, light, 1);
      ellipse(u + 1, v, radius - 2, 2, color, 1);
      for (int j = 0; j < 6; j++)
        dot(u + between(-radius / 2, radius / 2), v + between(-1, 1), dark);
    }
  }

  void mound(int x, int y, int r) {
    int dark = stage == 0 ? 0x0a5872 : 0x0a2548;
    for (int i = 0; i < 19; i++) {
      int u = x + between(-r, r), v = y + between(-r / 3, r / 3);
      ellipse(u + 3, v + 4, r / 3, r / 5, dark, .17);
    }
    for (int i = 0; i < r; i++) {
      int a = x + between(-r * 3 / 2, r * 3 / 2), b = y + between(-r / 2, r / 2);
      rect(a, b, between(1, 4), 2, dark);
      rect(a, b - 1, 2, 1, palette[6]);
    }
    for (int i = 0; i < r / 3; i++) {
      int a = x + between(-r, r), b = y - r / 3 + i * 2;
      stone(a, b, between(4, 13));
      if (i % 2 == 0) kelp(a, b - 2, between(8, 19));
      if (i % 4 == 1) fan(a, b, 1, stage == 0 ? 0xf07869 : 0xc28b93);
      if (i % 4 == 3) shelf(a, b - 3, between(5, 9), i % 8 == 3 ? 0xcfa277 : 0xa67696);
    }
  }

  // Broken keel. Work in the hull's local coordinates and rotate at the pixel level.
  int keelX, keelY;
  double keelCos, keelSin;

  int hullX(int a, int b) {
    return keelX + (int) round(a * keelCos - b * keelSin);
  }

  int hullY(int a, int b) {
    return keelY + (int) round(a * keelSin + b * keelCos);
  }

  void plank(int a, int b, int c, int d, int color) {
    line(hullX(a, b), hullY(a, b), hullX(c, d), hullY(c, d), color);
  }

  void ruin(int x, int y, double angle) {
    keelX = x;
    keelY = y;
    keelCos = cos(angle);
    keelSin = sin(angle);
    int dark = 0x171e3e, wood = 0x95694e, edge = 0xdaab70;
    for (int a = -60; a <= 60; a += 3) {
      int beam = (int) (19 * sqrt(1 - square(a / 62.)));
      ellipse(hullX(a, 0) + 4, hullY(a, 0) + 7, beam + 3, beam + 1, dark, .11);
    }
    for (int b = -16; b <= 16; b++) {
      int len = (int) (55 * sqrt(1 - square(b / 17.)));
      int c = b % 5 == 0 ? 0x463b47 : b % 5 == 1 ? 0xa78365 : 0x795751;
      int stop = between(-6, 6) + b / 3;
      plank(-len, b, stop - 8, b, c);
      plank(stop + 3, b, len, b, c);
    }
    for (int j : new int[] {-1, 1}) {
      for (int a = -54; a < 54; a++) {
        if (a >= -12 && a <= 3) continue;
        int b = j * (int) round(18 * sqrt(1 - square(a / 55.)));
        plank(a, b + 3, a, b - 1, dark);
        plank(a, b + 2, a, b, wood);
        dot(hullX(a, b), hullY(a, b), edge);
      }
    }
    for (int a = -45; a <= 45; a += 7) {
      int len = (int) (16 * sqrt(1 - square(a / 58.)));
      for (int j : new int[] {-1, 1}) {
        int stop = (a > -18 && a < 9 ? between(4, 10) : 1) * j;
        plank(a, j * len, a, stop, dark);
        plank(a + 1, j * len, a + 1, stop, wood);
        plank(a + 2, j * len, a + 2, stop, 0xd3a370);
        if (a < 30 && a > -39) {
          int u = hullX(a, j * len), v = hullY(a, j * len);
          line(u, v, u + 2, v - 6, dark);
          line(u + 1, v, u + 3, v - 6, wood);
          rect(u + 1, v - 6, 2, 2, edge);
        }
      }
    }
    for (int j = 0; j < 7; j++) {
      int len = 12 - j / 3;
      plank(-45 + j, -len, -45 + j, len, j % 3 == 0 ? edge : wood);
    }
    for (int w = -1; w < 3; w++) plank(20, w, 65, 27 + w, w < 0 ? edge : w == 2 ? dark : wood);
    plank(42, 25, 53, 4, dark);
    plank(41, 25, 52, 4, edge);
    plank(51, 6, 23, -12, dark);
    for (int i = 0; i < 35; i++) {
      int a = between(-54, 51), b = between(-37, 39);
      if (abs(b) < 19) continue;
      plank(a, b, a + between(2, 12), b + between(-4, 4), wood);
    }
    kelp(hullX(-17, 14), hullY(-17, 14), 14);
    kelp(hullX(37, -8), hullY(37, -8), 12);
    fan(hullX(-33, 8), hullY(-33, 8), 1, 0xad847f);
  }

  // A cluster of basalt columns. Tops are hexagonal, walls descend toward the trench.
  void column(int x, int y, int r, int drop) {
    int h = max(2, r / 2), m = r / 2;
    int top = mix(0x16516c, 0x517c91, rng.nextDouble());
    int edge = mix(top, 0x84c7b9, .42);
    int shadow = 0x0a142f, face = 0x112646;
    polygon(shadow, x - r, y, x + r, y, x + r, y + drop, x, y + drop + h, x - r, y + drop);
    polygon(face, x - r, y, x - m, y + h, x - m, y + h + drop, x - r, y + drop);
    rect(x - m, y, 2 * m, drop + h, mix(face, top, .18));
    line(x - m, y, x - m, y + h + drop, mix(face, top, .29));
    line(x + m, y + h, x + m, y + h + drop, shadow);
    polygon(top, x - r, y, x - m, y - h, x + m, y - h, x + r, y, x + m, y + h, x - m, y + h);
    line(x - r, y, x - m, y - h, edge);
    line(x - m, y - h, x + m, y - h, edge);
    line(x - r, y, x - m, y + h, mix(top, edge, .3));
    for (int i = 0; i < r / 2; i++) dot(x + between(-m, m), y + between(-h + 1, h - 1), edge);
  }

  void basalt(int x, int y, int n) {
    ellipse(x + 5, y + 17, 12 * n + 10, 6 * n + 9, 0x04172c, .26);
    for (int i = 0; i < 34; i++) {
      int u = x + between(-16 * n, 16 * n), v = y + between(-n * 9, n * 9);
      int r = between(4, 12);
      ellipse(u + 3, v + 6, r, 3 + r / 2, 0x061533, .19);
      if (i % 3 == 1) column(u, v, r / 2, between(2, 6));
    }
    for (int row = -n; row <= n; row++) {
      int count = max(1, n - abs(row));
      for (int a = -count; a <= count; a++) {
        int r = between(6, 11), drop = between(6, 17) + (row < 0 ? 8 : 0);
        int u = x + a * 15 + (row % 2) * 7 + between(-1, 1);
        int v = y + row * 11 - drop + between(-2, 2);
        column(u, v, r, drop);
        if (a == count || a == -count) {
          int k = a > 0 ? 1 : -1;
          for (int j = 0; j < 9; j++) {
            int xx = u + k * between(8, 22), yy = v + between(-3, 13);
            rect(xx, yy, 2, 2, 0x08597b);
            dot(xx, yy, 0x5199a4);
          }
        }
      }
    }
  }

  void fissure(int x, int y, int width) {
    int prev = 0;
    for (int i = 0; i < width; i++) {
      double phase = i * PI / width;
      int dy = between(-1, 1) + (int) (sin(i * .17) * 3 + 6 * sin(i * .081) - i * .4);
      double d = sin(phase);
      int r = (int) (22 * d);
      for (int j = -r; j <= r; j++)
        tint(x + i, y + j + dy, 0x00abb1, d * (1 - abs(j / (r + .5))) * .55);
      if (i > 0) {
        tint(x + i, y + dy + 1, 0x69cad5, .4);
        line(x + i - 1, y + prev, x + i, y + dy, mix(0x1499a8, 0x85e0cf, .4 + .6 * d));
        if (i % 11 == 0) line(x + i, y + dy, x + i + 2, y + dy - 3, 0x398e9f);
      }
      prev = dy;
    }
  }

  void wisps(int x, int y, int r) {
    for (int i = 0; i < r; i++) {
      int u = x + between(-r, r), v = y + between(-r / 3, r / 3);
      int h = between(3, 10);
      ellipse(u, v + 1, h, 2, 0x0e4460, .4);
      if (i % 7 == 0) kelp(u, v, h + 2);
      else {
        int c = stage == 0 ? 0x379e79 : 0x3f6271;
        line(u, v, u - 2, v - h, c);
        line(u + 1, v, u, v - h + 1, mix(c, 0xb9d084, .34));
        dot(u - 2, v - h, 0xa2c374);
      }
    }
  }

  void shells(int x, int y) {
    for (int i = 0; i < 22; i++) {
      int u = x + between(-38, 38), v = y + between(-15, 15);
      int c = stage == 0 ? 0x72afb1 : 0x9f8b83;
      tint(u, v, 0x375367, .55);
      tint(u + 1, v, 0x375367, .5);
      rect(u - 1, v - 1, 2, 1, c);
    }
    int c = 0xff9d65;
    for (int i = 0; i < 5; i++) {
      int a = (int) round(cos(i * TAU / 5) * 5), b = (int) round(sin(i * TAU / 5) * 4);
      line(x + 1, y + 2, x + a + 1, y + b + 2, 0x294451);
      line(x, y, x + a, y + b, c);
      line(x + 1, y, x + 1 + a, y + b, c);
    }
    rect(x - 1, y - 1, 3, 2, 0xfcc087);
  }

  void vents(int x, int y) {
    for (int i = 0; i < 26; i++) {
      int a = x + between(-17, 17), b = y + between(-12, 11);
      int r = between(1, 3);
      ellipse(a, b - 1, r, r, 0x135d72, .9);
      ellipse(a, b - r, r, r - 1, 0x3e9da9, .65);
      dot(a - 1, b - r, 0x81d2c8);
    }
  }

  void anchor(int x, int y) {
    int dark = 0x192943, brass = 0xbd8a5c;
    for (int k = 0; k < 2; k++) {
      int u = x + k, v = y - 2 * k;
      int c = k == 0 ? dark : brass;
      ellipse(u, v, 3, 3, c, 1);
      ellipse(u, v, 1, 1, dark, 1);
      for (int i = -1; i <= 1; i++) {
        line(u + i, v + 2, u - 5 + i, v + 18, c);
        line(u - 9, v + 4 + i, u + 6, v + 8 + i, c);
        line(u - 14, v + 10 + i, u - 5, v + 18 + i, c);
        line(u - 5, v + 18 + i, u + 8, v + 16 + i, c);
      }
      polygon(c, u - 16, v + 7, u - 9, v + 10, u - 15, v + 14);
      polygon(c, u + 9, v + 13, u + 9, v + 19, u + 3, v + 16);
    }
    for (int i = 0; i < 10; i++) {
      int u = x - i * 3, v = y - (int) round(4 * sin(i * .5) + i * 1.9);
      ellipse(u, v, 2, 1, 0x68495b, 1);
      dot(u, v, 0xce9762);
    }
  }

  // The lost harbour. Blend lit surfaces into the sea floor before applying surface glints.
  void halo(int x, int y, int rx, int ry, int color, double strength) {
    for (int v = -ry; v <= ry; v++)
      for (int u = -rx; u <= rx; u++) {
        double f = 1 - square(u / (double) rx) - square(v / (double) ry);
        if (f > 0) tint(x + u, y + v, color, round(96 * strength * f * f * f) / 96.);
      }
  }

  static final int NIGHT = 0x061537, JADE = 0x377884, TURQUOISE = 0x85ccbc;

  void course(int x, int y, int half, int height, int color) {
    // A bevelled block with an exposed top plane and a shaded return.
    int left = x - half, right = x + half;
    rect(left, y, 2 * half, height, NIGHT);
    rect(left + 1, y, 2 * half - 2, height - 1, color);
    polygon(
        mix(color, NIGHT, .48),
        right,
        y,
        right + 5,
        y - 3,
        right + 5,
        y + height - 3,
        right,
        y + height);
    polygon(mix(color, TURQUOISE, .40), left, y, left + 5, y - 3, right + 5, y - 3, right, y);
    rect(left, y, 2 * half, 1, mix(color, TURQUOISE, .65));
    rect(left + 1, y + 1, 1, height - 2, mix(color, TURQUOISE, .34));
    for (int j = 0; j < half / 2; j++) {
      int u = x + between(-half + 2, half - 2);
      dot(u, y + between(1, height - 1), mix(color, NIGHT, .47));
    }
  }

  void pier(int x, int y, int height, boolean broken) {
    halo(x + 11, y + 4, 39, 14, NIGHT, .87);
    course(x, y - 3, 13, 6, 0x1a465a);
    course(x, y - 7, 11, 5, JADE);
    for (int h = 8; h < height; h += 9) {
      int base = y - h - 8;
      course(x, base, 8, 9, mix(0x184260, JADE, .25 + rng.nextDouble() * .46));
      for (int i = -6; i < 6; i += 4) {
        rect(x + i, base + 1, 1, 7, 0x153054);
        rect(x + i + 1, base + 1, 1, 7, 0x517f85);
      }
    }
    if (broken) {
      course(x, y - height - 4, 9, 6, 0x315d70);
      polygon(
          NIGHT,
          x - 9,
          y - height - 5,
          x + 1,
          y - height - 6,
          x + 4,
          y - height - 1,
          x - 4,
          y - height + 1);
      line(x - 9, y - height - 5, x - 3, y - height - 2, 0x68bca8);
    } else {
      course(x, y - height - 4, 10, 5, 0x2a6b73);
      course(x, y - height - 9, 12, 6, 0x2d536e);
      for (int i = -9; i <= 9; i += 6) rect(x + i, y - height - 7, 3, 2, 0x739f9d);
    }
  }

  void arch(int x, int y) {
    // Masonry voussoirs and the deep shadow in the tunnel beneath them.
    for (int j = 0; j < 24; j++) {
      double a = j * PI / 23;
      ellipse(
          x + 14 + (int) round(cos(a) * 32), y + 4 - (int) round(sin(a) * 20), 6, 4, NIGHT, .23);
    }
    pier(x - 34, y, 35, false);
    pier(x + 34, y, 35, false);
    for (int d = 6; d >= 0; d--)
      for (int j = 0; j < 15; j++) {
        double a = PI * j / 15, b = PI * (j + .97) / 15;
        int[] points = new int[8];
        for (int k = 0; k < 4; k++) {
          double t = k == 0 || k == 3 ? a : b;
          int r = k <= 1 ? (j == 7 ? 46 : 41) : 27;
          points[2 * k] = x + (int) round(cos(t) * r);
          points[2 * k + 1] = y - 44 - (int) round(sin(t) * r * .83);
        }
        int c = mix(0x2c6278, 0x498794, rng.nextDouble());
        {
          int[] shifted = points.clone();
          for (int k = 0; k < 4; k++) {
            shifted[k * 2] += d;
            shifted[k * 2 + 1] -= d;
          }
          polygon(d > 0 ? mix(c, TURQUOISE, .45) : c, shifted);
        }
        if (d > 0) {
          line(points[0] + d, points[1] - d, points[0] + d + 1, points[1] - d, 0x30637b);
          continue;
        }
        for (int chip = 0; chip < 5; chip++) {
          int rx = (points[0] + points[4]) / 2 + between(-2, 2);
          int ry = (points[1] + points[5]) / 2 + between(-2, 2);
          rect(rx, ry, between(1, 2), 1, rng.nextBoolean() ? 0x28576a : 0x59ad99);
        }
        line(points[0], points[1], points[2], points[3], TURQUOISE);
        line(points[0], points[1], points[6], points[7], 0x163353);
        line(points[4], points[5], points[6], points[7], 0x142d53);
      }
    for (int i = 0; i < 7; i++) {
      int u = x + between(-39, 43),
          v = y - 44 - (int) round(sqrt(max(0, 1681 - square(x - u))) * .83);
      int length = between(3, 12);
      for (int j = 0; j < length; j++) {
        int a = u + (int) round(sin(j * .56));
        rect(a, v + j, 2, 1, mix(0x0a4152, 0x55b293, j / (double) length));
      }
    }
    ellipse(x, y - 72, 3, 4, 0x0d3259, 1);
    ellipse(x, y - 72, 1, 2, 0x6ce5cc, 1);
    halo(x, y - 72, 16, 19, 0x4bfad2, .43);
    for (int q : new int[] {-1, 1}) {
      for (int j = 0; j < 14; j++) {
        int u = x + q * between(29, 40), v = y - between(24, 54);
        rect(u, v, between(1, 3), between(1, 2), rng.nextBoolean() ? 0x1b5d64 : 0x206e69);
      }
    }
  }

  void reefGlow(int x, int y, int width, int hue) {
    halo(x, y - 5, width * 2, 30, hue, .42);
    for (int j = 0; j < width; j++) {
      int u = x + between(-width, width), v = y + between(-9, 9);
      int r = between(2, 6);
      ellipse(u, v, r, r / 2, NIGHT, .71);
      ellipse(u, v - 2, r, r / 2, 0x125168, .83);
      if (j % 3 == 0) {
        ellipse(u, v - 4, r - 1, 2, mix(hue, NIGHT, .28), .89);
        ellipse(u, v - 4, r - 2, 1, mix(hue, NIGHT, .51), 1);
      }
    }
    for (int j = 0; j < width / 9 + 1; j++) {
      int u = x + between(-width, width), v = y + between(-7, 6);
      fan(u, v, 1, mix(hue, 0x037983, .28));
    }
    for (int j = 0; j < width * 2; j++) {
      int u = x + between(-width - 10, width + 10), v = y + between(-24, 11);
      int r = between(1, 2);
      rect(u, v, r, r, mix(hue, 0xb4ffe8, rng.nextDouble() * .7));
      halo(u, v, 4, 4, hue, .34);
      if (j % 6 == 0) {
        halo(u, v, 11, 11, hue, .38);
        dot(u, v, 0xd4f8fb);
      }
    }
  }

  void harbour(int x, int y, int count) {
    for (int j = 0; j < count; j++) {
      int u = x + j * 18, v = y + j * 7;
      halo(u + 4, v + 5, 35, 22, NIGHT, .72);
      for (int d = -1; d <= 1; d++) {
        if (rng.nextDouble() < .18) continue;
        course(u - d * 7, v + d * 8, between(5, 9), between(4, 6), 0x285869);
      }
    }
  }

  void lagoon() {
    // Stone causeway disappearing into the open lagoon.
    for (int j = 0; j < 12; j++) {
      for (int k = -2; k <= 2; k++) {
        int u = -175 + j * 6 + k * 10, v = 6 + j * 5 - k * 2;
        if (j > 3 && rng.nextDouble() < (j - 2) * .09) continue;
        polygon(0x0f3d58, u - 2, v, u + 5, v - 2, u + 9, v + 1, u + 1, v + 4);
        line(u - 2, v, u + 5, v - 2, 0x32787d);
        line(u + 1, v + 4, u + 8, v + 1, 0x051735);
      }
    }
    harbour(-246, -24, 6);
    arch(-170, 18);
    for (int u = -225; u < -125; u += 8) {
      int v = between(21, 47);
      ellipse(u, v, 5, 3, 0x07254c, .62);
      ellipse(u - 1, v - 1, 4, 2, 0x347a80, .78);
    }
    reefGlow(-207, 21, 21, 0x19e4b9);
    reefGlow(-128, 31, 18, 0x54cfda);
    // The crumbled colonnade is seen through a bank of bioluminescent plankton.
    for (int i = 0; i < 48; i++) {
      int u = 121 + (int) (hash(i, 4) * 125);
      int v = 36 + (u - 120) / 3 + (int) round(29 * hash(i, 9));
      ellipse(u + 1, v + 1, 4, 2, NIGHT, .54);
      line(u - 2, v, u + 1, v - 1, 0x328185);
    }
    harbour(128, 40, 8);
    pier(144, 54, 28, true);
    pier(189, 74, 55, false);
    pier(230, 89, 21, true);
    reefGlow(154, 68, 24, 0x35e8af);
    reefGlow(225, 93, 17, 0x4dabef);
    for (int k = 0; k < 3; k++) {
      int a = 226 + k * 20, b = 128 + k * 7;
      halo(a, b + 6, 28, 14, NIGHT, .73);
      course(a, b, 8, 5, 0x2c596b);
      course(a + 4, b - 4, 6, 5, 0x326679);
    }
    reefGlow(192, -70, 22, 0x2bdfbc);
    pier(209, -76, 24, true);
    reefGlow(-65, 119, 21, 0x0ed7cb);
    for (int k = 0; k < 11; k++) {
      int u = -117 + k * 6, v = 92 + k * 2;
      int r = k % 9 == 0 ? 11 : 7;
      halo(u - 2, v + 8, 13, 13, NIGHT, .52);
      ellipse(u, v + 2, r, r + 2, NIGHT, .78);
      ellipse(u, v, r, r + 1, 0x1f4868, .92);
      line(u - 1, v - r - 1, u + 1, v - r, 0x5c9e9f);
      line(u - 2, v - r + 2, u + 1, v - r + 2, 0x427e93);
    }
    fan(-69, 111, 1, 0x23b391);
    reefGlow(-258, -102, 22, 0x56a9df);
    pier(-284, 96, 39, true);
    reefGlow(-278, 113, 16, 0x47ceab);
    for (int i = 0; i < 50; i++) {
      int a = between(-512, 511), b = between(-512, 511);
      if (abs(a) < 385 && abs(b) < 239) continue;
      if (i % 5 == 0) harbour(a - 31, b - 14, 5);
      if (i % 3 == 0) pier(a, b, between(18, 44), true);
      reefGlow(a + 18, b + 16, between(12, 27), i % 2 == 0 ? 0x24ddb0 : 0x478fda);
    }
  }

  void moonlight() {
    for (int k = 0; k < 14; k++) {
      double c = TAU * k / 14;
      int x = (int) round(207 * cos(c)), y = (int) round(117 * sin(c));
      for (int t = 0; t < 19; t++) {
        int u = x + between(-29, 29), v = y + between(-15, 15);
        int hue = 0x61f4cb;
        halo(u, v, 4, 4, hue, .105);
        tint(u, v, hue, between(6, 19) * .03);
      }
    }
    halo(62, -92, 101, 200, 0x739de8, .25);
    halo(61, -110, 38, 204, 0x76bede, .14);
    for (int[] point :
        new int[][] {
          {-252, 22}, {-104, -87}, {23, 91}, {134, -39}, {292, -70}, {-49, -99}, {3, -38}
        }) {
      int x = point[0], y = point[1];
      halo(x, y, 15, 11, 0x8cb6fc, .23);
      for (int a = -3; a <= 3; a++) {
        tint(x + a, y, 0xa4cbff, .56 * (1 - abs(a) * .3));
        tint(x, y + a, 0xa4cbff, .40 * (1 - abs(a) * .3));
      }
    }
    for (int j = 0; j < 484; j++) {
      int v = between(-202, 72);
      double scale = mask(1 - abs(v + 118) / 204.);
      int u =
          62
              + (int)
                  round(
                      rng.nextGaussian() * (13 + 28 * (1 - scale))
                          + 7 * sin(v * .13)
                          + 5 * cos(v * .04));
      int width = between(2, 12);
      double power = scale * (.08 + rng.nextDouble() * .35);
      for (int k = -width; k < width; k++)
        tint(u + k, v, 0xa8dffa, power * (1 - square(k / (double) width)));
    }
  }

  void chart() {
    if (stage == 3) {
      lagoon();
      return;
    }
    // Co-ordinates ±315, ±177 are the default landscape view, centred on the tile seam.
    if (stage == 0) {
      mound(-212, -72, 46);
      mound(-166, -40, 26);
      mound(174, 83, 36);
      mound(222, 108, 22);
      mound(222, -103, 27);
      mound(-108, 138, 19);
      wisps(-126, -74, 19);
      wisps(-125, 104, 16);
      wisps(119, 79, 19);
      wisps(139, -103, 23);
      wisps(-282, 28, 15);
      wisps(264, 8, 22);
      shells(191, 34);
      shells(-166, 96);
      shells(97, -119);
      fan(-211, -69, 2, 0xff866c);
      kelp(-230, -61, 23);
      fan(203, 102, 1, 0xeda769);
      kelp(162, 93, 22);
    } else if (stage == 1) {
      mound(-224, 58, 39);
      mound(169, -86, 46);
      mound(218, -47, 20);
      mound(95, 127, 29);
      ruin(-144, -46, -.58);
      anchor(-125, 8);
      fan(148, -84, 2, 0xb88f76);
      kelp(-228, 63, 23);
      wisps(-216, -14, 18);
      wisps(132, 73, 23);
      wisps(243, -21, 17);
      wisps(-120, 130, 21);
      shells(88, -97);
      shells(162, 98);
    } else {
      basalt(-224, 45, 3);
      basalt(-177, 6, 2);
      basalt(-139, -20, 1);
      basalt(136, 94, 2);
      basalt(184, 72, 3);
      basalt(220, 23, 1);
      basalt(112, -130, 2);
      basalt(158, -132, 1);
      fissure(128, 130, 98);
      fissure(-247, 86, 92);
      vents(-143, -9);
      vents(195, 90);
      vents(107, -116);
    }
    for (int j = 0; j < 36; j++) {
      int x = between(-512, 511), y = between(-512, 511);
      if (abs(x) < 437 && abs(y) < 255) continue;
      if (stage == 2) basalt(x, y, between(1, 3));
      else {
        mound(x, y, between(13, 40));
        if (stage == 1 && abs(y) > 270 && j % 10 == 0) ruin(x + 68, y, rng.nextDouble() * TAU);
      }
    }
  }

  // Outer shoals are charted in signed tile coordinates. The central lanes stay open.
  void shape(int x, int y, int color, int... points) {
    for (int i = 0; i < points.length; i += 2) {
      points[i] += x;
      points[i + 1] += y;
    }
    polygon(color, points);
  }

  // Ripples and bits of gravel follow the local slope of a sandbank.
  void shoal(int x, int y, int w, int h) {
    halo(x, y, w * 2, h * 2, palette[7], .31);
    for (int j = 0; j < w * 2; j++) {
      double a = TAU * rng.nextDouble(), r = sqrt(rng.nextDouble());
      int u = x + (int) round(w * r * cos(a)), v = y + (int) round(h * r * sin(a));
      int n = between(1, 7);
      for (int i = 0; i < n; i++) {
        int b = v + (int) round(2 * sin((i + u) * .1) - .17 * i);
        tint(u + i, b, palette[1], .14);
        tint(u + i, b - 1, palette[8], .33);
      }
    }
  }

  // A chambered shell weathering out of the bank. Logarithmic whorls carry radial ribs.
  void ammonite(int x, int y) {
    shoal(x, y, 103, 48);
    int dark = 0x345464, rim = 0xf4d8a1;
    halo(x + 8, y + 9, 74, 53, 0x034c70, .75);
    ellipse(x + 2, y + 5, 33, 29, dark, .56);
    for (int j = -43; j <= 42; j++)
      for (int i = -46; i <= 55; i++) {
        double u = i - j * .18, v = j * 1.2;
        double angle = atan2(v, u);
        if (angle > 0) angle -= TAU;
        double r = hypot(u, v);
        double outer = 54 * exp(.158 * angle);
        if (r > outer) continue;
        double z = log(max(.3, r) / outer) / (.158 * TAU);
        double depth = fract(z), curvature = sin(depth * PI);
        double rib = fract(5.5 * (angle + floor(z) * TAU - .27 * curvature));
        double relief = .45 * curvature + .24 * sin(PI * rib) + .11 - .13 * sin(angle);
        if (rib < .10) relief -= .23;
        if (depth > .95) relief += .34;
        if (r < 2.8) relief = .07;
        int c = mix(dark, 0xc98e69, relief * 1.8);
        dot(x + i, y + j, mix(c, rim, (relief - .42) * 2.1));
      }
    for (int a = 20; a < 54; a++) {
      int d = (int) round(8 * sqrt(max(0, 1 - square((a - 37) / 17.))));
      line(x + a, y - 1, x + a, y + d, 0x956756);
      if (d > 3) line(x + a, y, x + a, y + d - 3, dark);
      dot(x + a, y + d, rim);
    }
    mound(x - 32, y + 19, 18);
    fan(x + 37, y + 15, 1, 0xf67a66);
    wisps(x + 13, y + 21, 18);
  }

  void clam(int x, int y, int r) {
    int edge = 0xf9cb9d, base = 0x734865;
    halo(x + 6, y + 7, 2 * r, r, 0x013c63, .84);
    for (int a = -r; a <= r; a++) {
      double t = asin(a / (r + .1));
      int h = (int) round(r * (.84 + .07 * cos(t * 17)) * cos(t));
      for (int b = 0; b < h; b++) {
        double arc = atan2(a, b + r * .18);
        double ridge = .5 + .5 * cos(arc * 21);
        double k = b / (double) r + .40 * ridge;
        int c = mix(base, 0xc36b81, k);
        dot(x + a, y - b, b >= h - 2 ? edge : mix(c, edge, k - .37));
      }
    }
    ellipse(x, y, r, r / 3, edge, 1);
    ellipse(x, y, r - 2, r / 3 - 1, 0x5e405e, 1);
    int p = r / 4;
    ellipse(x, y - p, p, p, 0x67b7bf, 1);
    ellipse(x - 1, y - p - 1, p - 1, p - 1, 0xc4e2d4, 1);
    ellipse(x - p / 3, y - p - p / 3, p / 3, p / 3, 0xfff3d0, 1);
    for (int a = -r; a <= r; a++) {
      double t = asin(a / (r + .1));
      int h = (int) round(r * cos(t) * .35);
      int c = mix(base, 0xdb8983, .55 + .35 * cos(t * 19));
      line(x + a, y + h, x + a, y + h * 2, c);
      dot(x + a, y + h, edge);
    }
  }

  void blueHole(int x, int y, int r) {
    // An irregular lip over a dark cenote, with plate corals rooted on the ledges.
    for (int j = -r; j <= r; j++)
      for (int i = -2 * r; i <= 2 * r; i++) {
        double u = x + i, v = y + j;
        double d = hypot(i, 1.65 * j) / r + .18 * noise(u, v, 23) + .09 * noise(u, v, 56);
        if (d > 1.44) continue;
        double k = .86 * mask((1.44 - d) * 2.5);
        int c =
            d < .57
                ? 0x083766
                : d < .67 ? 0x07567a : d < .74 ? 0x147c91 : d < .82 ? 0x65bba0 : 0x9bd3a5;
        tint(x + i, y + j, c, k);
      }
    for (int a = -13; a < 13; a++) {
      double t = a * PI / 13;
      if (cos(3 * t) > .8) continue;
      int u = x + (int) round(cos(t) * r * .91), v = y + (int) round(sin(t) * r * .55);
      stone(u, v, between(5, 12));
      if (a % 5 == 0) fan(u, v, 1, 0xfb8866);
      if (a % 3 == 1) shelf(u, v, 7, 0xe79694);
      if (a % 4 == 0) kelp(u, v, between(11, 26));
    }
  }

  void sponge(int x, int y) {
    for (int k = -2; k <= 2; k++) {
      int u = x + k * 5, h = between(6, 17), r = between(2, 4);
      for (int d = 0; d < h; d++) {
        int v = u + k * d / 5;
        rect(v - r, y - d, 2 * r + 1, 1, 0xbc7254);
        rect(v - r + 1, y - d, r, 1, 0xe3a85c);
        dot(v + r, y - d, 0x714461);
        if (d % 4 == 1) dot(v - r + 1, y - d, 0xffcf72);
      }
      int v = u + k * (h - 1) / 5;
      ellipse(v, y - h, r, 2, 0xffd285, 1);
      ellipse(v, y - h, r - 1, 1, 0x733d4a, 1);
    }
  }

  void coralGardens() {
    ammonite(-12, -391);
    shells(78, -360);
    blueHole(373, -76, 62);
    blueHole(214, 312, 71);
    shoal(-258, 235, 96, 42);
    mound(-282, 252, 29);
    clam(-244, 235, 29);
    clam(-195, 248, 16);
    wisps(-207, 258, 24);
    shells(-266, 201);
    fan(-271, 251, 2, 0xea6f78);
    for (int[] a :
        new int[][] {
          {-395, 22},
          {-327, -205},
          {138, -295},
          {350, 167},
          {-141, 366},
          {-395, 420},
          {298, -279},
          {-27, 471}
        }) {
      int x = a[0], y = a[1];
      shoal(x, y, 70, 35);
      double slope = rng.nextDouble() - .5;
      int count = between(4, 7);
      for (int k = 0; k < count; k++) {
        int dx = k * 16 - 42 + between(-5, 6);
        int u = x + dx, v = y + between(-13, 13) + (int) round(slope * dx);
        wisps(u, v, between(9, 16));
        if (k % 2 == 0) kelp(u, v, between(18, 29));
        if (k % 3 == 1) shelf(u, v + 3, 9, 0xee856d);
        if (k == 2 && (x < 0 || y > 0)) sponge(u, v + 6);
      }
      shells(x + 24, y + 28);
    }
    for (int[] a :
        new int[][] {
          {-127, -226},
          {72, -210},
          {-422, 129},
          {424, 34},
          {28, 371},
          {315, 434},
          {-45, 222},
          {275, -370}
        }) {
      mound(a[0], a[1], between(16, 33));
      if (a[0] == -422 || a[0] == 275) clam(a[0] + 31, a[1] + 10, 13);
      else if (rng.nextBoolean()) sponge(a[0] - 19, a[1] + 9);
      else fan(a[0] + 12, a[1] + 8, 2, 0xf3997a);
    }
  }

  // The remains of the convoy. Timber darkens at the lower edge of each plank.
  static final int TAR = 0x241f39, TEAK = 0x895545, TRIM = 0xe3ae6b;

  void timber(int x, int y, int u, int v, int w) {
    for (int i = w; i >= 0; i--) line(x, y + i, u, v + i, i == w ? TAR : i == 0 ? TRIM : TEAK);
  }

  void cargo(int x, int y, boolean crate) {
    ellipse(x + 4, y + 2, 13, 4, TAR, .48);
    if (crate) {
      rect(x - 8, y - 14, 16, 14, TAR);
      for (int i = -7; i < 7; i += 3) rect(x + i, y - 13, 2, 12, TEAK);
      shape(x, y, 0xb6875b, -8, -14, -4, -18, 12, -18, 8, -14);
      shape(x, y, 0x553744, 8, -14, 12, -18, 12, -4, 8, 0);
      for (int sign : new int[] {-1, 1}) line(x + 7 * sign, y - 13, x - 7 * sign, y - 2, TRIM);
      rect(x - 8, y - 14, 16, 1, TRIM);
    } else {
      for (int j = 0; j < 14; j++) {
        int r = j < 3 || j > 10 ? 6 : 7;
        ellipse(x, y - j, r, 3, j == 2 || j == 10 ? 0x29344b : TEAK, 1);
        dot(x - r + 1, y - j, TRIM);
      }
      ellipse(x, y - 13, 6, 3, TRIM, 1);
      ellipse(x, y - 13, 5, 2, 0x9c6848, 1);
      dot(x - 1, y - 13, TAR);
    }
    // The lower edges of the freight are already covered in silt.
    for (int j = -11; j <= 11; j++) {
      int h = (int) round(3 + 3 * cos(j * .3 + sin(y)));
      for (int i = 0; i < h; i++) tint(x + j, y - i, palette[3], .56 - .07 * i);
      if (j % 3 == 0) tint(x + j, y - h, palette[6], .64);
    }
  }

  void quay(int x, int y, int length) {
    int step = 6;
    halo(x + length * 3, y + length + 6, 4 * length + 24, 36, TAR, .66);
    for (int k : new int[] {-1, 1})
      timber(x + k * 11, y - k * 9, x + length * step + k * 11, y + length * 2 - k * 9, 4);
    for (int i = 0; i < length; i++) {
      int u = x + i * step, v = y + i * 2;
      if (i % 8 != 6 && i != length - 2) {
        int h = i % 7 == 0 ? between(1, 9) : 11;
        for (int b = 8; b >= 0; b--)
          line(
              u - h + b,
              v + h,
              u + 11 + b,
              v - 12,
              b == 0 ? TRIM : b == 8 ? TAR : mix(TEAK, TRIM, .19));
      }
      if (i % 5 == 0) {
        for (int side : new int[] {-1, 1}) {
          int a = u + side * 13, b = v - side * 11;
          int r = between(6, 13);
          for (int d = 0; d < r; d++)
            ellipse(a, b - d, 4, 2, d == r - 1 ? TRIM : d == r - 4 ? TAR : 0x623f46, 1);
          ellipse(a, b - r + 1, 2, 1, TEAK, 1);
        }
      }
    }
    for (int k = 0; k < 6; k++) {
      int i = between(-1, length);
      int u = x + i * step + between(-8, 7), v = y + i * 2 + between(16, 43);
      if (k % 3 == 2) kelp(u, v, 15);
      else cargo(u, v, k % 2 == 0);
    }
    fan(x + 9, y + 19, 1, 0xd0a184);
  }

  void stern(int x, int y) {
    // Five gallery windows, an ornate taffrail and the snapped mizzen.
    shoal(x, y, 103, 49);
    halo(x + 5, y + 8, 99, 43, TAR, .74);
    int[] silt = pixels.clone();
    timber(x - 54, y - 9, x + 62, y - 47, 4);
    timber(x + 16, y - 22, x + 45, y - 88, 7);
    line(x - 43, y - 31, x + 45, y - 88, 0x3e2d41);
    line(x + 81, y - 17, x + 45, y - 88, 0x755351);
    timber(x + 14, y - 75, x + 69, y - 62, 2);
    shape(x, y, TAR, -47, -52, 46, -52, 27, 0, -29, 0);
    for (int i = 0; i < 12; i++) {
      int a = 28 + 3 * i / 2, b = y - 4 * i;
      int c = i % 3 == 0 ? 0x613745 : TEAK;
      rect(x - a, b, 2 * a, 3, c);
      if (i % 4 == 0) rect(x - a, b, 2 * a, 1, TRIM);
    }
    for (int i = -2; i <= 2; i++) {
      int a = x + i * 15, b = y - 41 + abs(i) * 2;
      rect(a - 6, b - 2, 13, 15, TRIM);
      rect(a - 5, b - 1, 11, 13, TAR);
      if (i != 1) {
        rect(a, b, 1, 12, 0x8e714e);
        rect(a - 5, b + 5, 11, 1, 0x996f5e);
      }
      rect(a - 8, b + 14, 16, 2, 0xd09355);
      rect(a - 6, b + 16, 1, 5, TAR);
      rect(a - 5, b + 16, 1, 5, TRIM);
    }
    for (int sign : new int[] {-1, 1}) {
      for (int k = 0; k < 5; k++) {
        timber(x, y - 56 + k * 3, x + 50 * sign, y - 48 + k * 3, 2);
        line(x + sign * (46 - k), y - 45, x + sign * (29 - k), y, k == 1 ? TRIM : 0x4d343f);
      }
      for (int i = 0; i < 5; i++) {
        int u = x + sign * (24 - i * 5), v = y - 54 - i * 2;
        ellipse(u, v, 6, 4, TEAK, 1);
        ellipse(u, v - 1, 5, 4, 0xda9663, 1);
        ellipse(u, v, 3, 2, TAR, 1);
      }
    }
    ellipse(x, y - 62, 10, 9, TAR, 1);
    ellipse(x, y - 62, 9, 8, TRIM, 1);
    ellipse(x, y - 62, 7, 6, 0x943f43, 1);
    shape(x, y, TRIM, -4, -61, 0, -67, 4, -61, 0, -57);
    for (int i = 0; i < 3; i++) timber(x + 2, y - 18 + i * 3, x + 51, y + 2 + i * 2, 2);
    // The stern lists to starboard. Shift painted pixels in place, leaving the bank untouched.
    for (int a = -61; a <= 84; a++) {
      int c = (int) round(.16 * a);
      if (c == 0) continue;
      for (int b = 0; b < 108; b++) {
        int v = y + (c > 0 ? 10 - b : b - 97), src = index(x + a, v);
        if (pixels[src] == silt[src]) continue;
        dot(x + a, v + c, pixels[src]);
        pixels[src] = silt[src];
      }
    }
    mound(x - 33, y + 1, 21);
    kelp(x + 21, y, 16);
    cargo(x + 52, y + 13, true);
    anchor(x - 8, y + 12);
  }

  void fallenSail(int x, int y) {
    halo(x, y, 96, 68, TAR, .74);
    for (int i = 0; i < 72; i++) {
      int a = x - 38 + i, b = y - 34 + i / 4;
      int h = 47 - i / 5 - (i % 22 < 3 ? between(8, 19) : between(0, 5));
      if (i == 21 || i == 45) continue;
      int c = mix(i / 11 % 2 == 0 ? 0xb34845 : 0xefbb8a, TAR, .2 + .23 * sin(i * .32));
      line(a, b, a - 21, b + h, c);
      line(a, b + 1, a - 21, b + h + 1, c);
    }
    timber(x - 25, y + 37, x + 18, y - 61, 7);
    timber(x - 53, y - 39, x + 53, y - 12, 4);
    line(x + 16, y - 59, x - 65, y + 8, 0xa2715f);
    line(x + 16, y - 59, x + 42, y + 27, 0xb07e68);
    timber(x - 55, y + 14, x + 16, y + 26, 2);
    cargo(x + 33, y + 30, false);
    wisps(x - 32, y + 30, 21);
  }

  void lostConvoy() {
    stern(390, 23);
    fallenSail(-404, 65);
    quay(-229, -337, 23);
    quay(119, 234, 16);
    quay(221, 269, 8);
    anchor(-141, -255);
    anchor(251, 323);
    ruin(264, -250, .72);
    ruin(-152, 330, 2.15);
    for (int[] a :
        new int[][] {
          {-416, -115},
          {-311, 232},
          {57, -434},
          {341, 394},
          {-77, -243},
          {-409, -373},
          {114, -266},
          {-76, 220},
          {199, -397},
          {-338, -213},
          {423, -240}
        }) {
      int x = a[0], y = a[1];
      if (y > 0 || x > 0) mound(x, y, between(12, 27));
      else wisps(x, y, 22);
      for (int i = 0; i < 5; i++) {
        int u = x + between(-42, 46), v = y + between(8, 31);
        if (i % 2 == 0) timber(u, v, u + between(7, 34), v + between(-17, 17), between(1, 3));
        else if ((x + i) % 3 != 0) cargo(u, v, i == 1);
        else kelp(u, v, 14);
      }
    }
    shells(-413, 235);
    fan(242, -228, 1, 0xe28d85);
    wisps(-139, 343, 23);
    wisps(335, 149, 28);
    wisps(-345, -202, 18);
    wisps(376, 75, 18);
    mound(9, 387, 19);
    mound(-406, 106, 24);
    anchor(381, -321);
    anchor(-272, 251);
    kelp(351, 26, 22);
    kelp(158, 280, 18);
    for (int i = 0; i < 4; i++) wisps(-181 + 31 * i, -286 + between(-15, 15), 12);
  }

  // A fork of the fault. Cool light grazes the stepped inner walls of the rift.
  void rift(int x, int y, int length, double slope) {
    int oldY = y;
    for (int a = 0; a < length; a++) {
      double size = sin(a * PI / length);
      int u = x + a, v = y + (int) round(noise(u, y, 13) * 31 + noise(y, u, 44) * 11 + slope * a);
      int w = (int) round((29 + 9 * sin(u * .12)) * size) + 1;
      for (int j = -w; j <= w; j++) {
        double f = abs(j / (double) w) + .19 * noise(u, v + j, 84);
        int c = f < .51 ? 0x010c25 : f < .69 ? 0x083146 : f < .83 ? 0x104661 : 0x348999;
        if (f <= .31) c = mix(0x07717b, 0x021131, f * 3);
        tint(u, v + j, c, .95 * min(1, 4 * size));
      }
      if (a % 7 == 0) {
        int k = rng.nextBoolean() ? 1 : -1;
        column(u, v + w * k, between(4, 9), between(4, 12));
      }
      int mid = v + between(-1, 1);
      if (a > 0) line(u - 1, oldY, u, mid, mix(0x106473, 0x5ed4cb, size));
      if (a % 23 == 12) {
        int k = rng.nextBoolean() ? 1 : -1;
        for (int t = 0; t < 13; t++)
          tint(u - t, v + k * t + (int) round(1.5 * sin(t * .66)), 0x54cfbe, .84 - t * .06);
      }
      oldY = mid;
    }
  }

  void geode(int x, int y, int hue, int h) {
    halo(x, y - h / 2, h + 22, h + 18, hue, .42);
    halo(x + 13, y + 3, h + 9, 18, NIGHT, .77);
    for (int s : new int[] {-1, 1, 0, -2, 2}) {
      int k = s == 0 ? h : between(h / 3, h * 3 / 4);
      int dx = k * s / 4 + between(-6, 6), a = x + s * 11, b = y + 3 * abs(s);
      int r = between(5, 9), u = a + dx, v = b - k;
      shape(a, b, 0x142552, -r, 0, dx - r, 8 - k, dx, -k, dx + r, 8 - k, r, 0, 0, 3);
      shape(a, b, mix(hue, NIGHT, .46), -r, 0, dx - r, 8 - k, dx, 11 - k, 0, 3);
      shape(a, b, mix(hue, NIGHT, .18), r, 0, dx + r, 8 - k, dx, 11 - k, 0, 3);
      shape(a, b, hue, dx - r, 8 - k, dx, -k, dx, 11 - k);
      shape(a, b, mix(hue, 0xaccbe7, .45), dx + r, 8 - k, dx, -k, dx, 11 - k);
      line(u, v, u - r, v + 8, 0xb1e7ee);
      line(u, v + 9, a, b + 1, mix(hue, 0xe1ffea, .29));
      line(u + r, v + 8, a + r, b, hue);
      halo(u, v + 6, 19, 20, hue, .39);
    }
    vents(x + 3, y + 6);
  }

  void bone(int x, int y, int u, int v) {
    ellipse(x + 1, y + 3, 3, 2, NIGHT, .55);
    line(x, y + 2, u, v + 2, NIGHT);
    line(x, y + 1, u, v + 1, 0x658292);
    line(x, y, u, v, 0xc9d5bd);
    dot(x, y - 1, 0xb2d2c6);
  }

  // Whale fall. Project the ribs around a curved spine, then scatter pieces of the jaw.
  void whale(int x, int y) {
    halo(x + 37, y + 5, 181, 79, 0x072141, .78);
    for (int i = 0; i <= 132; i += 6) {
      if (i == 84 || i == 108) continue;
      int a = x + i, b = y + (int) round(-11 * sin(i * .052) + .06 * i);
      int r = (int) (22 + 10 * sin(i * .077));
      if (i < 66)
        for (int sign : new int[] {-1, 1}) {
          if (i == 30 && sign == 1) continue;
          int p = a, q = b;
          for (int j = 1; j <= 6; j++) {
            double t = j * PI / 11;
            int u = a + (int) round(12 * (1 - cos(t * 1.48)));
            int v = b + (int) round((r - 2) * sign * sin(t));
            bone(p, q, u, v);
            p = u;
            q = v;
          }
        }
      int w = 4 - i / 45;
      ellipse(a, b + 1, 4, w + 2, NIGHT, .76);
      ellipse(a, b, 4, w + 1, 0x486779, 1);
      rect(a - 2, b - w, 4, w * 2, 0x99b9b6);
      rect(a - 2, b - w, 1, w * 2, 0xd0cfb3);
      dot(a + 1, b, 0x305671);
    }
    int dark = 0x25445b;
    for (int s : new int[] {-1, 1}) {
      shape(x, y, 0x677f8c, -64, 4 * s, -29, 16 * s, -17, 19 * s, -3, 15 * s, 2, 5 * s, -12, 0);
      shape(x, y, 0x9cb6ae, -64, 4 * s, -27, 10 * s, -15, 15 * s, -6, 12 * s, -4, 0, -24, 4 * s);
      bone(x - 58, y + 7 * s, x - 28, y + 19 * s);
      bone(x - 28, y + 19 * s, x - 11, y + 23 * s);
      bone(x - 63, y + 4 * s, x - 16, y + 10 * s);
      ellipse(x - 12, y + 9 * s, 6, 4, dark, .96);
      ellipse(x - 13, y + 10 * s, 4, 2, 0x0d2641, .93);
      bone(x + 15, y + 17 * s, x + 24, y + 32 * s);
      bone(x + 24, y + 32 * s, x + 37, y + 39 * s);
      for (int i = 0; i < 4; i++)
        bone(x + 36, y + (36 + i * 2) * s, x + between(48, 62), y + (38 + i * 3) * s);
    }
    shape(x, y, 0x879b9b, -63, -4, -21, -6, -8, 0, -20, 6, -64, 4);
    line(x - 60, y, x - 21, y - 1, 0xc3cec0);
    vents(x - 22, y + 20);
    vents(x + 97, y + 28);
  }

  void abyss() {
    rift(-467, 51, 131, -.52);
    rift(-234, -202, 224, -.36);
    rift(76, -386, 197, .61);
    rift(-433, 271, 143, .48);
    rift(42, 453, 334, -.44);
    whale(-53, 241);
    for (int j = 0; j < 75; j++) {
      int u = between(-132, 86), v = between(216, 273);
      if (abs(v - 241) < 18 && u < 34) continue;
      tint(u, v + 1, NIGHT, .8);
      tint(u, v, 0x6a969d, .58);
      if (j % 7 == 0) bone(u, v, u + between(2, 9), v + between(-4, 5));
    }
    for (int[] p :
        new int[][] {
          {382, -141, 59},
          {-333, 242, 42},
          {44, -245, 36},
          {-106, 399, 49},
          {-417, -254, 38},
          {243, 287, 28}
        }) {
      int x = p[0], y = p[1];
      basalt(x - 19, y, 1);
      geode(x, y, (x > 100 || x < -320) ? 0x4fc7e8 : 0x8882ed, p[2]);
    }
    for (int[] p :
        new int[][] {
          {-354, -129},
          {241, -207},
          {385, 72},
          {333, 203},
          {121, -390},
          {-189, 220},
          {-29, -414},
          {-483, 172}
        }) {
      int x = p[0], y = p[1];
      halo(x, y, 74, 43, 0x32b5c2, .27);
      for (int j = 0; j < 12; j++) {
        int u = x + between(-33, 33), v = y + between(-14, 14);
        column(u, v, between(4, 8), between(3, 10));
      }
      vents(x, y);
    }
  }

  void obelisk(int x, int y, int h) {
    halo(x + 8, y + 2, 36, 14, NIGHT, .85);
    course(x, y - 3, 16, 6, 0x234864);
    course(x, y - 8, 13, 6, JADE);
    shape(x, y, NIGHT, -10, -8, -7, 10 - h, 0, -h, 8, 10 - h, 10, -8);
    shape(x, y, 0x28717c, -9, -8, -6, 11 - h, 2, 12 - h, 3, -8);
    shape(x, y, 0x1f446a, 3, -8, 2, 12 - h, 8, 10 - h, 9, -8);
    shape(x, y, 0x7bdfbc, -6, 11 - h, 0, -h, 2, 12 - h);
    shape(x, y, 0x428b99, 8, 10 - h, 0, -h, 2, 12 - h);
    line(x - 9, y - 8, x - 6, y + 10 - h, TURQUOISE);
    line(x + 3, y - 8, x + 2, y + 12 - h, 0x497893);
    for (int a = 15; a < h - 15; a += 6) {
      rect(x - 4, y - a, 4, 1, 0x104362);
      rect(x - 3, y - a - 2, between(1, 3), 1, 0x4ac6ad);
    }
    halo(x, y - h + 6, 27, 28, 0x2dedc2, .29);
  }

  void sanctuary(int x, int y) {
    halo(x + 15, y - 23, 143, 89, NIGHT, .76);
    for (int j = 4; j >= 0; j--) course(x - j * 3, y + j * 5, 83 + 4 * j, 6, 0x285978);
    // Recess the cella behind broken columns and a fluted lintel.
    rect(x - 66, y - 62, 137, 61, NIGHT);
    for (int j = 0; j < 7; j++) {
      for (int i = -3; i <= 3; i++) {
        int u = x + i * 18 + (j % 2) * 8;
        int c = mix(0x0d2652, 0x125372, .6 * rng.nextDouble());
        rect(u - 8, y - 60 + j * 8, 17, 7, c);
        rect(u - 8, y - 60 + j * 8, 17, 1, mix(c, JADE, .24));
      }
    }
    rect(x - 17, y - 40, 34, 40, 0x030e33);
    rect(x - 20, y - 44, 40, 4, 0x326078);
    for (int i : new int[] {-2, -1, 1, 2}) {
      int k = i / abs(i);
      pier(x + 22 * k + (i - k) * 43, y - 4, i == 2 ? 22 : 48, i == 2);
      if (abs(i) == 1) halo(x + 13 * i, y - 17, 13, 32, 0x38d29a, .21);
    }
    for (int j = 0; j < 6; j++) {
      int u = x + between(46, 78), v = y - 61;
      int length = between(6, 17);
      for (int i = 0; i < length; i++)
        rect(u + (int) round(sin(i * .4)), v + i, 2, 1, mix(0x0c4860, 0x4fb8a3, i * .053));
    }
    for (int q = -2; q <= 2; q++) {
      course(x + 33 * q, y - 65, 17, 6, 0x275173);
      for (int k = -2; k <= 2; k++) rect(x + q * 33 + k * 6, y - 64, 3, 3, 0x5c969d);
      course(x + 34 * q, y - 70, 17, 5, 0x34566d);
    }
    shape(x, y, 0x32647d, -85, -69, 0, -103, 85, -69);
    shape(x, y, 0x102e58, -66, -72, 0, -96, 66, -72);
    for (int k : new int[] {-1, 1}) {
      line(x, y - 103, x + k * 85, y - 69, 0x7dbeac);
      line(x, y - 98, x + k * 78, y - 68, 0x62acb1);
      for (int j = 0; j < 4; j++) {
        int a = x + k * (16 + j * 9);
        shape(a, y, 0x468a91, 0, -75, k * 9, -82, k * 9, -76);
      }
    }
    ellipse(x, y - 82, 10, 10, JADE, 1);
    ellipse(x, y - 82, 8, 8, NIGHT, 1);
    shape(x, y, 0x70e8ca, -5, -82, 0, -89, 5, -82, 0, -75);
    halo(x, y - 82, 22, 19, 0x34e7c5, .46);
    for (int j = 0; j < 5; j++) {
      int a = x + 36 + between(-3, 3);
      line(a, y - 88, a + 3, y - 80, NIGHT);
      line(a + 3, y - 80, a - 1, y - 73, NIGHT);
      line(a - 1, y - 73, a + 5, y - 66, NIGHT);
    }
    harbour(x - 97, y + 4, 4);
    reefGlow(x - 63, y + 4, 19, 0x2ccea0);
    reefGlow(x + 62, y + 13, 18, 0x4998df);
  }

  void astrolabe(int x, int y) {
    // The compass rose is a floor mosaic seen through several metres of water.
    halo(x, y + 5, 129, 64, NIGHT, .83);
    for (int j = -41; j <= 41; j++)
      for (int i = -78; i <= 78; i++) {
        double r = hypot(i, j * 1.88), a = atan2(j * 1.88, i);
        if (r > 77) continue;
        double section = fract(a * 32 / TAU);
        int c = 0x143f60;
        if (r > 63) c = section < .065 ? NIGHT : section < .14 ? 0x418596 : 0x285675;
        else if (r > 51) c = section < .14 ? 0x49978f : 0x112d51;
        else if (r > 24) c = 0x18526a;
        if (abs(r - 49) < 1 || abs(r - 75) < 1.7 || abs(r - 23) < 1) c = TURQUOISE;
        if (cos(a * 4) > .87 && sin(a * 2) < -.25 && r > 53) continue;
        if (hash(i, j) < .12) c = mix(c, NIGHT, .47);
        dot(x + i, y + j, c);
      }
    for (int k = 0; k < 8; k++) {
      double a = TAU * k / 8;
      int n = k % 2 == 0 ? 47 : 30;
      int u = x + (int) round(cos(a) * n), v = y + (int) round(sin(a) * n * .54);
      for (int s : new int[] {-1, 1}) {
        int p = x + (int) round(9 * cos(a) - s * 7 * sin(a));
        int q = y + (int) round(5 * sin(a) + s * 4 * cos(a));
        polygon(s < 0 ? 0x359593 : 0x78baa6, x, y, u, v, p, q);
      }
    }
    ellipse(x, y, 9, 6, NIGHT, 1);
    ellipse(x, y, 7, 4, 0x238c8d, 1);
    ellipse(x, y, 3, 2, 0x7fe2c0, 1);
    halo(x, y, 37, 26, 0x27f0bd, .33);
    for (int i = 0; i < 10; i++) {
      int u = x + between(-54, -27), v = y + between(11, 33);
      ellipse(u, v, 4, 2, NIGHT, .44);
      rect(u - 2, v - 2, between(3, 5), 2, 0x30687b);
    }
    obelisk(x - 86, y - 5, 52);
    obelisk(x + 86, y - 6, 38);
    reefGlow(x + 47, y + 31, 24, 0x309dd8);
  }

  void drownedCity() {
    sanctuary(-85, -236);
    astrolabe(-118, 305);
    for (int k = 0; k < 8; k++) {
      int u = 387 + 2 * k, v = 28 - 7 * k, half = 61 - 6 * k;
      course(u, v, half, 8, mix(0x215172, JADE, k * .09));
      for (int i = 10 + k % 2 * 6; i < 2 * half; i += 14) rect(u - half + i, v + 1, 1, 6, 0x0c3657);
      rect(u - 10, v, 21, 7, 0x28658a);
      rect(u - 10, v + 2, 21, 1, 0x3a8292);
      rect(u - 10, v + 4, 21, 2, 0x194468);
    }
    obelisk(401, -27, 77);
    harbour(321, 31, 6);
    reefGlow(363, 52, 26, 0x22caa8);
    reefGlow(441, 24, 16, 0x548edb);
    harbour(-476, 101, 9);
    arch(-409, 118);
    reefGlow(-445, 125, 14, 0x369de9);
    reefGlow(-370, 117, 16, 0x34d7ac);
    for (int[] p :
        new int[][] {
          {-288, -228},
          {242, -221},
          {-356, 282},
          {132, 317},
          {321, 243},
          {53, -384},
          {-24, 422},
          {372, -275}
        }) {
      int x = p[0], y = p[1];
      harbour(x - 30, y - 12, between(3, 5));
      if (abs(x) < 300) obelisk(x, y, between(35, 54));
      else pier(x, y, 27, true);
      reefGlow(x + 13, y + 14, between(12, 19), y > 10 ? 0x479ae0 : 0x28dbad);
    }
  }

  static double fract(double x) {
    return x - floor(x);
  }

  static double hash(int x, int y) {
    int h = (x * 196613 + y * 93263) ^ 0x53f20c42;
    h = (h ^ (h >>> 16)) * 0x45d9f3b;
    h = (h ^ (h >>> 16)) * 0x45d9f3b;
    return (h & 0xffffff) / 16777215.;
  }

  // Distinct caustic ribbons refracted over the sand and plant sprites.
  double lace(double x, double y) {
    int n = 26;
    double u = x * n / N, v = y * n / N;
    int ix = (int) floor(u), iy = (int) floor(v);
    double d1 = 10, d2 = 10;
    for (int a = ix - 1; a <= ix + 1; a++)
      for (int b = iy - 1; b <= iy + 1; b++) {
        int i = Math.floorMod(a, n), j = Math.floorMod(b, n);
        double d =
            square(u - a - .13 - .74 * hash(i, j)) + square(v - b - .13 - .74 * hash(j, i + 64));
        if (d < d1) {
          d2 = d1;
          d1 = d;
        } else if (d < d2) d2 = d;
      }
    return max(0, 1 - (sqrt(d2) - sqrt(d1)) * 11);
  }

  void finish() {
    for (int y = 0; y < N; y++)
      for (int x = 0; x < N; x++) {
        int i = index(x, y);
        double depth = depths[i];
        double cover = stage == 0 ? .65 : stage == 1 ? .55 : stage == 3 ? .72 : .50;
        int c = mix(veil[i], pixels[i], cover * (.83 + .22 * depth));
        if (stage < 2) {
          double ray = sin(TAU * (x + 2 * y) / N + noise(x, y, 5)) * .5 + .5;
          double spark = sin(TAU * (4 * x + 7 * y) / N + .3 * noise(y, x, 11)) * .5 + .5;
          double light = .13 * pow(ray, 4) * pow(spark, 4) * mask(depth * 2 - .4);
          c = mix(c, stage == 0 ? 0xc5ffed : 0xffc27a, round(light * 32) / 32.);
        }
        double dx = x + noise(x, y, 12) * 51 + noise(y, x, 34) * 10;
        double dy = y + noise(y, x, 15) * 55 + noise(x, y, 29) * 9;
        double edge = lace(dx, dy) * mask(.66 + noise(x, y, 12) * 1.9);
        double k = edge * (.48 + noise(y, x, 9)) * (.095 + mask((depth - .3) * 2.2) * .27);
        k *= stage == 0 ? .91 : stage == 1 ? .69 : .43;
        pixels[i] = mix(c, stage == 0 ? 0xcbfff2 : 0xb5eaea, round(k * 32) / 32.);
      }
    // Broken surface reflections follow the wind rather than fixed rows of noise.
    for (int i = 0; i < 1480; i++) {
      int x = rng.nextInt(N), y = rng.nextInt(N);
      double f = abs(noise(x, y, 6)) * .47 + .02;
      int c = stage == 0 ? 0xceffec : stage == 1 ? 0xe2caaa : 0xa1cadd;
      int size = between(3, 14);
      for (int j = 0; j < size; j++) {
        int v = y - j / 7;
        tint(x + j, v, c, f);
        if (j > size / 3 && j < 2 * size / 3) tint(x + j, v + 1, c, f * .6);
      }
      if (i % 4 == 0) for (int j = 0; j < size / 3; j++) tint(x + j - 2, y + 4, c, f * .82);
    }
  }

  void offshore() {
    // Keep a separate random stream for the original surface glints and moonlight.
    int[] inshore = pixels.clone();
    Random surface = rng;
    rng = new Random(79341 + stage * 1397);
    switch (stage) {
      case 0 -> coralGardens();
      case 1 -> lostConvoy();
      case 2 -> abyss();
      case 3 -> drownedCity();
    }
    rng = surface;
    // Preserve the original framing exactly and fade in the new banks over 24 pixels.
    for (int v = -N / 2; v < N / 2; v++)
      for (int u = -N / 2; u < N / 2; u++) {
        int i = index(u, v);
        if (inshore[i] == pixels[i]) continue;
        double blend = mask(max(abs(u) - 315, abs(v) - 177) / 24.0);
        pixels[i] = mix(inshore[i], pixels[i], blend * (stage == 1 ? .81 : .96));
      }
  }

  void save(File dir) throws Exception {
    floorTile();
    chart();
    offshore();
    finish();
    if (stage == 3) moonlight();
    ImageIO.write(image, "png", new File(dir, "ocean" + stage + ".png"));
  }

  public static void main(String[] args) throws Exception {
    File out = new File(args.length == 0 ? "app/src/main/assets" : args[0]);
    if (args.length > 1) new Seabed(Integer.parseInt(args[1])).save(out);
    else for (int i = 0; i < OCEAN.length; i++) new Seabed(i).save(out);
  }
}
