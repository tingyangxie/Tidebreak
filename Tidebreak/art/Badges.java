import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Pixel cut brass and enamel symbols, plus their ink silhouettes for light buttons. */
public class Badges {
  static final int O = 0x092231,
      D = 0xac6436,
      G = 0xefab45,
      L = 0xffd878,
      W = 0xffefbe,
      P = 0xfff9de,
      B = 0x197a8c,
      T = 0x44c9c1,
      C = 0xa0fff1,
      R = 0xf27056;
  static BufferedImage tile;
  static Graphics2D g;

  static void ink(int n) {
    g.setColor(new Color(n));
  }

  static void b(int c, int x, int y, int w, int h) {
    ink(c);
    g.fillRect(x, y, w, h);
  }

  static void l(int c, int x, int y, int u, int v) {
    ink(c);
    g.drawLine(x, y, u, v);
  }

  static void p(int color, int... xy) {
    Polygon shape = new Polygon();
    for (int k = 0; k < xy.length; k += 2) shape.addPoint(xy[k], xy[k + 1]);
    ink(color);
    g.fillPolygon(shape);
  }

  static void disc(int color, int x, int y, int radius) {
    ink(color);
    for (int j = -radius; j <= radius; j++) {
      int u = (int) sqrt(radius * radius + .5 - j * j);
      g.fillRect(x - u, y + j, 2 * u + 1, 1);
    }
  }

  static void sun(int x, int y, int rays, int radius, int hole) {
    for (int k = 0; k < rays; k++) {
      double a = k * PI * 2 / rays;
      b(
          k < rays / 2 ? G : L,
          x + (int) round(cos(a) * radius) - 2,
          y + (int) round(sin(a) * radius) - 2,
          5,
          5);
    }
    disc(D, x, y + 1, radius - 1);
    disc(L, x, y, radius - 1);
    disc(O, x, y, hole);
    disc(G, x, y, hole - 2);
  }

  static void star(int x, int y, int radius) {
    int[] pos = new int[20];
    for (int i = 0; i < 10; i++) {
      double a = PI * i / 5 - PI / 2, r = i % 2 == 0 ? radius : radius * .51;
      pos[2 * i] = x + (int) round(cos(a) * r);
      pos[2 * i + 1] = y + (int) round(sin(a) * r);
    }
    p(L, pos);
    p(G, x, y, x + 5, y + 6, x + 8, y + 11, x, y + 7, x - 8, y + 11, x - 5, y + 4);
    p(W, x, y, x - radius + 1, y - 3, x - 4, y - 3, x, y - radius);
    p(D, x, y, x + 12, y - 3, x + 5, y + 3, x + 7, y + 10);
    b(P, x - 2, y - 3, 3, 3);
  }

  static void glyph(int id) {
    switch (id) {
      case 0:
        star(16, 16, 14);
        break;
      case 1: // ship's wheel
        sun(16, 16, 8, 12, 8);
        disc(O, 16, 16, 7);
        for (int i = 0; i < 4; i++) {
          int x = (int) round(8 * cos(i * PI / 4)), y = (int) round(8 * sin(i * PI / 4));
          l(L, 16 - x, 16 - y, 16 + x, 16 + y);
        }
        disc(G, 16, 16, 4);
        disc(C, 16, 16, 2);
        break;
      case 2:
        sun(16, 16, 8, 11, 6);
        disc(O, 16, 16, 4);
        l(W, 10, 8, 14, 8);
        break;
      case 3: // globe
        disc(C, 16, 16, 13);
        disc(B, 16, 16, 11);
        for (int j = -11; j <= 11; j++) {
          int u = (int) round(6 * sqrt(max(0, 1 - j * j / 121.)));
          b(C, 15 - u, 16 + j, 2, 1);
          b(C, 16 + u, 16 + j, 2, 1);
        }
        b(C, 5, 12, 23, 2);
        b(C, 5, 19, 23, 2);
        break;
      case 4: // guide
        p(B, 2, 6, 14, 6, 16, 9, 18, 6, 30, 6, 30, 26, 19, 26, 16, 28, 13, 26, 2, 26);
        p(L, 4, 4, 12, 4, 15, 7, 15, 25, 12, 23, 4, 23);
        p(W, 17, 7, 20, 4, 28, 4, 28, 23, 20, 23, 17, 25);
        b(W, 4, 4, 7, 2);
        for (int j = 0; j < 3; j++) {
          b(D, 6, 10 + 4 * j, 6, 1);
          b(G, 20, 10 + 4 * j, 6, 1);
        }
        b(R, 21, 4, 3, 9);
        break;
      case 5: // lantern
        disc(L, 16, 6, 5);
        disc(O, 16, 6, 3);
        b(G, 8, 10, 16, 15);
        b(O, 10, 11, 12, 13);
        b(L, 11, 12, 10, 11);
        b(W, 12, 12, 5, 9);
        b(P, 13, 13, 3, 7);
        b(D, 18, 11, 2, 13);
        p(G, 6, 11, 12, 6, 20, 6, 26, 11);
        b(W, 12, 7, 8, 2);
        b(G, 6, 24, 20, 3);
        b(L, 8, 23, 16, 2);
        for (int j : new int[] {3, 27}) {
          b(W, j, 15, 2, 3);
          b(T, j, 8, 2, 2);
        }
        break;
      case 6: // movie
        b(B, 2, 5, 28, 22);
        b(C, 2, 5, 28, 2);
        b(C, 2, 25, 28, 2);
        b(O, 7, 7, 18, 18);
        for (int j = 8; j < 25; j += 5) {
          b(C, 3, j, 3, 3);
          b(C, 26, j, 3, 3);
        }
        p(L, 13, 10, 22, 16, 13, 22);
        break;
      case 7: // stopwatch
        b(L, 12, 1, 8, 3);
        b(G, 14, 3, 4, 4);
        l(G, 23, 9, 26, 6);
        l(G, 24, 10, 27, 7);
        disc(G, 16, 17, 12);
        disc(W, 16, 16, 11);
        disc(O, 16, 17, 9);
        b(C, 15, 10, 2, 8);
        l(C, 16, 17, 22, 20);
        l(C, 16, 18, 21, 21);
        disc(P, 16, 17, 2);
        break;
      case 8: // shield
        p(G, 4, 6, 16, 2, 28, 6, 27, 19, 24, 24, 16, 30, 8, 24, 5, 19);
        p(B, 7, 8, 16, 5, 25, 8, 24, 18, 21, 23, 16, 26, 10, 21, 8, 18);
        p(T, 7, 8, 16, 5, 16, 26, 10, 21, 8, 18);
        l(C, 10, 10, 14, 9);
        b(W, 13, 14, 7, 3);
        b(W, 15, 12, 3, 7);
        break;
      case 9: // anchor
        disc(L, 16, 6, 5);
        disc(O, 16, 6, 2);
        b(L, 14, 9, 4, 18);
        b(W, 8, 11, 16, 3);
        p(
            L, 2, 18, 10, 15, 8, 19, 13, 23, 19, 23, 24, 19, 22, 15, 30, 18, 26, 25, 25, 22, 16, 30,
            7, 22, 6, 25);
        l(W, 15, 10, 15, 24);
        break;
      case 10: // lock
        disc(L, 16, 11, 9);
        disc(O, 16, 11, 5);
        b(D, 5, 13, 22, 15);
        b(G, 6, 12, 20, 14);
        b(W, 6, 12, 20, 3);
        disc(O, 16, 18, 3);
        b(O, 15, 19, 3, 5);
        break;
      case 11: // pennant
        b(L, 6, 4, 3, 25);
        b(W, 5, 3, 5, 4);
        p(R, 9, 6, 16, 4, 22, 7, 29, 6, 24, 12, 29, 17, 21, 18, 15, 15, 9, 17);
        b(W, 10, 8, 5, 2);
        b(D, 3, 27, 12, 2);
        break;
      case 12: // teal check
        p(C, 2, 16, 6, 12, 13, 19, 26, 5, 30, 9, 13, 27);
        break;
      case 13: // volume
      case 14:
        p(W, 3, 12, 9, 12, 17, 5, 17, 27, 9, 20, 3, 20);
        if (id == 13) {
          for (int j = -9; j <= 9; j++) {
            b(T, 27 - j * j / 16, 16 + j, 2, 1);
            if (abs(j) < 6) b(C, 22 - j * j / 9, 16 + j, 2, 1);
          }
        } else
          for (int j = -4; j <= 4; j++) {
            b(R, 23 + j, 15 + j, 3, 3);
            b(R, 23 - j, 15 + j, 3, 3);
          }
        break;
      case 15: // compass
        disc(G, 16, 16, 13);
        disc(O, 16, 16, 11);
        p(C, 6, 25, 12, 12, 25, 6, 19, 19);
        p(R, 12, 12, 25, 6, 19, 19);
        disc(P, 16, 16, 2);
        break;
      case 16: // return
        p(C, 2, 16, 14, 4, 17, 7, 10, 14, 28, 14, 28, 18, 10, 18, 17, 25, 14, 28);
        break;
      case 17: // restart
        for (int q = -120; q < 172; q += 4) {
          double f = toRadians(q);
          b(C, 15 + (int) round(10 * cos(f)), 15 + (int) round(10 * sin(f)), 3, 3);
        }
        p(L, 4, 3, 17, 11, 4, 13);
        break;
      case 18: // ship
        b(L, 15, 2, 2, 26);
        p(R, 17, 3, 27, 5, 17, 8);
        p(W, 14, 4, 5, 18, 14, 17);
        p(L, 18, 9, 27, 19, 18, 17);
        p(G, 2, 20, 30, 20, 24, 27, 9, 27);
        b(C, 6, 27, 20, 2);
        break;
      case 19: // hit
        disc(L, 16, 16, 11);
        disc(O, 16, 16, 8);
        b(W, 15, 3, 2, 7);
        b(W, 15, 22, 2, 7);
        b(W, 3, 15, 7, 2);
        b(W, 22, 15, 7, 2);
        disc(R, 16, 16, 3);
        break;
      case 20:
        b(W, 7, 5, 6, 22);
        b(W, 19, 5, 6, 22);
        break;
      case 21:
        for (int i = -9; i < 10; i++) {
          b(W, 14 + i, 14 + i, 4, 4);
          b(W, 14 - i, 14 + i, 4, 4);
        }
        break;
      case 22:
        p(W, 10, 4, 27, 16, 10, 28);
        break;
      case 23: // clouds/waves
        for (int i = 0; i < 26; i++) {
          int y = (int) round(3 * sin(i * .47));
          b(C, i + 3, 10 + y, 1, 4);
          b(T, i + 3, 19 + y, 1, 4);
        }
        break;
    }
  }

  public static void main(String[] args) throws Exception {
    BufferedImage out = new BufferedImage(256, 288, BufferedImage.TYPE_INT_ARGB);
    for (int i = 0; i < 24; i++) {
      tile = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
      g = tile.createGraphics();
      glyph(i);
      g.dispose();
      for (int v = 0; v < 3; v++)
        for (int y = 0; y < 32; y++)
          for (int x = 0; x < 32; x++) {
            int color = tile.getRGB(x, y);
            if (color == 0) continue;
            if (v == 1) color = 0xff000000 | ((color & 0xffffff) == O ? 0xffc658 : 0x0b2740);
            if (v == 2) color = 0xff000000 | ((color & 0xffffff) == O ? 0x0c2638 : 0x52727f);
            out.setRGB(i % 8 * 32 + x, i / 8 * 32 + v * 96 + y, color);
          }
    }
    ImageIO.write(out, "png", new File("app/src/main/assets/sigils.png"));
  }
}
