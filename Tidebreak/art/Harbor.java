import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Pixel scenery and finite-lived impact frames. No runtime drawing dependencies. */
public class Harbor {
  static BufferedImage sheet;
  static Graphics2D g;
  static Random r = new Random(95316);
  static final int I = 0x141932, B = 0x613e38, O = 0xc3783f, G = 0xfbbc51, L = 0xfff4c1;

  static void create(int w, int h) {
    sheet = new BufferedImage(w, h, 2);
    g = sheet.createGraphics();
  }

  static void save(String name) throws Exception {
    g.dispose();
    ImageIO.write(sheet, "png", new File("app/src/main/assets/" + name + ".png"));
  }

  static void box(int c, int x, int y, int w, int h) {
    g.setColor(new Color(c));
    g.fillRect(x, y, w, h);
  }

  static void line(int c, int x, int y, int a, int b) {
    g.setColor(new Color(c));
    g.drawLine(x, y, a, b);
  }

  static void spot(int c, int x, int y, int w, int h, int a) {
    g.setColor(new Color(c | ((min(255, max(0, a))) << 24), true));
    g.fillOval(x - w, y - h, w * 2, h * 2);
  }

  static void harbor() throws Exception {
    create(144, 96);
    for (int i = 0; i < 115; i++) {
      int x = 8 + r.nextInt(73), y = 58 + r.nextInt(26);
      int width = 4 + r.nextInt(11);
      if (hypot(x - 40, (y - 68) * 1.7) < 36)
        box(i % 5 == 0 ? 0xa2ece4 : i % 2 == 0 ? 0x366a7c : 0x3d95a0, x, y, width, 1);
    }
    spot(0x12263c, 41, 68, 29, 14, 185);
    for (int j = 0; j < 4; j++)
      for (int x = 12 + j * 3; x < 65 - j * 4; x += 6) {
        int y = 61 + j * 4 + r.nextInt(5);
        int c = new int[] {0x446173, 0x334857, 0x55707c}[r.nextInt(3)];
        box(I, x, y, 10, 6);
        box(c, x, y - 2, 9, 6);
        box(0x809191, x, y - 3, 7, 2);
        box(0xbbaca0, x, y - 3, 3, 1);
        box(0x293249, x + 7, y, 3, 5);
      }
    // Jetty, beams, amber bollards
    box(I, 51, 57, 37, 16);
    box(B, 52, 57, 35, 13);
    for (int x = 52; x < 88; x += 4) {
      box(O, x, 57, 3, 11);
      line(0xffc77c, x, 57, x, 66);
      box(0x865334, x + 1, 60 + r.nextInt(5), 1, 3);
    }
    for (int x = 59; x < 88; x += 13)
      for (int y : new int[] {55, 67}) {
        box(I, x - 1, y - 1, 6, 9);
        box(B, x, y, 4, 7);
        box(G, x, y, 4, 2);
        box(L, x, y, 2, 1);
      }
    for (int y = 27; y < 65; y++) {
      int d = 6 + (y - 27) / 8, c = (y / 8) % 2 == 0 ? 0xbe4131 : 0xffe9bd;
      box(I, 39 - d - 1, y, 2 * d + 3, 1);
      box(c, 39 - d, y, 2 * d + 1, 1);
      box(c == 0xbe4131 ? 0xff8451 : L, 40 - d, y, 3, 1);
      box(c == 0xbe4131 ? 0x832636 : 0x91a5b0, 42, y, d - 2, 1);
      box(c == 0xbe4131 ? 0x581f36 : 0x577183, 38 + d, y, 2, 1);
      if (y % 5 == 0) box(c == 0xbe4131 ? 0xad3529 : 0xe3c598, 34 + r.nextInt(7), y, 3, 1);
    }
    for (int y : new int[] {33, 45, 58}) {
      box(I, 35, y, 4, 6);
      box(G, 36, y + 1, 2, 4);
    }
    box(I, 26, 24, 27, 4);
    box(0x915238, 28, 24, 23, 2);
    box(I, 31, 13, 17, 11);
    box(G, 32, 14, 15, 9);
    box(L, 33, 14, 9, 9);
    for (int i = 0; i < 9; i++) {
      box(I, 29 + i, 13 - i, 21 - 2 * i, 1);
      box(i < 2 ? 0x8f2632 : 0xe4392c, 30 + i, 13 - i, 18 - 2 * i, 1);
      box(0xff9952, 31 + i, 13 - i, 5, 1);
    }
    for (int x = 27; x <= 51; x += 4) box(I, x, 20, 1, 5);
    box(I, 26, 20, 27, 1);
    box(I, 39, 1, 1, 6);
    box(G, 38, 1, 3, 2);
    for (int j = 0; j < 7; j++)
      box(j % 2 == 0 ? 0xffc562 : 0xd48841, 34 + r.nextInt(8), 78 + j * 2, r.nextInt(9) + 2, 1);
    g.translate(96, 0);
    spot(I, 24, 33, 20, 9, 150);
    for (int y = 22; y < 37; y++) {
      int d = (int) (18 * sqrt(max(0, 1 - pow((y - 29) / 7., 2))));
      box(I, 24 - d, y, 2 * d + 1, 2);
      box(y < 32 ? O : B, 25 - d, y, max(0, 2 * d - 1), 1);
      if (y < 32) box(G, 26 - d, y, max(0, 2 * d - 4), 1);
    }
    box(B, 13, 26, 22, 5);
    box(I, 18, 9, 2, 22);
    for (int x = 0; x < 16; x++) {
      int y = 9 + (int) (sin(x * .35) * 2);
      box(B, x + 20, y, 1, 10 - x / 3);
      box(G, x + 20, y, 1, 8 - x / 3);
      box(L, x + 20, y, 1, 2);
    }
    for (int x : new int[] {23, 30}) {
      box(I, x - 2, 20, 6, 9);
      box(0xfd643c, x - 2, 24, 5, 5);
      box(0xffd493, x - 1, 21, 4, 3);
      box(L, x - 1, 24, 2, 3);
    }
    box(L, 9, 31, 29, 1);
    box(0xd1955b, 14, 34, 19, 1);
    box(0x76d7df, 17, 39, 17, 1);
    save("rescue");
  }

  static void impacts() throws Exception {
    create(8 * 96, 4 * 96);
    for (int i = 0; i < 16; i++) {
      double t = i / 15.;
      for (int kind = 0; kind < 2; kind++) {
        Graphics2D old = g;
        g = (Graphics2D) g.create(i % 8 * 96, i / 8 * 96 + kind * 192, 96, 96);
        Random rand = new Random(512);
        for (int j = 0; j < 100; j++) {
          double a = rand.nextDouble() * 2 * PI, v = rand.nextDouble(), speed = rand.nextDouble();
          int x = (int) (48 + cos(a) * (5 + 38 * t) * v + 8 * t * t);
          int y = (int) (58 + sin(a) * (4 + 20 * t) * v - 30 * t * speed);
          int radius = 1 + (int) ((5 + rand.nextDouble() * 8) * (.36 + sin(PI * t) * .84));
          int alpha = (int) (218 * (1 - t * t));
          if (kind == 0) {
            int shade = 0x302738, mid = 0x5e505b, high = 0x94837a;
            if (t < .55 && j > 45) {
              shade = 0xb33a2b;
              mid = 0xff791c;
              high = 0xffd562;
            }
            if (t < .32 && j > 73) {
              shade = 0xffaa39;
              mid = 0xffdd7b;
              high = 0xfff8d1;
            }
            spot(shade, x, y, radius, radius, alpha);
            spot(mid, x - 1, y - 2, radius - 1, radius - 1, alpha);
            spot(high, x - 2, y - radius / 2, 1 + radius / 2, 1 + radius / 3, alpha);
          } else {
            int rise = (int) (sin(PI * t) * speed * 32);
            spot(0x59c9de, x, y + 12 - rise, 2 + radius / 4, 2 + radius / 3, alpha);
            spot(0xe0ffff, x, y + 11 - rise, 1 + radius / 5, 1 + radius / 4, alpha);
          }
        }
        for (int j = 0; j < 65; j++) {
          double a = rand.nextDouble() * PI * 2, d = rand.nextDouble();
          int x = (int) (48 + cos(a) * (8 + 42 * sqrt(t)) * d),
              y = (int) (55 + sin(a) * (6 + 38 * t) * d - 24 * sin(PI * t) * d);
          spot(
              kind == 1 ? 0xf4ffff : j % 3 == 0 ? I : G,
              x,
              y,
              j % 2 + 1,
              1,
              (int) (250 * (1 - t * t)));
        }
        g.dispose();
        g = old;
      }
    }
    save("impact");
  }

  public static void main(String[] args) throws Exception {
    harbor();
    impacts();
  }
}
