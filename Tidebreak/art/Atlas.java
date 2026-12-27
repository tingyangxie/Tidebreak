import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Miniature illustrated sailing chart. Islands are sampled like engraved contour lines. */
public final class Atlas {
  static final int W = 512, H = 336;
  static final BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
  static final Graphics2D g = img.createGraphics();
  static final Random rand = new Random(854136);
  // Centre, radii and climate. Negative numbers cut bays into the coast.
  static final int[][] LAND = {
    {78, 182, 46, 39, 0},
    {108, 181, 46, 29, 0},
    {87, 149, 37, 14, 0},
    {42, 217, 18, 9, 0},
    {32, 168, 16, 11, 0},
    {119, 207, -36, -24, 0},
    {94, 233, 22, 11, 0},
    {158, 168, 17, 12, 0},
    {129, 134, 14, 8, 0},
    {226, 74, 47, 32, 1},
    {195, 94, 32, 15, 1},
    {193, 119, 12, 6, 1},
    {243, 48, 25, 15, 1},
    {172, 52, 16, 8, 1},
    {286, 94, 29, 37, 1},
    {314, 120, 27, 14, 1},
    {266, 129, 10, 6, 1},
    {310, 63, 13, 10, 1},
    {251, 95, -13, -32, 1},
    {418, 159, 56, 35, 2},
    {440, 181, 49, 30, 2},
    {402, 190, 37, 23, 2},
    {456, 125, 22, 14, 2},
    {379, 207, 28, 13, 2},
    {367, 150, 14, 7, 2},
    {460, 222, 21, 10, 2},
    {349, 196, 10, 8, 2},
    {495, 327, 66, 48, 0},
    {424, 331, 31, 21, 0},
    {467, 287, 17, 9, 0},
    {467, 0, 59, 36, 2},
    {417, 17, 20, 10, 2},
    {16, 340, 45, 46, 0},
    {67, 336, 23, 16, 0},
    {0, 83, 24, 30, 1},
    {119, 5, 38, 10, 1},
    {218, 278, 25, 15, 0},
    {248, 282, 17, 10, 0},
    {230, 298, 10, 5, 0}
  };
  static final int[][] CLIMATE = {
    {0x19495c, 0xb6884c, 0xffda82, 0x87bf68, 0x388e60, 0x245953},
    {0x393957, 0xad6040, 0xffc076, 0xe3854d, 0x914341, 0x693849},
    {0x28305a, 0x7a6090, 0xb4b5d1, 0x8876ac, 0x5a578c, 0x35385d}
  };

  static int blend(int x, int y, double f) {
    f = min(1, max(0, f));
    int a = (int) (f * 256), b = 256 - a;
    return (((x & 0xff00ff) * b + (y & 0xff00ff) * a) >>> 8 & 0xff00ff)
        | (((x & 0xff00) * b + (y & 0xff00) * a) >>> 8 & 0xff00);
  }

  static void poly(int c, int... pts) {
    Polygon p = new Polygon();
    for (int j = 0; j < pts.length; j += 2) p.addPoint(pts[j], pts[j + 1]);
    g.setColor(new Color(c));
    g.fillPolygon(p);
  }

  static void line(int c, int x, int y, int u, int v) {
    g.setColor(new Color(c));
    g.drawLine(x, y, u, v);
  }

  static void box(int c, int x, int y, int w, int h) {
    g.setColor(new Color(c));
    g.fillRect(x, y, w, h);
  }

  static void hill(int x, int y, int h, int climate) {
    int[] p = CLIMATE[climate];
    int w = h * 2 / 3;
    int tip = x - 2;
    // Light and shadow alternate along five strata of broken rock.
    for (int i = 0; i <= h; i++) {
      double t = i / (double) h;
      int py = y - h + i;
      int u = tip + (int) (sin(i * .29) * t * 4),
          left = tip - (int) (w * t + 1.8 * sin(i * .56) * t + 2),
          right = tip + (int) (w * t + 2 * sin(i * .44) * t + 2);
      for (int z = left; z <= right; z++) {
        double side = (z - u) / (double) max(3, w * t);
        double f = sin(side * 16 + i * .14) * .23 + sin(side * 7 - i * .15) * .14;
        int c =
            side < 0
                ? f < -.18 ? p[1] : f > .14 ? blend(p[2], p[3], .62) : p[3]
                : f > .12 ? p[4] : p[5];
        if (t < .23 + .068 * cos(side * 11 + 4) + .064 * cos(side * 22))
          c = climate == 2 ? (side < 0 ? 0xd6f1ff : 0x86a8d6) : side < 0 ? 0xffe3a8 : 0xf5ae61;
        if (i > h * .85 && f < .16) c = blend(c, p[5], .53);
        if (z == left || z == right) c = p[0];
        box(c, z, py, 1, 1);
      }
    }
    for (int i = 0; i < 10; i++) {
      int u = x + ((i * 13) % (w * 2)) - w;
      box(p[5], u - 2, y - i % 4, 6, 3);
      box(p[4], u - 2, y - i % 4, 4, 1);
    }
  }

  static void palm(int x, int y, int n) {
    int u = x + n, v = y - 11;
    line(0x492839, x, y, u, v);
    line(0xffcc77, x - 1, y, u - 1, v);
    for (int side : new int[] {-1, 1}) {
      for (int i = 0; i < 9; i++) {
        int py = v - 4 + (i - 4) * (i - 4) / 4;
        box(0x174455, u + i * side, py, 1, 4);
        box(0x41bc70, u + i * side, py, 1, 2);
        box(0xa6e469, u + i * side, py + 5 + i / 4, 1, 2);
        box(0x1f6554, u + i * side, py + 7 + i / 4, 1, 2);
      }
    }
    box(0xffb756, u - 2, v, 3, 2);
  }

  static void ground() {
    double[] depth = new double[W * H];
    int[] zone = new int[W * H];
    for (int y = 0; y < H; y++)
      for (int x = 0; x < W; x++) {
        double u =
            x + 3 * sin(y * .18) + 1.9 * sin(y * .31 + x * .08) + 1.25 * sin(x * .83 + y * .32);
        double v =
            y + 2.3 * cos(x * .29 + y * .1) + 2 * sin(x * .12) + 1.1 * sin(x * .92 + y * .18);
        double best = -999, hole = 999;
        int k = 0;
        for (int[] island : LAND) {
          double d =
              (1 - hypot((u - island[0]) / island[2], (v - island[1]) / island[3]))
                  * min(abs(island[2]), abs(island[3]));
          if (island[2] < 0) hole = min(hole, -d);
          else if (d > best) {
            best = d;
            k = island[4];
          }
        }
        depth[x + y * W] = min(hole, best) + rand.nextDouble() * 1.5;
        zone[x + y * W] = k;
      }
    for (int y = 0; y < H; y++)
      for (int x = 0; x < W; x++) {
        int j = x + y * W;
        double d = depth[j],
            f = sin(.13 * x + .23 * y) * .042 + cos(y * .074) * .036 + rand.nextDouble() * .055;
        int[] p = CLIMATE[zone[j]];
        int c = blend(0x0a2c49, 0x146276, .6 + sin(.014 * x + .012 * y) * .27 + f);
        c = blend(c, 0x3bb4b1, .84 * exp(min(d, 0) / 15) + f * .25);
        if ((int) -d == 7 || (int) -d == 13 || (int) -d == 22) c = blend(c, 0x9cf8d8, .29);
        if ((x % 48 == 16 || y % 48 == 0)) c = blend(c, 0xc6e6c5, .1);
        if (d > -3) c = 0x80d6b9;
        if (d > -1) c = 0xffefbe;
        if (d > 0) c = p[2];
        if (d > 3) c = p[1];
        if (d > 5) c = p[3];
        if (d > 8) c = blend(p[4], p[3], .46 + .46 * sin(y * .09 - x * .04) + f);
        if (d > 0 && y > 4 && depth[j - 4 * W] < d - 1) c = blend(c, p[2], .42);
        if (y > 6 && depth[j - 6 * W] > 3 && d < 3)
          c = y % 4 == 0 ? p[1] : blend(p[0], p[1], ((x + 2) * 53 % 47) * .011);
        img.setRGB(x, y, c);
      }
    for (int n = 0; n < 2000; n++) {
      int x = rand.nextInt(W), y = rand.nextInt(H);
      double d = depth[x + y * W];
      int[] p = CLIMATE[zone[x + y * W]];
      if (d < -5) {
        int c =
            blend(
                img.getRGB(x, y),
                rand.nextBoolean() ? 0xb4ffe8 : 0x041e36,
                .08 + rand.nextDouble() * .14);
        box(c, x, y, 2 + rand.nextInt(6), 1);
      } else if (d > 6) {
        box(p[5], x - 1, y, 6, 4);
        box(p[4], x, y - 2, 5, 5);
        box(blend(p[2], p[3], .64), x, y - 2, 4, 2);
      }
    }
  }

  public static void main(String[] args) throws Exception {
    ground();
    for (int i = 0; i < 5; i++) palm(55 + i * 17, 158 + (i * 19) % 13, i % 2 == 0 ? -4 : 3);
    palm(47, 193, 4);
    palm(151, 173, -3);
    palm(215, 276, 3);
    palm(479, 293, -3);
    for (int i = 0; i < 7; i++) hill(185 + i * 11, 91 - i * 4, 15 + i * 2, 1);
    for (int i = 0; i < 8; i++)
      hill(370 + i * 12, 160 + (int) (14 * cos(i)), 29 + (int) (13 * sin(i)), 2);
    hill(442, 174, 46, 2);
    hill(421, 162, 64, 2);
    hill(448, 181, 20, 2);
    for (int i = 0; i < 3; i++) hill(453 + i * 16, 24, 27, 2);
    BufferedImage lighthouse = ImageIO.read(new File("app/src/main/assets/rescue.png"));
    g.drawImage(lighthouse, 259, 54, 323, 118, 0, 0, 96, 96, null);
    for (int i = 0; i < 14; i++) {
      int x = 318 + rand.nextInt(68), y = 38 + rand.nextInt(40);
      line(0x99dcce, x, y, x + 3, y + 2);
      line(0x99dcce, x + 3, y + 2, x + 6, y - 1);
    }
    for (int i = 0; i < 4; i++) {
      int x = 293 + i * 8, y = 240 + i * 3;
      line(0x5fa5a8, x, y, x + 4, y + 2);
      line(0x5fa5a8, x + 4, y + 2, x + 8, y);
    }
    g.dispose();
    ImageIO.write(img, "png", new File("app/src/main/assets/atlas.png"));
  }
}
