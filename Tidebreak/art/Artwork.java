import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Offline generation of the title illustration, effects, swell and app icon. */
public class Artwork {
  static final String OUT = "app/src/main/assets/";
  static BufferedImage img;
  static Graphics2D g;
  static Random rng = new Random(49);

  static void canvas(int w, int h) {
    img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    g = img.createGraphics();
  }

  static void save(String name) throws Exception {
    g.dispose();
    ImageIO.write(img, "PNG", new File(OUT + name + ".png"));
  }

  static void color(int rgb) {
    g.setColor(new Color(rgb));
  }

  static void rect(int c, int x, int y, int w, int h) {
    color(c);
    g.fillRect(x, y, w, h);
  }

  static void line(int c, int a, int b, int d, int e) {
    color(c);
    g.drawLine(a, b, d, e);
  }

  static void poly(int c, int... a) {
    Polygon p = new Polygon();
    for (int i = 0; i < a.length; i += 2) p.addPoint(a[i], a[i + 1]);
    color(c);
    g.fillPolygon(p);
  }

  static int blend(int a, int b, double k) {
    k = min(1, max(0, k));
    int c = 0;
    for (int i = 0; i < 24; i += 8)
      c |= ((int) round(((a >> i) & 255) * (1 - k) + ((b >> i) & 255) * k)) << i;
    return c;
  }

  static final int INK = 0x1b1b32, GOLD = 0xffbf50, CREAM = 0xfff2be;
  static double[][] field = new double[256][256];

  static double noise(double x, double y, int n) {
    x = x * n / 512 + 512;
    y = y * n / 512 + 512;
    int i = (int) x % n, j = (int) y % n, l = (i + 1) % n, m = (j + 1) % n;
    double a = x - floor(x), b = y - floor(y);
    a = a * a * (3 - 2 * a);
    b = b * b * (3 - 2 * b);
    return (field[i][j] * (1 - a) + field[l][j] * a) * (1 - b)
        + (field[i][m] * (1 - a) + field[l][m] * a) * b;
  }

  static void cloud(int x, int y, int w, int h, int shade, int lit) {
    for (int i = 0; i < 15; i++) {
      int u = rng.nextInt(w),
          r = 2 + (int) (h * (1 - abs(2. * u / w - 1)) * (.3 + .7 * rng.nextDouble()));
      for (int j = 0; j <= r; j++) {
        int d = (int) sqrt(r * r - j * j);
        rect(j > r * .75 ? lit : shade, x + u - d, y - j, 2 * d + 1, 1);
      }
    }
    rect(shade, x - 6, y, w + 10, 2);
  }

  static void coast() throws Exception {
    canvas(600, 270);
    for (int y = 0; y < 168; y++) rect(blend(0x08437b, 0x69e1de, y / 150.), 0, y, 600, 1);
    for (int y = 108; y < 168; y++) rect(blend(0x4fcbd7, 0xffe6a0, (y - 108) / 60.), 0, y, 600, 1);
    for (int i = 0; i < 28; i++)
      cloud(
          rng.nextInt(600),
          70 + rng.nextInt(75),
          20 + rng.nextInt(90),
          5 + rng.nextInt(16),
          0x9ce2df,
          0xffefd1);
    for (int y = -30; y <= 30; y++) {
      int d = (int) sqrt(900 - y * y);
      rect(0xfff9cb, 363 - d, 136 + y, d * 2 + 1, 1);
    }
    for (int i = 0; i < 36; i++)
      rect(0xffebbc, 302 + rng.nextInt(95), 143 + rng.nextInt(22), rng.nextInt(46) + 8, 1);
    for (int i = 0; i < 7; i++) {
      int x = i * 108 - 40;
      poly(
          0x398597,
          x,
          171,
          x + 13,
          151,
          x + 30,
          151,
          x + 49,
          136 + rng.nextInt(21),
          x + 57,
          153,
          x + 70,
          148,
          x + 108,
          171);
    }
    for (int y = 166; y < 270; y++) {
      double f = (y - 166) / 104.;
      int c = blend(0x16acb7, 0x032754, sqrt(f));
      rect(c, 0, y, 600, 1);
      for (int j = 0; j < 38; j++) {
        int x = rng.nextInt(600);
        rect(blend(c, 0x7fffe8, rng.nextDouble() * .50), x, y, 1 + rng.nextInt(18), 1);
      }
      for (int j = 0; j < 6; j++) {
        int x = (int) (363 + rng.nextGaussian() * (16 + f * 49));
        rect(blend(c, 0xffed9b, rng.nextDouble() * (1 - f) + .12), x, y, rng.nextInt(16) + 1, 1);
      }
    }
    for (int j = 0; j < 18; j++) {
      int x = 444 + rng.nextInt(155), y = 117 + rng.nextInt(60);
      poly(0x123459, x - 19, 185, x - 11, y + 9, x + 4, y, x + 21, y + 3, x + 39, 185);
      poly(0x285671, x - 19, 185, x - 11, y + 9, x + 4, y, x - 3, y + 19, x + 2, y + 25);
      poly(0x187576, x - 14, y + 11, x - 3, y - 4, x + 14, y - 4, x + 25, y + 6);
      rect(0x90cc70, x - 6, y - 6, 19, 4);
    }
    for (int j = 0; j < 130; j++)
      rect(
          j % 3 == 0 ? 0xdaffef : 0x2bbfc2,
          417 + rng.nextInt(183),
          182 + rng.nextInt(8),
          rng.nextInt(20),
          1);
    // Lighthouse and red lantern room
    poly(0x132749, 469, 130, 478, 63, 497, 63, 506, 130);
    poly(0xffe9b9, 471, 128, 479, 65, 495, 65, 501, 128);
    poly(0x82a6af, 489, 128, 489, 65, 495, 65, 501, 128);
    for (int i = 0; i < 2; i++) {
      int t = 75 + i * 26;
      poly(0xd44731, 478 - i * 3, t, 496 + i * 3, t, 498 + i * 3, t + 10, 476 - i * 3, t + 10);
      rect(0x8b2940, 489, t, 8 + i * 3, 10);
    }
    rect(INK, 481, 116, 8, 14);
    rect(INK, 483, 89, 4, 7);
    rect(INK, 472, 60, 31, 6);
    rect(INK, 477, 44, 21, 17);
    rect(GOLD, 479, 46, 16, 13);
    rect(CREAM, 480, 46, 8, 13);
    for (int x = 471; x < 506; x += 5) rect(INK, x, 55, 1, 8);
    rect(INK, 470, 55, 35, 1);
    poly(INK, 472, 45, 487, 31, 503, 45);
    poly(0xe94d31, 473, 43, 487, 32, 494, 43);
    rect(INK, 487, 20, 1, 14);
    rect(GOLD, 486, 20, 3, 3);
    for (int i = 0; i < 10; i++) {
      int x = 285 + rng.nextInt(146), y = 32 + rng.nextInt(69), w = 2 + rng.nextInt(5);
      line(0x103951, x - w, y, x, y + w / 2);
      line(0x103951, x, y + w / 2, x + w, y - 1);
    }
    save("coast");
  }

  // Water layers use transparency so that the same animated surf can cross each biome.
  static void water() throws Exception {
    canvas(128 * 8, 512);
    for (int frame = 0; frame < 8; frame++) {
      double phase = frame * PI / 4;
      for (int y = 0; y < 512; y++)
        for (int x = 0; x < 128; x++) {
          double j = noise(12 + cos(phase) * 3, y + sin(phase) * 3, 31) - .5;
          double k = noise(21 + cos(phase) * 2, y + sin(phase) * 2, 105) - .5;
          double d = x - 81 + 14 * j + 5 * k, grain = noise(x, y, 205);
          double edge =
              abs(
                  noise(x + noise(x, y, 30) * 6 + sin(phase) * 2, y + noise(y, x, 30) * 6, 42)
                      - .5);
          double lace = max(0, 1 - edge * 12);
          double wake = exp(-abs(d) / 25) * min(1, x / 30.);
          int c;
          double a;
          if (d > 5) {
            c = 0x011e43;
            a = .55 * exp(-(d - 5) / 11);
            if (grain > .68 + min(.32, (d - 4) * .024)) {
              c = 0xeaffff;
              a = .88;
            }
          } else {
            double foam = exp(-abs(d) / 6) * (.6 + grain) + lace * .77 + max(0, grain - .62) * .88;
            c = blend(0x23e5eb, 0xf8ffff, foam);
            a = wake * (.42 + .68 * foam);
          }
          img.setRGB(x + frame * 128, y, ((int) (min(1, a) * 255) << 24) | c);
        }
    }
    save("swell");
    canvas(8 * 80, 80);
    for (int i = 0; i < 8; i++) {
      double phase = i * PI / 4;
      int fl = (int) (8 * sin(phase));
      int dark = 0x04345b, mid = 0x085071;
      g.translate(80 * i, 0);
      for (int side : new int[] {-1, 1}) {
        int tip = 40 + side * (29 + fl);
        poly(dark, 63, 40, 53, 40 + side * 12, 33 + fl, tip, 35, 40 + side * 14, 26, 40, 46, 40);
        poly(mid, 59, 40, 50, 40 + side * 11, 34 + fl, tip - side * 4, 39, 40 + side * 12, 32, 40);
        line(dark, 55, 40 + side * 4, 66, 40 + side * 6);
        line(dark, 66, 40 + side * 6, 68, 40 + side * 8);
        rect(0x478592, 56, 39 + side * 5, 2, 2);
      }
      for (int k = 0; k < 33; k++)
        rect(dark, 32 - k, 39 + (int) (sin(phase + k * .14) * k * .20), 2, k > 15 ? 1 : 2);
      g.translate(-80 * i, 0);
    }
    save("ray");
    canvas(512, 512);
    for (int y = 0; y < 512; y++)
      for (int x = 0; x < 512; x++) {
        double v = noise(x + noise(x, y, 9) * 32, y + noise(y, x, 13) * 22, 17);
        double a = max(0, 1 - abs(v - .52) * 24) * noise(y, x, 5);
        img.setRGB(x, y, ((int) (104 * a) << 24) | 0xc6ffff);
      }
    save("light");
    canvas(96, 96);
    for (int y = 0; y < 96; y++)
      for (int x = 0; x < 96; x++) {
        double f = max(0, 1 - hypot(x - 48, y - 48) / 48);
        img.setRGB(x, y, ((int) (225 * f * f) << 24) | blend(0xff801c, 0xfff8ba, f * f));
      }
    save("glow");
  }

  public static void main(String[] args) throws Exception {
    for (double[] row : field) for (int j = 0; j < 256; j++) row[j] = rng.nextDouble();
    water();
    coast();
    canvas(192, 192);
    g.setClip(new java.awt.geom.RoundRectangle2D.Double(0, 0, 192, 192, 48, 48));
    rect(0x093557, 0, 0, 192, 192);
    for (int i = 0; i < 16; i++) rect(0x0b7792, 0, 152 - i * 6, 192, i % 3 + 1);
    BufferedImage atlas = ImageIO.read(new File(OUT + "fleet.png"));
    BufferedImage ship = atlas.getSubimage(2 * 96, 3 * 96, 96, 96);
    BufferedImage flags = ImageIO.read(new File(OUT + "pennants.png"));
    int flag = 26 * 8;
    Graphics2D icon = ship.createGraphics();
    icon.drawImage(flags.getSubimage(flag % 32 * 52, flag / 32 * 36, 52, 36), 22, 6, null);
    icon.dispose();
    g.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    g.drawImage(ship, -41, -32, 274, 274, null);
    save("../res/drawable-nodpi/crest");
  }
}
