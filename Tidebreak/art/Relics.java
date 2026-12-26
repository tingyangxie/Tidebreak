import static java.lang.Math.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Offline, integer-grid illustrations for the moonlit salvage voyage. JDK 17. */
public class Relics {
  static final int S = 48;
  final BufferedImage atlas = new BufferedImage(4 * S, 2 * S, BufferedImage.TYPE_INT_ARGB);
  Graphics2D g;
  static final int INK = 0x111327,
      NAVY = 0x1b2846,
      NIGHT = 0x223956,
      BRONZE = 0x71302c,
      COPPER = 0xb14f29,
      OCHRE = 0xd77626,
      GOLD = 0xf8aa35,
      LIGHT = 0xffdf70,
      CREAM = 0xfff7c7,
      WHITE = 0xf3ffff,
      TEAL = 0x087991,
      AQUA = 0x23ced3,
      ICE = 0x9ffff0;

  void tile(int id) {
    if (g != null) g.dispose();
    g = atlas.getSubimage(id % 4 * S, id / 4 * S, S, S).createGraphics();
  }

  void rect(int c, int x, int y, int w, int h) {
    g.setColor(new Color(c));
    g.fillRect(x, y, w, h);
  }

  void path(int c, int... p) {
    g.setColor(new Color(c));
    for (int i = 2; i < p.length; i += 2) g.drawLine(p[i - 2], p[i - 1], p[i], p[i + 1]);
  }

  void poly(int c, int... p) {
    java.awt.Polygon shape = new java.awt.Polygon();
    for (int i = 0; i < p.length; i += 2) shape.addPoint(p[i], p[i + 1]);
    g.setColor(new Color(c));
    g.fillPolygon(shape);
    g.drawPolygon(shape);
  }

  void oval(int color, int x, int y, int rx, int ry) {
    for (int j = -ry; j <= ry; j++) {
      int r = (int) floor((rx + .28) * sqrt(1 - pow(j / (ry + .28), 2)));
      rect(color, x - r, y + j, 2 * r + 1, 1);
    }
  }

  void spark(int x, int y, int r, int c) {
    rect(c, x - r, y, 2 * r + 1, 1);
    rect(c, x, y - r, 1, 2 * r + 1);
    if (r >= 3) rect(c, x - 1, y - 1, 3, 3);
    rect(WHITE, x, y, 1, 1);
  }

  // A gilded pivot with a blue glass inset.
  void pin(int x, int y, int r) {
    oval(INK, x, y, r + 1, r + 1);
    oval(OCHRE, x, y, r, r);
    oval(LIGHT, x, y - 1, r - 1, r - 1);
    if (r >= 3) {
      oval(NAVY, x, y, r - 2, r - 2);
      rect(AQUA, x, y, 2, 2);
    }
    rect(CREAM, x - 1, y - 1, 1, 1);
  }

  void sextant() {
    tile(0);
    // The engraved limb spans sixty degrees around the upper pivot.
    poly(INK, 22, 7, 25, 7, 43, 32, 43, 36, 34, 41, 25, 42, 14, 41, 5, 36, 4, 32);
    poly(BRONZE, 22, 9, 25, 9, 42, 33, 41, 35, 33, 39, 25, 41, 15, 40, 6, 35, 5, 33);
    poly(GOLD, 22, 9, 25, 9, 41, 32, 34, 36, 23, 38, 14, 36, 6, 33);
    poly(LIGHT, 22, 9, 23, 10, 9, 33, 6, 33);
    poly(OCHRE, 23, 10, 27, 14, 39, 33, 33, 32);
    poly(LIGHT, 25, 10, 26, 12, 40, 32, 37, 31);
    // Cut out the frame, retaining a dark inner bevel.
    poly(INK, 23, 13, 36, 32, 30, 35, 22, 36, 12, 33, 11, 31);
    g.setComposite(java.awt.AlphaComposite.Clear);
    poly(INK, 23, 15, 34, 31, 29, 33, 22, 34, 13, 32, 13, 30);
    g.setComposite(java.awt.AlphaComposite.SrcOver);
    path(CREAM, 6, 32, 13, 35, 21, 37, 29, 36, 36, 34, 40, 32);
    for (int i = -6; i <= 6; i++) {
      double a = i * PI / 34;
      int d = i % 3 == 0 ? 3 : 2;
      int x = 23 + (int) round(sin(a) * 29), y = 8 + (int) round(cos(a) * 29);
      path(BRONZE, x, y, x + (int) round(sin(a) * d), y + (int) round(cos(a) * d));
    }
    path(LIGHT, 6, 35, 15, 39, 23, 40, 32, 39, 41, 35);
    // Strut, index arm, and thumb wheel.
    poly(INK, 10, 22, 35, 25, 37, 29, 8, 26);
    path(GOLD, 11, 24, 35, 26);
    path(LIGHT, 11, 23, 34, 25);
    poly(INK, 21, 9, 24, 8, 32, 39, 31, 43, 27, 43, 27, 39);
    poly(OCHRE, 22, 11, 24, 10, 31, 39, 28, 39);
    path(CREAM, 23, 12, 29, 38);
    rect(LIGHT, 27, 40, 5, 2);
    rect(OCHRE, 30, 40, 2, 2);
    // Angled telescope and horizon mirror.
    poly(
        INK, 4, 12, 5, 7, 9, 7, 10, 9, 22, 13, 24, 12, 29, 13, 26, 22, 21, 21, 20, 19, 9, 15, 8, 16,
        4, 15);
    poly(OCHRE, 6, 10, 8, 9, 25, 15, 24, 19, 6, 13);
    path(LIGHT, 7, 10, 24, 16);
    path(CREAM, 10, 11, 16, 13);
    poly(BRONZE, 14, 11, 16, 11, 14, 17, 12, 16);
    poly(GOLD, 14, 11, 15, 11, 14, 16, 13, 16);
    path(CREAM, 6, 8, 5, 13, 6, 14);
    path(GOLD, 7, 8, 6, 14);
    poly(GOLD, 23, 13, 28, 14, 25, 21, 21, 20);
    poly(TEAL, 25, 15, 27, 15, 25, 19, 23, 19);
    rect(ICE, 25, 15, 2, 2);
    poly(INK, 30, 15, 38, 11, 42, 20, 34, 24);
    poly(OCHRE, 31, 15, 38, 12, 41, 20, 34, 23);
    poly(TEAL, 33, 16, 37, 14, 39, 19, 35, 21);
    path(ICE, 34, 16, 37, 15, 35, 19);
    pin(23, 9, 4);
    pin(12, 25, 2);
    pin(34, 27, 2);
    spark(17, 37, 2, CREAM);
    spark(36, 7, 3, LIGHT);
  }

  void pearl() {
    tile(1);
    int plum = 0x492453, pink = 0xef8bcc, mauve = 0x975baa, peach = 0xffc6db, rose = 0xbc61a0;
    // A fan of fluted, interlocking scallops.
    poly(
        INK, 5, 23, 4, 13, 8, 8, 15, 8, 20, 4, 27, 4, 32, 8, 38, 8, 43, 13, 42, 23, 32, 33, 16, 33);
    int[] top = {14, 10, 9, 6, 9, 10, 14};
    for (int j : new int[] {0, 6, 1, 5, 2, 4, 3}) {
      int x = 9 + j * 5, y = top[j], r = j == 3 ? 6 : 5;
      poly(plum, x - r, y + 3, x + r, y + 3, 28, 33, 19, 33);
      oval(INK, x, y + 3, r, r);
      oval(rose, x, y + 3, r - 1, r - 1);
      poly(mauve, x - r + 1, y + 4, x + r - 1, y + 4, 25, 31, 22, 31);
      poly(pink, x - r + 1, y + 2, x - 1, y, 23, 28);
      oval(peach, x - 1, y + 2, r - 3, r - 3);
      path(pink, x - 1, y + 3, 23, 26);
    }
    oval(INK, 23, 29, 20, 10);
    oval(mauve, 23, 28, 19, 9);
    oval(plum, 23, 28, 17, 7);
    oval(0x271f4d, 23, 27, 15, 6);
    // Pearl with a cool rim and a reflected lilac shadow.
    oval(0x281a4a, 23, 24, 11, 11);
    int[] sphere = {0x794c9c, 0x995ac1, 0xb585dc, 0xafbcf3, 0x9cdff2, 0xd4fbff, 0xffedfa, 0xfffdf3};
    for (int j = -10; j <= 10; j++)
      for (int i = -10; i <= 10; i++) {
        double r = hypot(i, j) / 10.3;
        if (r > 1) continue;
        double f = sqrt(1 - r * r) * .83 - (i + j) * .032;
        if (r > .85 && j > 1) f += .39;
        int k = max(0, min(sphere.length - 1, (int) (f * 7.8)));
        rect(sphere[k], 23 + i, 24 + j, 1, 1);
      }
    oval(WHITE, 19, 20, 3, 2);
    rect(WHITE, 22, 17, 3, 2);
    // Fluted foreground lip and hinge.
    poly(
        INK, 3, 25, 7, 26, 11, 30, 17, 32, 30, 32, 36, 29, 40, 25, 43, 25, 42, 33, 36, 38, 28, 42,
        18, 42, 10, 38, 4, 32);
    poly(
        rose, 5, 27, 12, 32, 18, 34, 29, 34, 36, 31, 42, 27, 40, 33, 35, 37, 28, 41, 18, 41, 9, 36,
        5, 31);
    path(peach, 5, 27, 12, 32, 18, 34, 29, 34, 36, 31, 41, 27);
    path(pink, 6, 29, 12, 33, 18, 35, 29, 35, 36, 32, 41, 29);
    for (int i = -2; i <= 2; i++) {
      int x = 23 + i * 7, y = 35 - abs(i) * 2;
      path(plum, x + 2, y + 1, 23 + i * 4, 41 - abs(i) * 2);
      path(peach, x, y, 22 + i * 4, 39 - abs(i));
    }
    spark(35, 13, 3, CREAM);
    spark(8, 22, 2, WHITE);
  }

  void gem(int x, int y, int rx, int ry) {
    int deep = 0x063842, mid = 0x00816d, green = 0x00cc88, mint = 0x65ffad;
    poly(INK, x - rx - 1, y, x, y - ry - 1, x + rx + 1, y, x, y + ry + 1);
    poly(deep, x - rx, y, x, y - ry, x + rx, y, x, y + ry);
    poly(mid, x - rx + 1, y, x, y - ry + 1, x + rx - 1, y, x, y + ry - 1);
    poly(green, x - rx + 1, y, x, y - ry + 1, x + rx - 1, y);
    poly(mint, x - rx + 1, y, x, y - ry + 1, x, y - 1);
    path(green, x, y + ry - 1, x + rx - 1, y);
    if (ry > 5) poly(deep, x - 2, y, x, y - 3, x + 3, y, x, y + 4);
    rect(WHITE, x - 1, y - ry + 1, 2, 2);
  }

  void crown() {
    tile(2);
    poly(
        INK, 4, 15, 11, 20, 14, 9, 20, 16, 24, 5, 29, 16, 35, 9, 37, 20, 43, 15, 39, 36, 31, 41, 16,
        41, 8, 36);
    poly(BRONZE, 7, 20, 13, 23, 14, 11, 21, 20, 28, 21, 34, 11, 36, 23, 40, 20, 38, 36, 9, 36);
    path(GOLD, 12, 23, 14, 11, 20, 20);
    path(GOLD, 28, 21, 34, 11, 36, 22);
    oval(0x024747, 24, 24, 14, 8);
    oval(0x008065, 22, 22, 11, 6);
    poly(INK, 4, 14, 15, 22, 24, 7, 33, 22, 43, 14, 39, 35, 32, 40, 16, 40, 8, 35);
    poly(GOLD, 5, 16, 15, 24, 24, 9, 33, 24, 42, 16, 38, 34, 31, 39, 16, 39, 9, 34);
    poly(OCHRE, 24, 10, 33, 25, 41, 18, 38, 33, 25, 37);
    path(CREAM, 6, 17, 15, 24, 23, 11);
    path(LIGHT, 25, 13, 32, 25, 41, 17);
    path(BRONZE, 7, 27, 15, 31, 24, 32, 33, 31, 40, 27);
    path(LIGHT, 7, 26, 15, 30, 24, 31, 33, 30, 40, 26);
    poly(INK, 8, 31, 16, 34, 31, 34, 39, 31, 39, 37, 31, 41, 16, 41, 8, 37);
    poly(COPPER, 9, 32, 16, 35, 31, 35, 38, 32, 38, 36, 31, 40, 16, 40, 9, 36);
    path(LIGHT, 9, 32, 16, 35, 31, 35, 38, 32);
    path(GOLD, 9, 35, 16, 38, 31, 38, 38, 35);
    for (int i = 0; i < 6; i++) rect(CREAM, 13 + i * 4, i == 0 || i == 5 ? 35 : 36, 2, 2);
    for (int x : new int[] {6, 14, 34, 41}) {
      int y = x == 14 || x == 34 ? 10 : 15;
      oval(INK, x, y, 3, 3);
      oval(GOLD, x, y, 2, 2);
      rect(CREAM, x - 1, y - 1, 2, 2);
    }
    path(INK, 10, 38, 17, 42, 31, 42, 39, 37);
    path(GOLD, 11, 37, 18, 40, 30, 40, 37, 37);
    gem(11, 26, 3, 4);
    gem(36, 26, 3, 4);
    poly(LIGHT, 14, 24, 24, 10, 34, 24, 24, 36);
    gem(24, 24, 8, 10);
    pin(24, 7, 3);
    spark(28, 14, 3, CREAM);
    spark(9, 32, 2, WHITE);
  }

  void buoy(boolean salvage) {
    tile(salvage ? 3 : 4);
    int shadow = salvage ? BRONZE : 0x22476b,
        mid = salvage ? OCHRE : 0x2188a6,
        body = salvage ? GOLD : AQUA,
        lit = salvage ? LIGHT : ICE;
    // A broken ring of wavelets and a warm/cool reflection.
    path(TEAL, 3, 34, 9, 38, 20, 40, 31, 40, 41, 37, 44, 34);
    path(ICE, 4, 33, 6, 36, 12, 37);
    path(AQUA, 35, 38, 41, 36, 42, 34);
    rect(body, 18, 41, 9, 1);
    rect(lit, 22, 43, 5, 1);
    rect(ICE, 9, 40, 5, 1);
    oval(INK, 24, 31, 17, 7);
    oval(shadow, 24, 31, 15, 5);
    oval(INK, 24, 29, 17, 6);
    oval(mid, 24, 29, 16, 5);
    oval(body, 22, 28, 13, 4);
    path(lit, 10, 28, 12, 30, 15, 31, 25, 32);
    for (int x = 14; x < 36; x += 9) rect(INK, x, 33, 3, 3);
    poly(INK, 13, 28, 17, 15, 31, 15, 35, 28, 30, 31, 18, 31);
    poly(shadow, 15, 28, 18, 17, 30, 17, 33, 28, 29, 30, 19, 30);
    poly(body, 16, 28, 19, 17, 27, 17, 28, 30, 20, 30);
    poly(lit, 17, 28, 20, 17, 22, 17, 21, 29);
    poly(WHITE, 17, 21, 22, 22, 31, 21, 32, 25, 23, 26, 16, 25);
    rect(lit, 28, 22, 3, 3);
    oval(INK, 24, 16, 9, 3);
    oval(mid, 24, 15, 8, 2);
    oval(lit, 23, 14, 7, 1);
    if (salvage) {
      rect(INK, 20, 4, 4, 12);
      rect(GOLD, 21, 5, 2, 10);
      poly(INK, 22, 5, 29, 3, 35, 5, 41, 4, 38, 9, 41, 13, 35, 14, 29, 12, 22, 14);
      poly(GOLD, 23, 6, 29, 4, 35, 6, 39, 5, 36, 9, 39, 12, 35, 13, 29, 11, 23, 13);
      poly(LIGHT, 24, 6, 29, 4, 31, 5, 28, 11, 24, 12);
      poly(COPPER, 35, 6, 37, 6, 35, 9, 37, 12, 34, 12);
      spark(12, 11, 4, CREAM);
    } else {
      rect(INK, 18, 8, 12, 8);
      rect(ICE, 20, 8, 8, 6);
      rect(WHITE, 21, 8, 4, 6);
      rect(AQUA, 26, 8, 2, 6);
      rect(INK, 16, 7, 16, 3);
      poly(INK, 16, 7, 22, 3, 26, 3, 31, 7);
      poly(ICE, 19, 7, 22, 4, 25, 4, 29, 7);
    }
  }

  void helmet() {
    tile(5);
    // Copper shell, shoulder plate, and hose coupling.
    oval(INK, 24, 35, 18, 8);
    oval(BRONZE, 24, 34, 17, 7);
    oval(GOLD, 24, 33, 16, 6);
    oval(COPPER, 25, 32, 15, 6);
    oval(INK, 24, 30, 15, 6);
    rect(INK, 17, 5, 12, 8);
    rect(OCHRE, 19, 6, 8, 5);
    rect(LIGHT, 19, 6, 5, 2);
    oval(INK, 24, 21, 16, 15);
    oval(BRONZE, 24, 21, 15, 14);
    oval(OCHRE, 23, 20, 14, 13);
    oval(GOLD, 21, 17, 11, 9);
    oval(LIGHT, 20, 13, 7, 4);
    for (int x : new int[] {8, 39}) {
      oval(INK, x, 23, 5, 8);
      oval(BRONZE, x, 23, 4, 7);
      rect(GOLD, x - 2, 18, 5, 9);
      rect(LIGHT, x - 2, 19, 2, 7);
      rect(COPPER, x - 3, 20, 7, 2);
      rect(COPPER, x - 3, 24, 7, 2);
    }
    oval(INK, 23, 23, 13, 13);
    oval(COPPER, 23, 23, 12, 12);
    oval(GOLD, 22, 22, 11, 11);
    oval(LIGHT, 21, 21, 10, 10);
    oval(INK, 23, 23, 9, 9);
    oval(TEAL, 23, 23, 8, 8);
    oval(NAVY, 24, 25, 7, 6);
    oval(AQUA, 20, 19, 4, 2);
    for (int x : new int[] {19, 25}) {
      path(BRONZE, x, 15, x + 2, 31);
      path(GOLD, x + 1, 15, x + 3, 31);
    }
    path(BRONZE, 14, 24, 32, 22);
    path(LIGHT, 14, 23, 32, 21);
    for (int i = 0; i < 8; i++) {
      double a = i * PI / 4;
      rect(
          i < 3 ? LIGHT : OCHRE,
          22 + (int) round(cos(a) * 11),
          22 + (int) round(sin(a) * 11),
          2,
          2);
    }
    spark(17, 17, 2, WHITE);
    rect(LIGHT, 18, 38, 9, 1);
  }

  void chest() {
    tile(6);
    poly(INK, 5, 21, 5, 11, 10, 5, 36, 5, 41, 11, 41, 21);
    rect(OCHRE, 11, 6, 25, 2);
    poly(GOLD, 7, 20, 7, 11, 11, 8, 35, 8, 39, 11, 39, 20);
    rect(BRONZE, 9, 10, 29, 10);
    rect(INK, 10, 13, 26, 7);
    rect(LIGHT, 12, 7, 21, 2);
    rect(CREAM, 14, 7, 6, 1);
    rect(INK, 6, 37, 10, 6);
    rect(INK, 31, 37, 10, 6);
    rect(COPPER, 8, 40, 6, 2);
    rect(COPPER, 33, 40, 6, 2);
    rect(INK, 4, 21, 39, 16);
    rect(INK, 6, 37, 35, 4);
    rect(COPPER, 6, 23, 35, 14);
    for (int y : new int[] {27, 32, 37}) {
      rect(BRONZE, 6, y, 35, 2);
      rect(OCHRE, 6, y - 1, 33, 1);
    }
    for (int i = 0; i < 30; i++) {
      int x = 8 + (i * 11) % 31, y = 15 + abs(23 - x) / 3 + i / 5;
      oval(BRONZE, x, y, 3, 2);
      oval(i % 2 == 0 ? LIGHT : GOLD, x, y - 1, 3, 1);
      rect(CREAM, x - 1, y - 2, 3, 1);
    }
    gem(16, 17, 3, 4);
    gem(31, 21, 3, 4);
    rect(INK, 4, 23, 39, 4);
    rect(GOLD, 5, 23, 37, 2);
    rect(LIGHT, 6, 23, 25, 1);
    for (int x : new int[] {8, 34}) {
      rect(BRONZE, x - 1, 25, 6, 14);
      rect(GOLD, x, 24, 4, 15);
      rect(LIGHT, x, 25, 2, 12);
      rect(COPPER, x + 1, 27, 2, 2);
      rect(COPPER, x + 1, 34, 2, 2);
    }
    rect(INK, 18, 23, 11, 11);
    rect(GOLD, 19, 24, 9, 9);
    rect(LIGHT, 19, 24, 8, 2);
    oval(INK, 23, 28, 2, 2);
    rect(INK, 22, 28, 3, 4);
    spark(27, 12, 3, CREAM);
    spark(41, 16, 3, LIGHT);
  }

  void lantern() {
    tile(7);
    oval(INK, 23, 12, 9, 9);
    oval(GOLD, 23, 12, 8, 8);
    oval(BRONZE, 23, 12, 7, 7);
    g.setComposite(java.awt.AlphaComposite.Clear);
    oval(INK, 23, 12, 6, 6);
    g.setComposite(java.awt.AlphaComposite.SrcOver);
    oval(INK, 23, 38, 15, 5);
    oval(BRONZE, 23, 38, 14, 4);
    oval(GOLD, 23, 37, 13, 3);
    oval(INK, 23, 36, 12, 3);
    poly(INK, 9, 17, 37, 17, 35, 36, 23, 38, 11, 36);
    poly(OCHRE, 11, 19, 35, 19, 33, 34, 23, 36, 13, 34);
    oval(0xff822c, 23, 27, 9, 8);
    oval(GOLD, 23, 28, 8, 7);
    poly(LIGHT, 17, 30, 20, 26, 21, 29, 25, 20, 29, 30, 25, 35, 20, 35);
    oval(CREAM, 23, 31, 3, 4);
    oval(WHITE, 23, 32, 2, 3);
    for (int x : new int[] {12, 32}) {
      rect(BRONZE, x, 19, 3, 17);
      rect(LIGHT, x, 20, 1, 15);
    }
    path(BRONZE, 12, 20, 19, 35, 25, 35, 33, 20);
    poly(INK, 6, 19, 9, 15, 17, 12, 18, 9, 28, 9, 30, 12, 38, 16, 40, 20, 24, 22, 6, 20);
    poly(COPPER, 9, 18, 17, 13, 19, 10, 27, 10, 29, 13, 37, 18, 23, 20);
    poly(GOLD, 9, 18, 17, 13, 19, 10, 24, 10, 21, 15, 18, 19);
    path(LIGHT, 9, 18, 17, 13, 19, 11);
    path(LIGHT, 9, 19, 22, 20, 36, 18);
    rect(INK, 18, 12, 11, 2);
    rect(LIGHT, 18, 12, 6, 1);
    spark(40, 28, 3, LIGHT);
    spark(6, 31, 3, CREAM);
  }

  public static void main(String[] args) throws Exception {
    System.setProperty("java.awt.headless", "true");
    Relics r = new Relics();
    r.sextant();
    r.pearl();
    r.crown();
    r.buoy(true);
    r.buoy(false);
    r.helmet();
    r.chest();
    r.lantern();
    r.g.dispose();
    ImageIO.write(r.atlas, "png", new File("app/src/main/assets/relics.png"));
  }
}
