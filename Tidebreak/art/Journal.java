import static java.lang.Math.*;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Original copperplate sea chart. Draw at 1152 x 648, without platform-specific fonts. */
public final class Journal {
  static final int W = 1152,
      H = 648,
      INK = 0x39252a,
      PEN = 0x583432,
      OCHRE = 0xb67736,
      PALE = 0xf3dc9f,
      PAPER = 0xe1bb78,
      WATER = 0x39696b,
      RED = 0xa43e29;
  static final Random dice = new Random(92413);
  static BufferedImage page = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
  static Graphics2D g;

  static double rnd() {
    return dice.nextDouble();
  }

  static int mix(int a, int b, double f) {
    int l = (int) (max(0, min(1, f)) * 256), r = 256 - l;
    return (((a & 0xff00ff) * r + (b & 0xff00ff) * l) >>> 8 & 0xff00ff)
        | (((a & 0xff00) * r + (b & 0xff00) * l) >>> 8 & 0xff00);
  }

  static int noise(int x, int y) {
    int k = x * 857379 + y * 224079 + 5816;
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
    return (((1 - x) * noise(u, v) + x * noise(u + 1, v)) * (1 - y)
            + ((1 - x) * noise(u, v + 1) + x * noise(u + 1, v + 1)) * y)
        / 255.;
  }

  static void color(int c) {
    g.setColor(new Color(c));
  }

  static void width(double d) {
    g.setStroke(new BasicStroke((float) d, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
  }

  static void alpha(double f) {
    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) min(1, max(0, f))));
  }

  static void rect(int color, double x, double y, double w, double h) {
    color(color);
    g.fill(new Rectangle2D.Double(x, y, w, h));
  }

  static void line(int color, double d, double x, double y, double a, double b) {
    color(color);
    width(d);
    g.draw(new Line2D.Double(x, y, a, b));
  }

  static void ellipse(int color, double d, double x, double y, double a, double b) {
    Ellipse2D e = new Ellipse2D.Double(x - a, y - b, 2 * a, 2 * b);
    color(color);
    if (d > 0) {
      width(d);
      g.draw(e);
    } else g.fill(e);
  }

  static void ring(int c, double d, double x, double y, double a) {
    ellipse(c, d, x, y, a, a);
  }

  static void poly(int color, double... p) {
    Path2D path = new Path2D.Double();
    path.moveTo(p[0], p[1]);
    for (int j = 2; j < p.length; j += 2) path.lineTo(p[j], p[j + 1]);
    path.closePath();
    color(color);
    g.fill(path);
  }

  static void arc(int color, double d, double... p) {
    Path2D path = new Path2D.Double();
    path.moveTo(p[0], p[1]);
    for (int j = 2; j < p.length; j += 6)
      path.curveTo(p[j], p[j + 1], p[j + 2], p[j + 3], p[j + 4], p[j + 5]);
    color(color);
    if (d == 0) g.fill(path);
    else {
      width(d);
      g.draw(path);
    }
  }

  static void render(BufferedImage im) {
    g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
  }

  // The negative ovals carve harbors from a noisy stepped shelf.
  static final int[][] LAND = {
    {131, 537, 147, 103},
    {123, 462, 105, 73},
    {57, 385, 55, 74},
    {219, 519, 75, 49},
    {219, 451, -51, -29},
    {285, 475, 25, 21},
    {103, 568, -46, -22},
    {233, 586, 61, 31},
    {348, 592, 31, 17},
    {441, 131, 108, 67},
    {541, 135, 98, 111},
    {584, 184, 134, 51},
    {564, 228, -43, -41},
    {463, 208, 57, 52},
    {622, 222, 46, 38},
    {702, 257, 36, 24},
    {350, 74, 73, 42},
    {653, 103, 21, 29},
    {935, 108, 98, 53},
    {1070, 172, 126, 154},
    {977, 209, 93, 54},
    {947, 260, -41, -34},
    {1083, 340, 89, 52},
    {865, 155, 46, 26},
    {836, 98, 33, 14},
    {1109, 546, 152, 81},
    {1124, 458, 44, 35},
    {918, 535, 53, 23},
    {32, 12, 90, 128},
    {4, 218, 32, 34},
    {461, 532, 43, 21},
    {398, 498, 23, 13},
    {489, 500, 9, 12},
    {356, 303, 41, 19},
    {309, 281, 21, 16}
  };

  static void paper() {
    for (int y = 0; y < H; y++)
      for (int x = 0; x < W; x++) {
        double edge = min(min(x, W - 1 - x), min(y, H - 1 - y));
        double faint =
            n(x / 197., y / 144.) * .39 + n(x / 36., y / 42.) * .21 + n(x / 9., y / 7.) * .07;
        double deckle = n(x / 13., y / 25.) * 8;
        int paper = mix(0xc49559, 0xffeaba, .43 + faint);
        int sea = mix(0x669492, 0xd8d3a3, .34 + faint);
        double u =
            x
                + 31 * (n(x / 42., y / 32.) - .5)
                + 8 * (n(x / 9., y / 11.) - .5)
                + 3.5 * (n(x / 3., y / 3.) - .5);
        double v =
            y
                + 26 * (n(y / 29., x / 32.) - .5)
                + 9 * (n(y / 10., x / 8.) - .5)
                + 3.1 * (n(y / 3., x / 3.) - .5);
        double land = -1000, hole = 1000;
        for (int[] a : LAND) {
          double dx = (u - a[0]) / a[2], dy = (v - a[1]) / a[3];
          double d = (1 - sqrt(dx * dx + dy * dy)) * min(abs(a[2]), abs(a[3]));
          if (a[2] < 0) hole = min(hole, -d);
          else land = max(land, d);
        }
        double d = min(land, hole);
        int col = d > 0 ? paper : mix(sea, 0x407c79, .55 * exp(d / 24));
        if (d > 0) col = mix(col, 0xb66731, .43 * exp(-d / 16));
        if (d > .5 && d < 7 && ((x + y) % 4 == 0)) col = mix(col, PEN, .61);
        if (abs(d) < 1.15) col = PEN;
        if (d > 4 && d < 4.9) col = mix(col, PEN, .6);
        if ((d < -4 && d > -5.45) || (d < -10 && d > -11) || (d < -17 && d > -17.9))
          col = mix(col, WATER, .73);
        if (d < -1 && d > -2.6) col = PALE;
        col = mix(col, PEN, .62 * exp(-edge / 12));
        col = mix(col, OCHRE, .26 * exp(-edge / 52));
        if (edge < deckle) col = mix(col, 0x583428, .37);
        page.setRGB(x, y, col);
      }
    alpha(.21);
    for (int j = 0; j < 21; j++) {
      line(PEN, j % 4 == 0 ? 1.2 : .5, 48 + j * 54, 16, 48 + j * 54, H - 16);
      line(PEN, j % 4 == 0 ? 1.2 : .5, 16, j * 54, W - 16, j * 54);
    }
    for (int i = 0; i < 4; i++) {
      double x = i == 0 ? 210 : i == 1 ? 864 : i == 2 ? 632 : 175,
          y = i == 0 ? 186 : i == 1 ? 277 : i == 2 ? 480 : 442;
      for (int k = 0; k < 16; k++)
        line(
            i % 2 == 0 ? RED : INK,
            k % 4 == 0 ? .8 : .55,
            x,
            y,
            x + 1600 * cos(k * PI / 8),
            y + 1600 * sin(k * PI / 8));
    }
    alpha(.35);
    for (int k = 0; k < 1110; k++) {
      int x = dice.nextInt(W), y = dice.nextInt(H), c = page.getRGB(x, y);
      if ((c >>> 16 & 255) > (c >>> 8 & 255) + 6) continue;
      double len = 4 + rnd() * 16;
      arc(WATER, .7, x, y, x + len * .26, y - 3, x + len * .82, y + 3, x + len, y);
      if (k % 4 == 0) line(WATER, .7, x + 3, y + 3, x + len, y + 3);
    }
    alpha(1);
  }

  static void rose(int x, int y, int r) {
    AffineTransform base = g.getTransform();
    g.translate(x, y);
    g.scale(r / 100., r / 100.);
    ring(PEN, 1, 0, 0, 107);
    ring(PEN, 1, 0, 0, 104);
    ring(PEN, 2, 0, 0, 99);
    ring(PALE, 0, 0, 0, 97);
    ring(RED, 2, 0, 0, 88);
    ring(PEN, 1, 0, 0, 82);
    ring(0xc89d59, 0, 0, 0, 78);
    ring(INK, 1, 0, 0, 72);
    ring(INK, 1, 0, 0, 55);
    ring(INK, 1, 0, 0, 37);
    for (int j = 0; j < 120; j++) {
      g.rotate(PI / 60.);
      line(PEN, j % 5 == 0 ? 2 : 1, 0, 89, 0, j % 5 == 0 ? 99 : 94);
      if (j % 5 == 0) ring(OCHRE, 0, 0, 103, 1.8);
    }
    for (int j = 0; j < 16; j++) {
      g.rotate(PI / 8);
      int size = j % 2 == 0 ? 57 : j % 4 == 1 ? 76 : 113;
      int n = j % 2 == 0 ? 6 : 10;
      poly(INK, -n, -n, 0, -size, n, -n, 0, 0);
      poly(j % 2 == 0 ? PALE : RED, -n + 1, -n, 0, -size + 7, 0, 0);
      if (j % 2 == 1) line(PALE, .7, 3, -n - 1, 1, -size * .64);
    }
    ring(INK, 0, 0, 0, 15);
    ring(PALE, 0, 0, 0, 13);
    ring(RED, 2, 0, 0, 11);
    // North fleur-de-lis
    poly(PEN, -3, -108, -9, -124, 0, -138, 9, -124, 3, -108);
    for (int j = 0; j < 2; j++) {
      arc(PEN, 2, 0, -110, 12, -134, 26, -117, 13, -114, 19, -123, 9, -121, 4, -108);
      g.scale(-1, 1);
    }
    rect(RED, -7, -110, 14, 3);
    g.setTransform(base);
  }

  static void rock(double x, double y, double h) {
    double w = h * (.55 + .14 * rnd());
    double a = x - h * .07;
    poly(PEN, x - w - 2, y, a - 3, y - h * .94, a, y - h - 3, a + 6, y - .92 * h, x + w + 1, y);
    poly(0xe9bc70, x - w, y, a, y - h, x + w, y);
    poly(0x926039, a, y - h, x + w, y, x + .1 * w, y, x + .04 * w, y - h * .49);
    for (int j = 0; j < 23; j++) {
      double k = .2 + .8 * rnd(), v = y - h + h * k;
      double u = a + (x - a) * k;
      line(INK, .7, u + k * w * .14, v, u + k * w * .76, v + h * .148 * (1 - k));
      line(OCHRE, .65, u - .19 * k * w, v, u - .65 * k * w, v + 5);
    }
    poly(
        PALE,
        a,
        y - h,
        a - .37 * w,
        y - h * .62,
        a - 4,
        y - h * .78,
        a,
        y - h * .68,
        a + 4,
        y - h * .86,
        a + .36 * w,
        y - h * .64);
    for (int i = 0; i < 11; i++) {
      double u = x - w + rnd() * w * 2;
      line(PEN, .95, u, y - 4 * rnd(), u + 7 + rnd() * 5, y - 2 * rnd());
    }
  }

  static void forests(double x, double y, double size, int count) {
    for (int i = 0; i < count; i++) {
      double u = x + (rnd() - .5) * size * 2, v = y + (rnd() - .5) * size * .53;
      double s = 5 + 6 * rnd();
      poly(WATER, u - 5, v, u - 1, v - s, u + 4, v);
      poly(PEN, u - 1, v - s, u + 4, v, u + 1, v - 1);
      line(PEN, .9, u, v - 3, u, v + 3);
      line(PEN, 1, u - 3, v + 3, u + 4, v + 3);
    }
  }

  static void town(int x, int y) {
    for (int i = 0; i < 8; i++) {
      int h = 6 + dice.nextInt(16), u = x - 23 + i * 6, v = y + i % 3 * 2;
      rect(PEN, u, v - h, 9, h);
      rect(PALE, u + 1, v - h, 4, h);
      poly(RED, u - 2, v - h, u + 4, v - h - 7, u + 10, v - h);
      rect(INK, u + 3, v - h + 3, 1, 4);
    }
    line(INK, 2, x - 31, y + 4, x + 33, y + 4);
    rect(INK, x - 8, y - 48, 16, 48);
    rect(PALE, x - 6, y - 46, 8, 45);
    for (int i = 0; i < 4; i++) {
      rect(RED, x - 6, y - 43 + i * 11, 13, 5);
      rect(INK, x - 4, y - 45 + i * 11, 2, 5);
    }
    rect(PEN, x - 9, y - 52, 18, 9);
    rect(0xffeaba, x - 6, y - 52, 9, 5);
    poly(PEN, x - 13, y - 52, x, y - 64, x + 11, y - 52);
    poly(RED, x - 9, y - 53, x, y - 62, x, y - 53);
    line(INK, 1, x, y - 64, x, y - 71);
    poly(RED, x, y - 71, x + 17, y - 67, x, y - 65);
  }

  static void engrave() {
    for (int i = 0; i < 7; i++)
      rock(404 + i * 28, 140 + 15 * sin(i * 1.5), 32 + 12 * rnd() + 17 * cos(2 * i));
    for (int i = 0; i < 5; i++) rock(937 + i * 26, 199 + 13 * sin(i * 2), 23 + 58 * rnd());
    for (int i = 0; i < 5; i++) rock(29 + i * 28, 482 + 7 * sin(i * 1.8), 27 + 30 * rnd());
    for (int i = 0; i < 4; i++) rock(997 + i * 23, 550 - 7 * cos(i), 28 + rnd() * 50);
    rock(1037, 209, 106);
    rock(958, 222, 53);
    rock(1072, 228, 42);
    rock(1004, 233, 67);
    forests(533, 174, 86, 39);
    forests(451, 159, 60, 14);
    forests(637, 194, 65, 19);
    forests(127, 509, 77, 34);
    forests(236, 536, 40, 12);
    forests(55, 422, 31, 10);
    forests(1045, 292, 49, 19);
    forests(938, 518, 28, 11);
    town(156, 459);
    town(489, 215);
    town(1025, 278);
    rose(211, 186, 104);
    for (int i = 0; i < 34; i++) {
      double x = 643 + 316 * rnd(), y = 70 + 64 * rnd();
      arc(
          PEN, 1.3, x, y, x + 5, y - 1, x + 6, y, x + 8, y + 3, x + 9, y, x + 12, y - 3, x + 16,
          y - 2);
    }
  }

  // A sea monster engraved in the margin. Tapered Bezier arms carry suckers and a hatched edge.
  static double phase;

  static void arm(
      double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3) {
    double pulse = phase + x3 * .032;
    x3 += 7 * sin(pulse);
    y3 += 10 * cos(pulse);
    y2 += 13 * cos(pulse - .8);
    x2 += 16 * sin(pulse - .85);
    x1 += 6 * sin(pulse - 1.3);
    y1 += 5 * cos(pulse - 1.6);
    for (int layer = 0; layer < 3; layer++) {
      double lx = x0, ly = y0;
      for (int i = 1; i <= 75; i++) {
        double t = i / 75.,
            v = 1 - t,
            x = v * v * v * x0 + 3 * v * v * t * x1 + 3 * v * t * t * x2 + t * t * t * x3;
        double y = v * v * v * y0 + 3 * v * v * t * y1 + 3 * v * t * t * y2 + t * t * t * y3;
        double d = 27 * pow(v, .78) + 1.6;
        if (layer == 0) line(INK, d + 2.8, lx, ly, x, y);
        if (layer == 1) line(WATER, d, lx, ly, x, y);
        if (layer == 2) {
          double angle = atan2(y - ly, x - lx), u = cos(angle + PI / 2), w = sin(angle + PI / 2);
          if (i % 3 == 0) {
            line(PEN, .7, lx - u * d * .42, ly - w * d * .42, x - u * d * .01, y - w * d * .01);
            ring(PALE, .85, x + u * d * .25, y + w * d * .25, d * .104);
          }
          line(0xe7c582, .72, lx + u * d * .43, ly + w * d * .43, x + u * d * .40, y + w * d * .40);
        }
        lx = x;
        ly = y;
      }
    }
  }

  static void kraken() {
    double x = 216, y = 122 + 2 * sin(phase);
    AffineTransform base = g.getTransform();
    g.translate(x, y);
    for (int j = 0; j < 11; j++) {
      double v = 55 + j * 4, a = 182 - 9 * j;
      ellipse(j % 3 == 0 ? WATER : OCHRE, .7, -16, v, a, 5 + j * .48);
    }
    arm(-19, 8, -160, 50, -120, -97, -179, -31);
    arm(27, 20, 130, -75, 89, 81, 191, -70);
    arm(30, 13, 103, 50, 75, 111, 165, 39);
    arm(-21, 7, -17, 139, -174, -17, -201, 32);
    arm(-4, 19, -3, 110, -114, 74, -72, 50);
    arm(32, 11, 61, 24, 73, -113, 122, -65);
    ellipse(PEN, 0, 1, -44, 47, 59);
    ellipse(0x42746c, 0, 0, -44, 45, 58);
    for (int i = -40; i < 45; i += 3) {
      double v = sqrt(1 - pow(i / 46., 2));
      arc(i < 0 ? 0xb1b88a : INK, .76, i * .74, -44 - 55 * v, i + 14, -64, i - 13, -18, i * .92, 1);
    }
    for (int i = 0; i < 49; i++) {
      double u = (rnd() - .5) * 57, v = -85 + 51 * rnd();
      ring(i % 2 == 0 ? PALE : PEN, .78, u, v, rnd() * 2.7);
    }
    for (int k = -1; k <= 1; k += 2) {
      ellipse(PEN, 0, k * 23, -11, 16, 20);
      ellipse(PALE, 0, k * 23, -11, 13, 16);
      ellipse(INK, 0, k * 21 - 2 * cos(phase), -7 - 4 * sin(phase), 8, 12);
      ring(PALE, 0, k * 23, -13, 3);
      line(INK, 4, k * 4, -13, k * 41, -35);
      line(0xadab72, 2, k * 4, -19, k * 41, -40);
    }
    arm(17, 18, 45, 60, 128, 91, 75, 99);

    arm(4, 11, 31, 48, 7, 109, -38, 98);
    g.setTransform(base);
  }

  static void edges() {
    for (int j = 0; j < 4; j++) {
      int len = j % 2 == 0 ? W : H;
      line(INK, 1, 13, 13, len - 13, 13);
      line(INK, 2, 19, 19, len - 19, 19);
      line(INK, 1, 29, 29, len - 29, 29);
      for (int i = 32; i < len - 29; i += 17) {
        rect(((i - 32) / 17 + j) % 2 == 0 ? PEN : PALE, i, 20, 17, 8);
        for (int k = 1; k < 4; k++) line(INK, 1, i + k * 4, 30, i + k * 4, 32);
        line(INK, 1, i, 30, i, 36);
      }
      ring(INK, 0, 24, 24, 11);
      ring(PALE, 1, 24, 24, 8);
      ring(RED, 0, 24, 24, 5);
      g.translate(len, 0);
      g.rotate(PI / 2);
    }
    alpha(.16);
    for (int i = 0; i < 28; i++) {
      int x = (int) (rnd() * W), y = (int) (rnd() * H);
      double radius = 1 + pow(rnd(), 3) * 49;
      ellipse(PEN, .6, x, y, radius, radius * .91);
      ellipse(PEN, .3, x + .46, y + .19, radius * 1.04, radius * .92);
    }
    for (int i = 0; i < 380; i++)
      line(PEN, rnd() * .72, rnd() * W, rnd() * H, 544 + rnd() * 43, 276 + rnd() * 48);
    alpha(1);
    for (int y = 0; y < H; y++)
      for (int x = 0; x < W; x++) {
        double grain = rnd() - .48;
        int col = page.getRGB(x, y);
        double pleat = sin((x + 1.5 * sin(y * .016)) * PI / 288);
        double fold = sin((y + 2.1 * cos(x * .019)) * PI / 324);
        double f = abs(pleat) < .21 ? signum(pleat) * exp(-abs(pleat) * 22) * .35 : 0;
        f += signum(fold) * exp(-abs(fold) * 28) * .33;
        double texture = f + grain * .12 + (n(x / 17., y / 29.) - .5) * .078;
        if (noise(x, y) % 219 == 1) texture -= .35 * rnd();
        col = mix(col, texture > 0 ? 0xffe9ae : PEN, abs(texture));
        page.setRGB(x, y, col);
      }
  }

  static void cutter() {
    // The chart marker fits in a 144 x 128 cell.
    rect(PEN, 37, 27, 3, 70);
    rect(INK, 72, 9, 3, 88);
    rect(PEN, 107, 39, 2, 59);
    line(INK, 1, 4, 96, 74, 13);
    line(INK, 1, 2, 85, 73, 12);
    line(INK, 1, 73, 12, 132, 94);
    line(INK, 2, 5, 80, 84, 104);
    for (int j = 0; j < 3; j++) {
      int x = new int[] {36, 73, 107}[j], y = new int[] {33, 15, 43}[j];
      poly(RED, x, y - 6, x + 24, y - 6, x + 17, y - 1, x + 21, y + 3, x, y + 2);
      for (int k = 0; k < 2; k++) {
        double v = y + 8 + (j == 1 ? 32 : 21) * k,
            h = j == 1 ? 32 : 21,
            a = (k == 0 ? 14 : 17) + (j == 1 ? 4 : 0);
        double[] sail = {
          x - a,
          v,
          x - a - 13,
          v + h * .56,
          x - a + 1,
          v + h,
          x - a + 1,
          v + h,
          x - 2,
          v + h - 8,
          x + a - 7,
          v + h,
          x + a,
          v + h,
          x + a - 7,
          v + h - 12,
          x + a - 5,
          v + h * .36,
          x + a,
          v,
          x + a,
          v,
          x,
          v + 3,
          x - a,
          v
        };
        arc(PALE, 0, sail);
        arc(INK, 1.6, sail);
        for (int i = 0; i < 6; i++) {
          double u = x - a + i * 2;
          arc(OCHRE, .8, u, v + 4, u - 6, v + h * .39, u - 4, v + h * .7, u + 2, v + h - 3);
        }
        if (j == 1 && k == 1) {
          line(RED, 5, x - 1, v + 6, x - 1, v + 23);
          line(RED, 4, x - 8, v + 13, x + 6, v + 13);
        }
      }
    }
    poly(INK, 13, 86, 45, 94, 95, 94, 115, 86, 135, 86, 127, 106, 113, 111, 50, 111);
    line(PALE, 2, 32, 96, 74, 100);
    line(PALE, 2, 74, 100, 125, 94);
    line(RED, 3, 53, 107, 116, 106);
    for (int u = 58; u < 116; u += 7) rect(PALE, u, 102, 3, 2);
    for (int i = 0; i < 14; i++) {
      double x = 13 + 101 * rnd(), y = 113 + 5 * rnd();
      line(WATER, 1, x, y, x + 17, y);
    }
  }

  static void seal() {
    // A wax impression with a raised anchor.
    AffineTransform base = g.getTransform();
    g.translate(74, 74);
    int wax = 0x992922, sh = 0x571c21, hi = 0xff9355;
    for (int i = 0; i < 52; i++) {
      double k = i * PI / 26, r = 49 + rnd() * 9;
      ring(sh, 0, r * cos(k), r * sin(k) + 4, 9 + rnd() * 5);
      ring(wax, 0, r * cos(k), r * sin(k), 8 + rnd() * 5);
      ring(0xca4933, 0, r * cos(k), r * sin(k), 5);
    }
    ring(RED, 0, 0, 0, 54);
    ring(sh, 6, 0, 0, 50);
    ring(hi, 3, 0, -1, 52);
    ring(wax, 0, 0, 0, 46);
    ring(0xe55b32, 2, 0, 0, 42);
    for (int k = 0; k < 32; k++) {
      double f = k * PI / 16;
      ring(hi, 0, 44 * cos(f), 44 * sin(f), 1.6);
    }
    for (int i = 0; i < 2; i++) {
      int c = i == 0 ? sh : 0xff9859;
      g.translate(-1, -2);
      ring(c, 5, 0, -21, 8);
      line(c, 5, 0, -13, 0, 28);
      line(c, 4, -14, -9, 14, -9);
      arc(c, 5, -26, 4, -21, 18, -11, 22, 0, 26, 12, 22, 21, 18, 26, 4);
      for (int k = 0; k < 2; k++) {
        poly(c, 30, -2, 17, 8, 31, 13);
        g.scale(-1, 1);
      }
    }
    g.setTransform(base);
  }

  static void title() {
    // A serif inscription constructed with a broad pen for this cartouche.
    for (int layer = 0; layer < 2; layer++) {
      int col = layer == 0 ? 0xd19957 : INK;
      AffineTransform original = g.getTransform();
      if (layer == 0) g.translate(1.5, 2.5);
      for (char key : "TIDEBREAK".toCharArray()) {
        double stem = key == 'T' ? 24 : key == 'I' ? 12 : 5;
        if (key != 'A') {
          line(col, 7, stem, 0, stem, 64);
          line(col, 2.4, stem - 8, 0, stem + 9, 0);
          line(col, 2.4, stem - 8, 64, stem + 9, 64);
        }
        switch (key) {
          case 'T':
            line(col, 4, 0, 0, 47, 0);
            line(col, 2, 0, 0, 0, 12);
            line(col, 2, 47, 0, 47, 12);
            break;
          case 'D':
            arc(col, 6, 6, 0, 44, -1, 44, 15, 44, 32, 44, 49, 39, 65, 6, 64);
            break;
          case 'E':
            for (int j = 0; j < 3; j++) {
              int v = j * 32, u = j == 1 ? 34 : 41;
              line(col, 4, 5, v, u, v);
              line(col, 2.5, u, v + (j == 0 ? 0 : -9), u, v + (j == 2 ? 0 : 9));
            }
            break;
          case 'B':
          case 'R':
            arc(col, 5, 7, 0, 29, -2, 40, 4, 40, 16, 40, 28, 30, 32, 7, 32);
            if (key == 'B') arc(col, 5, 9, 32, 34, 30, 42, 36, 42, 49, 42, 61, 30, 65, 7, 64);
            else {
              line(col, 6, 25, 32, 43, 63);
              line(col, 2, 37, 64, 50, 64);
            }
            break;
          case 'A':
            line(col, 3, -2, 64, 21, -2);
            line(col, 7, 22, 1, 45, 64);
            line(col, 3, 5, 41, 36, 41);
            line(col, 2.4, -8, 64, 7, 64);
            line(col, 2.4, 35, 64, 52, 64);
            break;
          case 'K':
            line(col, 3, 6, 37, 41, 0);
            line(col, 7, 20, 24, 44, 63);
            line(col, 2.4, 31, 0, 48, 0);
            line(col, 2.4, 34, 64, 51, 64);
            break;
        }
        g.translate(key == 'I' ? 42 : 66, 0);
      }
      g.setTransform(original);
    }
  }

  static void scroll() {
    for (int j = 0; j < 2; j++) {
      poly(INK, 13, 20, 195, 48, 176, 224, 15, 213, 56, 124);
      poly(0xb77739, 18, 25, 195, 48, 176, 220, 20, 209, 60, 124);
      for (int i = 0; i < 17; i++) line(PEN, .74, 70 + i * 4, 43, 72 + i * 5, 214);
      g.translate(880, 0);
      g.scale(-1, 1);
    }
    for (int j = 0; j < 2; j++) {
      int u = j == 0 ? 5 : 9;
      rect(j == 0 ? INK : PALE, 87 + u, 18 + u, 706 - 2 * u, 223 - 2 * u);
    }
    for (int j = 0; j < 8; j++) {
      int x = 100 + j * 2;
      rect(
          j == 0 ? INK : j == 2 ? RED : j == 6 ? 0xeecb80 : PAPER,
          x,
          32 + j * 2,
          880 - 2 * x,
          198 - 4 * j);
    }
    rect(PALE, 114, 46, 652, 170);
    rect(OCHRE, 175, 161, 530, 1);
    rect(OCHRE, 175, 165, 530, 1);
    for (int i = 0; i < 4900; i++) {
      double x = 115 + rnd() * 647, y = 48 + rnd() * 165;
      alpha(.04 + rnd() * .12);
      line(PEN, .57, x, y, x + rnd() * 3, y + .4);
    }
    alpha(1);
    g.translate(175, 77);
    title();
  }

  static void bank() throws Exception {
    BufferedImage details = new BufferedImage(1728, 992, BufferedImage.TYPE_INT_ARGB);
    for (int i = 0; i < 12; i++) {
      render(details);
      g.translate(i % 4 * 432, i / 4 * 244);
      g.clipRect(0, 0, 432, 244);
      phase = i * PI / 6;
      kraken();
      g.dispose();
    }
    render(details);
    g.translate(144, 732);
    g.scale(-1, 1);
    cutter();
    g.dispose();
    render(details);
    g.translate(144, 732);
    seal();
    g.dispose();
    render(details);
    g.translate(304, 732);
    scroll();
    g.dispose();
    ImageIO.write(details, "png", new File("app/src/main/assets/engravings.png"));
  }

  public static void main(String[] args) throws Exception {
    render(page);
    paper();
    engrave();
    edges();
    g.dispose();
    ImageIO.write(page, "png", new File("app/src/main/assets/journal.png"));
    bank();
  }
}
