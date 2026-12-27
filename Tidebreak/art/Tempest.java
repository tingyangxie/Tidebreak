import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Tempest plate and the night uniforms of the two opposing three-masters. */
public final class Tempest {
  static final int W = 960, H = 448, SEA = 284, X = 554, Y = 140;
  static final Random rand = new Random(9427);
  static final BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
  static final Graphics2D g = img.createGraphics();

  static int mix(int a, int b, double f) {
    int l = (int) (max(0, min(1, f)) * 256), r = 256 - l;
    return (((a & 0xff00ff) * r + (b & 0xff00ff) * l) >>> 8 & 0xff00ff)
        | (((a & 0xff00) * r + (b & 0xff00) * l) >>> 8 & 0xff00);
  }

  static int hash(int x, int y) {
    int k = x * 1934725 + y * 389757 + 65473;
    k ^= k >>> 16;
    k *= 0x45d9f3b;
    k ^= k >>> 16;
    return k & 255;
  }

  static double n(double x, double y) {
    int u = (int) floor(x), v = (int) floor(y);
    x -= u;
    y -= v;
    x = x * x * (3 - 2 * x);
    y = y * y * (3 - 2 * y);
    return (((1 - x) * hash(u, v) + x * hash(u + 1, v)) * (1 - y)
            + ((1 - x) * hash(u, v + 1) + x * hash(u + 1, v + 1)) * y)
        / 255.;
  }

  static double air(double x, double y) {
    return .47 * n(x / 124., y / 85.)
        + .22 * n(x / 54., y / 49.)
        + .19 * n(x / 27., y / 19.)
        + .08 * n(x / 13., y / 9.)
        + .04 * n(x / 6., y / 5.);
  }

  static void rect(int color, int x, int y, int w, int h) {
    g.setColor(new Color(color));
    g.fillRect(x, y, w, h);
  }

  static void line(int c, int x, int y, int a, int b) {
    g.setColor(new Color(c));
    g.drawLine(x, y, a, b);
  }

  static void sky() {
    for (int y = 0; y < SEA; y++)
      for (int x = 0; x < W; x++) {
        double radius = hypot(x - X, y - Y);
        double halo = exp(-pow(radius / 170., 2));
        double rim = exp(-pow(radius / 70., 2));
        double wind = air(x * 1.32, y * 1.36);
        double a = air(x + wind * 71, y + 23 * wind);
        double bleed = air(x + wind * 71 + 6, y + 23 * wind + 7);
        double bank = a - .23 * rim - .15 * y / SEA + .11;
        int c = mix(0x181937, 0x4554a0, y / (double) SEA);
        c = mix(c, 0x7ee7fb, .78 * halo);
        if (radius < 48) {
          double shade = n(x / 17., y / 14.) * .22 + .19 * wind + .17;
          c = mix(0xe3f8ff, 0x8be7f8, shade);
          if (radius > 46) c = 0xc2f8ff;
        }
        if (bank > .25) {
          double density = min(1, (bank - .25) * 6);
          int cloud =
              bank < .35
                  ? 0x4b5890
                  : bank < .43
                      ? 0x2d3d74
                      : bank < .54 ? 0x202d61 : bank < .60 ? 0x131f45 : 0x0b1638;
          double light = .33 * halo + .61 * rim + 2.4 * (a - bleed);
          if (bank > .51) light *= .53;
          if (bank > .60) light *= .46;
          if (x < 370) cloud = mix(cloud, 0x72458d, .50 * wind * min(1, (370 - x) / 175.));
          if (y > 185) cloud = mix(cloud, 0x8572b2, .42 * wind);
          cloud = mix(cloud, 0x89daef, .14 * wind + light);
          c = mix(c, cloud, density);
        }
        if (y > 248) c = mix(c, 0xa382b5, (y - 248) / 120.);
        img.setRGB(x, y, c);
      }
    for (int k = 0; k < 440; k++) {
      int x = rand.nextInt(W), y = 39 + rand.nextInt(210);
      double m = air(x, y);
      int color = mix(img.getRGB(x, y), 0xb7ceee, .07 + rand.nextDouble() * .1);
      if (m < .54) rect(color, x, y, rand.nextInt(18) + 2, 1);
    }
  }

  static void ranges() {
    for (int k = 0; k < 3; k++)
      for (int x = 0; x < W; x++) {
        double d = abs(x - X) / 400.;
        double height = 15 + pow(n(x / 77., k * 91), 1.3) * 106 * d + n(x / 11., k + 11) * 29 * d;
        int hi = (int) (SEA - height * (1 - k * .16));
        int c = new int[] {0x3f4478, 0x262c56, 0x151e43}[k];
        for (int y = hi; y < SEA; y++) {
          double ridge = n((x + y * .54) / 17., 3 * k) + .37 * n(x / 23., y / 18.);
          int col = ridge < .73 ? c : mix(c, 0x10173a, .38);
          if (y == hi) col = mix(c, 0x85a6d9, .41);
          if (y - hi < 5 && ridge < .24) col = mix(c, 0x8092c4, .58);
          img.setRGB(x, y, mix(col, 0x586497, .29 * (y - hi) / 62.));
        }
      }
  }

  static void sea() {
    for (int y = SEA; y < H; y++)
      for (int x = 0; x < W; x++) {
        int v = y - SEA;
        double moon = exp(-pow((x - X + 17 * sin(y * .25)) / (70. + .58 * v), 2));
        double a = n(x / (5. + v / 15.), v * .62) + .36 * n(x / 27., v * .27);
        int c = mix(0x143363, 0x070f2a, v / 115.);
        if (a < .41) c = 0x081734;
        if (a > .75) c = mix(c, 0x3860a5, .57);
        if (a > 1.05) c = mix(c, 0x99aeee, .49);
        if (a + .5 * moon > 1.28) c = mix(c, 0x64d2ec, .76 * moon);
        if (a + .5 * moon > 1.55) c = mix(c, 0xcdffff, .93 * moon);
        img.setRGB(x, y, mix(c, 0x5081b9, .38 * moon));
      }
  }

  static void tower(int x, int ground, int w, int h) {
    int hi = ground - h;
    rect(0x060e26, x - w, hi, w * 2, h);
    rect(0x17203e, x - w / 2, hi, w, h);
    rect(0x222955, x + w / 4, hi, w * 2 / 3, h);
    rect(0x50639b, x + w - 2, hi, 2, h);
    rect(0x060c20, x - w - 3, hi - 2, 2 * w + 6, 4);
    for (int k = -w; k < w; k += 6) rect(0x0b132d, x + k, hi - 6, 4, 5);
    for (int i = 0; i < h / 11; i++) {
      rect(0x0a1130, x - 2, hi + 6 + i * 11, 4, 7);
      if (i % 3 != 2) {
        rect(0xf96b35, x - 1, hi + 7 + i * 11, 2, 5);
        rect(0xffce67, x - 1, hi + 7 + i * 11, 2, 3);
      }
    }
    if (h > 41) {
      for (int i = 0; i < 2 * w + 8; i++) {
        int s = i * (w + 2) / (2 * w + 8);
        rect(0x0a102b, x - s, hi - 6 - (2 * w + 8 - i), 2 * s + 1, 1);
        rect(0x444276, x + s, hi - 6 - (2 * w + 8 - i), 1, 1);
      }
      int point = hi - 2 * w - 28;
      rect(0x050b23, x, point, 1, 22);
      for (int k = 0; k < 17; k++)
        rect(0x933547, x - k, point + (int) (sin(k * .43) * 1.5), 1, 6 - k / 5);
    }
  }

  static void fort() {
    for (int k = 0; k < 14; k++) {
      int x = 32 + rand.nextInt(223);
      tower(x, 248, 5 + rand.nextInt(9), 22 + rand.nextInt(47));
    }
    tower(157, 232, 23, 79);
    tower(133, 234, 14, 45);
    tower(183, 231, 12, 64);
    tower(101, 249, 13, 49);
    for (int i = 0; i < 2; i++)
      for (int x = 0; x < (i == 0 ? 340 : 122); x++) {
        int u = i == 0 ? x : 959 - x;
        int top =
            301
                - (int)
                    ((53 + 28 * n(x / 52., 7) + 12 * n(x / 8., 11))
                        * min(1, 1.45 - x / (i == 0 ? 229. : 81.)));
        int end = 301 + (int) (n(x / 11., 18) * 8);
        for (int y = top; y <= end; y++) {
          double face = n((x + y * .31) / 14., 3) + n(x / 3., y / 19.) * .26;
          int c = face < .51 ? 0x050c20 : face < .8 ? 0x0c1631 : face < .95 ? 0x182550 : 0x323568;
          if (y == top) c = 0x4a5891;
          img.setRGB(u, y, c);
        }
        if (end < SEA) continue;
        for (int j = 0; j < 13; j++)
          if (n(x / 7., j) > .3 + j * .05) img.setRGB(u, end + j, j < 2 ? 0x6996d2 : 0x071230);
      }
    for (int x : new int[] {102, 132, 157, 183, 226})
      for (int k = 0; k < 9; k++) {
        int v = 300 + rand.nextInt(40);
        rect(k < 3 ? 0xe19058 : 0x90445d, x - 13 + rand.nextInt(26), v, rand.nextInt(8) + 3, 1);
      }
  }

  static int palette(int rgb, int x, int y, boolean foe) {
    int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
    double l = (.3 * r + .35 * g + .35 * b) / 255.;
    int low = 0x06112a;
    if ((x > 185 && y >= 97 && y < 134 || y >= 145 && y <= 164) && r > 230 && g > 120) {
      return g > 200 ? 0xffed88 : 0xff913e;
    }
    if (g > r * 1.18 && b > r * 1.1)
      return mix(foe ? 0x492248 : 0x0a3158, foe ? 0xff4439 : 0x42d8f5, l * 1.8);
    if (r > g * 1.4 && r > b) return mix(0x211735, foe ? 0xd04242 : 0xa4503c, l);
    if (r > 190 && g > 130 && y < 133)
      return mix(foe ? 0x532249 : 0x112a60, foe ? 0xe05148 : 0x94d5ee, (l - .45) * 1.73);
    if (y > 133) return mix(0x050c20, 0x452e46, l);
    return mix(low, foe ? 0x8c3957 : 0x556ea6, l * .72);
  }

  static void fleet() throws Exception {
    BufferedImage ship = ImageIO.read(new File("app/src/main/assets/clipper.png"));
    BufferedImage fleet = new BufferedImage(992, 768, BufferedImage.TYPE_INT_ARGB);
    for (int j = 0; j < 2; j++)
      for (int i = 0; i < 8; i++) {
        int x0 = i % 4 * 248, y0 = i / 4 * 192;
        for (int x = 0; x < 248; x++)
          for (int y = 0; y < 192; y++) {
            int c = ship.getRGB(x0 + x, y0 + y);
            if ((c >>> 24) == 0) continue;
            int to = palette(c, x, y, j == 1);
            if (y > 0 && ((ship.getRGB(x0 + x, y0 + y - 1) >>> 24) == 0) && x < 215)
              to = mix(to, j == 1 ? 0xe28da5 : 0xaee6fe, .51);
            fleet.setRGB(x0 + (j == 0 ? 247 - x : x), y0 + y + j * 384, 0xff000000 | to);
          }
      }
    ImageIO.write(fleet, "png", new File("app/src/main/assets/broadside.png"));
  }

  public static void main(String[] args) throws Exception {
    sky();
    ranges();
    sea();
    fort();
    g.dispose();
    fleet();
    ImageIO.write(img, "png", new File("app/src/main/assets/tempest.png"));
    BufferedImage logo = ImageIO.read(new File("app/src/main/assets/wordmark.png"));
    for (int y = 0; y < logo.getHeight(); y++)
      for (int x = 0; x < logo.getWidth(); x++) {
        int c = logo.getRGB(x, y);
        if ((c >>> 24) == 0) continue;
        int green = (c >> 8) & 255;
        int col =
            green > 217
                ? 0xeaffff
                : green > 160
                    ? 0x7ac8ff
                    : green > 104 ? 0x467cca : green > 67 ? 0x224577 : 0x050c24;
        logo.setRGB(x, y, 0xff000000 | col);
      }
    ImageIO.write(logo, "png", new File("app/src/main/assets/steel.png"));
  }
}
