import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Original panorama. Scenery is painted at the native pixel grid. No system fonts or rendering
 * hints.
 */
public final class Horizon {
  static final int W = 880, H = 360, SUN = 522, WATER = 217;
  static final Random rand = new Random(32471);
  static BufferedImage im;
  static Graphics2D g;

  static int between(int a, int b) {
    return a + rand.nextInt(b - a + 1);
  }

  static int mix(int a, int b, double f) {
    int l = (int) (max(0, min(1, f)) * 256), r = 256 - l;
    return (((a & 0xff00ff) * r + (b & 0xff00ff) * l) >>> 8 & 0xff00ff)
        | (((a & 0xff00) * r + (b & 0xff00) * l) >>> 8 & 0xff00);
  }

  static void px(int x, int y, int c) {
    if (x >= 0 && x < W && y >= 0 && y < H) im.setRGB(x, y, c);
  }

  static void line(int c, int x, int y, int u, int v) {
    g.setColor(new Color(c));
    g.drawLine(x, y, u, v);
  }

  static void box(int c, int x, int y, int w, int h) {
    g.setColor(new Color(c));
    g.fillRect(x, y, w, h);
  }

  static void poly(int c, int... a) {
    Polygon p = new Polygon();
    for (int j = 0; j < a.length; j += 2) p.addPoint(a[j], a[j + 1]);
    g.setColor(new Color(c));
    g.fillPolygon(p);
  }

  static int noise(int x, int y) {
    int a = x * 8712157 + y * 1101917 + 3597;
    a = ((a >>> 16) ^ a) * 0x45d9f3b;
    a = ((a >>> 16) ^ a) * 0x45d9f3b;
    return ((a >>> 16) ^ a) & 255;
  }

  static double wave(double x, int n) {
    int i = (int) floor(x);
    double t = x - i;
    return (noise(i, n) + (noise(i + 1, n) - noise(i, n)) * t * t * (3 - 2 * t)) / 255.;
  }

  static void sky() {
    for (int y = 0; y < WATER; y++) {
      double t = y / (double) WATER;
      int c =
          t < .53
              ? mix(0x12396d, 0x4f9cba, t / .53)
              : t < .78
                  ? mix(0x4f9cba, 0xf4b282, (t - .53) / .25)
                  : mix(0xf4b282, 0xffe3a0, (t - .78) / .22);
      for (int x = 0; x < W; x++) {
        double radius = hypot(x - SUN, (y - 154) * 1.17);
        int col = mix(c, 0xffb466, exp(-radius * radius / 16900) * .9);
        col = mix(col, 0xffefad, exp(-radius * radius / 4820));
        double angle = atan2(y - 155, x - SUN);
        if (y < 155)
          col =
              mix(
                  col,
                  0xffe997,
                  (.8 + .2 * sin(angle * 84))
                      * pow(max(0, cos(22 * angle + .9 * sin(angle * 14))), 10)
                      * .11
                      * exp(-radius / 180));
        px(x, y, col);
      }
    }
    for (int i = 0; i < 150; i++) {
      int x = between(0, 850), y = between(7, 194), n = between(7, 72);
      int c =
          mix(im.getRGB(x, y), rand.nextBoolean() ? 0xffe5b7 : 0x357fac, rand.nextDouble() * .13);
      for (int k = 0; k < n; k++) if (rand.nextDouble() > .054) px(x + k, y, c);
    }
    for (int y = -39; y <= 39; y++) {
      int n = (int) sqrt(39 * 39 - y * y);
      box(mix(0xffffec, 0xffeaab, (y + 39) / 80.), SUN - n, 151 + y, n * 2 + 1, 1);
    }
    for (int i = 0; i < 13; i++) {
      int y = between(148, 189);
      box(0xffecac, SUN - between(12, 50), y, between(19, 92), 1);
    }
  }

  // Build the mass of a cumulus bank, then light the ridges facing the sun.
  static void cloud(int start, int base, int width, int high, int front) {
    int shade = front == 0 ? 0xa98289 : front == 1 ? 0x4b618a : 0x2c4b78;
    int light = front == 0 ? 0xffd18c : front == 1 ? 0xef9a77 : 0xa87b89;
    int[][] height = new int[2][width];
    for (int k = 0; k < 2; k++)
      for (int i = 0; i < 23; i++) {
        int u = between(0, width);
        double weight = pow(max(0, sin(u * PI / width)), .9);
        double rad = (.13 + .6 * rand.nextDouble()) * high * weight;
        double size = rad * (1 + rand.nextDouble());
        if (i == 0) {
          u = width / 2;
          rad = high * .93;
          size = high;
        }
        for (int j = max(0, u - (int) size); j < min(width, u + size); j++) {
          double f = (j - u) / size;
          int d = (int) (rad * sqrt(max(0, 1 - f * f)));
          height[k][j] = max(height[k][j], d);
        }
      }
    for (int j = 0; j < width; j++) {
      int x = start + j;
      if (x < 0 || x >= W) continue;
      int hi = height[0][j] + (int) (wave(j * .31, base) * 2);
      double illum = exp(-pow((x - SUN) / 154., 2));
      int c = mix(shade, 0xfab181, .19 + illum * .61);
      int lit = mix(light, 0xffe6a2, illum * .82);
      int drop = (int) (min(high / 4., 9) * sin(PI * j / width) * wave(j * .075, start));
      int interior = (int) (height[1][j] * .56);
      for (int v = -drop; v < hi; v++) {
        int y = base - v;
        int col = c;
        if (v > interior) col = mix(c, lit, .33);
        if (v > hi - 4 - (int) (wave(j * .13, 3) * high * .22)) col = mix(c, lit, .68);
        if (v >= hi - 1 - (int) (wave(j * .08, 5) * 2)) col = lit;
        if (v <= 1 - drop || v == 2) col = mix(col, lit, .57);
        px(x, y, col);
      }
    }
    for (int i = 0; i < width / 4; i++) {
      int x = start + between(-12, width + 6), y = base + between(-4, 8);
      if (x < 0 || x >= W) continue;
      box(mix(im.getRGB(x, y), light, .53), x, y, between(2, 18), 1);
    }
  }

  static void ranges() {
    for (int z = 0; z < 3; z++)
      for (int x = 0; x < W; x++) {
        double lit = exp(-pow((x - SUN) / 97., 2));
        double hill =
            5
                + (.35 + .65 * min(1, abs(x - SUN) / 115.))
                    * (18
                        + 54 * wave(x / 61., z + 21)
                        + 14 * wave(x / 19., z + 3)
                        + 4 * wave(x / 4., z + 4));
        int top = WATER - (int) (hill * (1 - z * .27));
        int color = mix(new int[] {0x9f7483, 0x535a80, 0x364468}[z], 0xffad68, lit * .9);
        for (int y = top; y < WATER; y++) {
          int c = mix(color, 0xffc28a, (y - top) * .003);
          if (y - top < 2) c = mix(c, 0xffd286, .35);
          if (wave((x + .62 * y) / 14., z * 5) < .32) c = mix(c, 0x6a5375, .12);
          px(x, y, c);
        }
      }
  }

  static void sea() {
    for (int y = WATER; y < H; y++) {
      int d = y - WATER;
      int base =
          d < 65 ? mix(0x358997, 0x14526c, d / 65.) : mix(0x14526c, 0x072742, (d - 65) / 76.);
      for (int x = 0; x < W; x++) {
        double f = wave(x / (5. + d * .072) + d * .17, y) + wave(x * .02, y / 4) * .31;
        double sun = exp(-pow((x - SUN + sin(y * .47) * 19) / (55. + d * .57), 2));
        int c = mix(base, 0x001532, .2);
        if (f > .47) c = mix(base, 0x378b9b, .19);
        if (f > .77) c = mix(base, 0x48b4b7, .42);
        if (f > 1.02) c = mix(base, 0x9de2bb, .53);
        c = mix(c, 0xfda563, sun * (.32 + .33 * min(1, 1 - d / 117.)));
        if (f + sun * .57 > 1.31) c = mix(c, 0xffdb7a, sun);
        if (f + sun * .63 > 1.53) c = mix(c, 0xffffc4, sun);
        if (d < 2) c = mix(c, 0xffde9a, .46 + .48 * sun);
        px(x, y, c);
      }
    }
  }

  static void tree(int x, int y, int height) {
    box(0x242942, x - 1, y - height, 2, height);
    for (int k = 0; k < height - 3; k++) {
      int w = (int) (sin(PI * k / (height + 4)) * height * .15) + between(0, 1);
      int row = y - height + k;
      box(k < height * .25 ? 0x255361 : 0x17374b, x - w, row, 2 * w + 1, 1);
      box(k < height * .4 ? 0xf4a35e : 0x538873, x - w, row, between(1, 2), 1);
      if (k % 4 == 0) box(0x265852, x - w + 1, row, w + 1, 1);
    }
  }

  static void home(int x, int y, int w) {
    int d = w * 2 / 3;
    box(0x3a3853, x, y - d, w, d);
    box(0xf4b16d, x, y - d, w / 3, d);
    poly(
        0x452b43, x - 2, y - d + 2, x + w / 5, y - d - 5, x + w - 4, y - d - 5, x + w + 2,
        y - d + 2);
    poly(0xc24f41, x - 2, y - d, x + w / 5, y - d - 5, x + w - 4, y - d - 5, x + w + 1, y - d);
    box(0xffb361, x + 1, y - d - 5, w - 4, 1);
    box(0x363052, x + w - 4, y - d - 8, 2, 5);
    box(0xffcf84, x + 1, y - d + 1, 2, d - 1);
    for (int i = x + w / 3 + 1; i < x + w - 1; i += 4) {
      box(0x1d2644, i - 1, y - d + 2, 4, 5);
      box(0xffb66a, i, y - d + 3, 2, 3);
      px(i, y - d + 3, 0xfff8b8);
    }
  }

  static int ridge(int x) {
    return (int)
        (226
            - min(1, (x - 611) / 90.) * 74
            + sin(x * .051) * 6
            + wave(x / 14., 2) * 6
            + wave(x / 5., 16) * 3
            - 22 * exp(-pow((x - 716) / 30., 2))
            - 44 * exp(-pow((x - 865) / 46., 2)));
  }

  static void coast() {
    for (int x = 615; x < W; x++) {
      int top = ridge(x), end = 232 + (int) (wave(x / 18., 31) * 6);
      for (int y = top; y < end; y++) {
        double face =
            wave((x + y * .23) / 10., 32)
                + .24 * wave((x - y * .36) / 4., 61)
                + .12 * wave(x / 3., y / 11);
        int edge = y - top;
        int c =
            face < .48
                ? 0x161e3c
                : face < .76 ? 0x2e3150 : face < .94 ? 0x4b3b56 : face < 1.05 ? 0x8e4c4e : 0xc37451;
        if (edge < 11 + wave(x / 22., 41) * 16) c = mix(c, 0x054151, .32);
        if (edge < 3 + wave(x / 7., 5) * 9)
          c = face < .55 ? 0x102f47 : face < .93 ? 0x16505b : 0x35675d;
        if (edge < 1 + wave(x / 8., 10) * 4) c = face < .76 ? 0x48755c : 0xbb9750;
        if (edge < 1) c = 0xf3b45a;
        if (end - y < 4) c = mix(c, 0x143955, .46);
        px(x, y, c);
      }
      for (int d = 0; d < 32; d++) {
        double n = wave(x / 9., d);
        if (n > d / 34.) px(x, end + d, d < 2 ? 0x95d5c8 : n < .5 ? 0x175366 : 0x143652);
      }
    }
    for (int i = 0; i < 62; i++) {
      int x = between(646, 886);
      if (x > 694 && x < 736) continue;
      if (x < 670 && i % 2 == 0) continue;
      tree(x, ridge(x) + 5, between(7, 28) + (x > 788 ? 13 : 0));
    }
    for (int i = 0; i < 10; i++) {
      int x = between(732, 860);
      home(x, ridge(x) + 2, between(10, 18));
    }
    // Winding path and lanterns, dropping towards the sheltered quay.
    for (int j = 0; j < 57; j++) {
      int x = 711 - j;
      int y = (int) (148 + j * 1.19 + sin(j * .24) * 4);
      box(0x4a3f4b, x - 1, y, 6, 2);
      box(0xd0905d, x, y, 4, 1);
      if (j % 10 == 0) {
        box(0x211f34, x - 2, y - 6, 2, 7);
        box(0xffbd60, x - 2, y - 6, 2, 2);
      }
    }
    box(0x24233d, 615, 227, 56, 4);
    box(0xfdac5c, 615, 227, 56, 1);
    for (int x = 619; x <= 667; x += 9) {
      box(0x21243c, x, 224, 3, 11);
      box(0xeea565, x, 224, 2, 1);
      box(0x2e5570, x - 2, 236, 5, 1);
    }
    home(641, 226, 19);
    home(653, 226, 16);
    home(727, 149, 24);
    home(693, 148, 20);
    for (int i = 0; i < 7; i++) tree(between(745, 765), 157, between(11, 27));
    // Fresnel light and catwalk.
    int x = 718;
    for (int j = 0; j < 45; j++) {
      int n = 6 + j / 8, y = 98 + j;
      boolean red = j >= 12 && j < 23 || j >= 34;
      box(0x22233f, x - n - 1, y, 2 * n + 3, 1);
      box(red ? 0x713447 : 0x76637a, x - n, y, 2 * n, 1);
      box(red ? 0xd34b37 : 0xf1ad76, x - n, y, n + 2, 1);
      box(red ? 0xff8947 : 0xffe0a0, x - n, y, n - 3, 1);
      if (j % 9 == 4) box(red ? 0xb34440 : 0xda9265, x - 3, y, 3, 1);
    }
    for (int y = 104; y < 137; y += 12) {
      box(0x23243e, x - 2, y, 3, 5);
      box(0xffbe72, x - 2, y, 1, 3);
    }
    box(0x27203b, x - 13, 141, 27, 4);
    box(0x995255, x - 13, 141, 13, 1);
    box(0x282441, x - 11, 95, 23, 4);
    box(0xffbc63, x - 11, 95, 14, 1);
    box(0x242640, x - 8, 80, 17, 15);
    box(0xfb7e42, x - 6, 82, 13, 12);
    box(0xffde6a, x - 5, 82, 10, 10);
    box(0xfffbd3, x - 4, 83, 7, 9);
    for (int u = x - 11; u <= x + 11; u += 4) box(0x332542, u, 91, 1, 5);
    box(0x332642, x - 12, 90, 25, 1);
    poly(0x28233e, x - 11, 81, x, 69, x + 12, 81);
    poly(0xa53338, x - 9, 79, x, 69, x + 8, 79);
    poly(0xff8945, x - 9, 79, x, 69, x - 3, 79);
    box(0x27233b, x, 63, 1, 10);
    box(0xffca7a, x - 1, 64, 2, 2);
    for (int i = 0; i < 26; i++) {
      int u = between(608, 871), v = between(237, 249);
      box(0x67abaf, u, v, between(2, 15), 1);
      if (i % 4 == 0) box(0xffdb89, u - 3, v, 5, 1);
    }
  }

  public static void main(String[] args) throws Exception {
    im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    g = im.createGraphics();
    sky();
    cloud(303, 143, 152, 31, 0);
    cloud(542, 154, 91, 14, 0);
    cloud(369, 166, 86, 10, 0);
    cloud(712, 102, 275, 91, 1);
    cloud(591, 120, 125, 33, 0);
    cloud(642, 128, 28, 7, 0);
    cloud(171, 133, 219, 65, 1);
    cloud(128, 132, 163, 55, 2);
    cloud(-34, 129, 200, 103, 1);
    cloud(21, 100, 102, 41, 2);
    cloud(740, 69, 198, 48, 2);
    cloud(289, 93, 62, 12, 1);
    ranges();
    sea();
    coast();
    g.dispose();
    ImageIO.write(im, "png", new File("app/src/main/assets/horizon.png"));
  }
}
