import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Atlas for the horizon shots. Rolling water and flying gulls loop in twelve articulated poses. */
public final class SeaLight {
  static final Random rand = new Random(329870);
  static Graphics2D g;
  static BufferedImage atlas = new BufferedImage(1152, 744, BufferedImage.TYPE_INT_ARGB);

  static void rect(int c, int x, int y, int w, int h) {
    g.setColor(new Color(c));
    g.fillRect(x, y, w, h);
  }

  static void poly(int c, int... p) {
    Polygon shape = new Polygon();
    for (int i = 0; i < p.length; i += 2) shape.addPoint(p[i], p[i + 1]);
    g.setColor(new Color(c));
    g.fillPolygon(shape);
  }

  static int mix(int a, int b, double f) {
    int l = (int) (max(0, min(1, f)) * 256), r = 256 - l;
    return (((a & 0xff00ff) * r + (b & 0xff00ff) * l) >>> 8 & 0xff00ff)
        | (((a & 0xff00) * r + (b & 0xff00) * l) >>> 8 & 0xff00);
  }

  static void gull(double phase) {
    // Head towards camera. The wrist leads, and the slotted tips lag behind.
    int off = (int) (2 * cos(phase));
    int ink = 0x122944, grey = 0x6c809b;
    for (int k = -1; k <= 1; k += 2) {
      Graphics2D saved = g;
      g = (Graphics2D) g.create();
      g.translate(48, 27 + off);
      g.scale(k, 1);
      int elbow = (int) (-7 - 8 * cos(phase));
      int tip = (int) (-1 - 20 * cos(phase - .79));
      int end = (int) (elbow * .3 + tip * .7);
      poly(
          ink, 0, -2, 15, elbow - 2, 28, elbow - 2, 46, tip, 41, tip + 6, 29, end + 9, 15,
          elbow + 8, 0, 5);
      poly(0xa7b6c0, 2, -2, 16, elbow, 26, elbow, 40, tip + 3, 29, end + 7, 15, elbow + 7, 0, 4);
      poly(
          0xfff6d9, 0, -2, 15, elbow - 2, 26, elbow - 1, 43, tip + 1, 24, elbow + 4, 15, elbow + 4,
          0, 2);
      poly(0xffffff, 1, -2, 17, elbow - 2, 26, elbow - 1, 21, elbow + 1, 15, elbow);
      poly(grey, 0, 3, 16, elbow + 6, 28, end + 5, 41, tip + 4, 29, end + 8, 11, elbow + 6, 0, 5);
      for (int i = 0; i < 5; i++)
        poly(ink, 26 + i, elbow + i, 46 - i * 2, tip + 2 * i, 41 - i * 2, tip + 2 * i + 3);
      g.dispose();
      g = saved;
    }
    poly(
        ink, 39, 28 + off, 46, 22 + off, 51, 23 + off, 56, 30 + off, 51, 37 + off, 46, 35 + off, 43,
        34 + off);
    poly(grey, 39, 27 + off, 47, 23 + off, 52, 24 + off, 55, 29 + off, 49, 34 + off, 44, 32 + off);
    rect(0xfffce6, 44, 23 + off, 8, 7);
    rect(0xfffce6, 42, 25 + off, 4, 4);
    rect(0xfffce6, 50, 26 + off, 3, 3);
    rect(0x29304a, 45, 25 + off, 1, 2);
    rect(0x29304a, 50, 25 + off, 1, 2);
    poly(0xffac4d, 44, 27 + off, 50, 27 + off, 46, 31 + off);
  }

  static void roller(double t, boolean dark) {
    int white = dark ? 0xb4e1ff : 0xfff4c1;
    int blue = dark ? 0x5883b5 : 0x7bdada;
    int foam = dark ? 0x375081 : 0x319ea8;
    int foot = dark ? 0x06112c : 0x073050;
    int body = dark ? 0x1a3763 : 0x115b77;
    for (int x = 0; x < 384; x++) {
      double u = x * PI * 2 / 384;
      double a =
          cos(4 * u - t + .42 * sin(u * 5 + t)) * .56
              + .28 * sin(7 * u + t)
              + .16 * cos(11 * u - t * 2);
      double n = .5 + .31 * sin(25 * u - t) + .19 * sin(43 * u + t * 3);
      double crest = 30 - 16 * a - 2 * n - 2 * sin(u * 25 - t * 3);
      int y = (int) crest;
      for (int z = y; z < 80; z++) {
        double d = (z - y) / 48.;
        double f =
            .45 * sin(16 * u - t + d * 12)
                + .28 * sin(u * 27 + t * 2 + d * 23)
                + .25 * sin(u * 46 - t * 3 + d * 32);
        double c = .32 + (.65 - d) * .81 + .43 * f;
        int col = c < .15 ? foot : c < .72 ? body : c < .94 ? foam : blue;
        if (d < .07 + .18 * n + .12 * a && f > -.1) col = blue;
        if (z < y + 1 + (a + .63) * (2 + 3 * n)) col = f < -.25 ? blue : white;
        if (d > .51) col = mix(col, foot, .58);
        rect(col, x, z, 1, 1);
      }
      if (a > .06) {
        if (sin(84 * u - t * 3) > .02) rect(white, x, y - 1 - (int) (n * 4), 1, 1);
        if (sin(149 * u - t * 4) > .60) {
          int k = (int) (3 + 14 * a * n);
          rect(blue, x, y - k, 2, 1);
          rect(white, x - 1, y - k - 1, 1, 1);
        }
      }
    }
  }

  public static void main(String[] args) throws Exception {
    for (int k = 0; k < 12; k++) {
      g = atlas.createGraphics();
      g.translate(k * 96, 0);
      g.setClip(0, 0, 96, 56);
      gull(2 * PI * k / 12);
      g.dispose();
      for (int j = 0; j < 2; j++) {
        g = atlas.createGraphics();
        g.translate(k % 3 * 384, 64 + k / 3 * 80 + j * 320);
        g.setClip(0, 0, 384, 80);
        roller(2 * PI * k / 12, j == 1);
        g.dispose();
      }
    }
    // Reusable horizontal strips of mist, with soft edges and broken patches.
    for (int x = 0; x < 1152; x++)
      for (int y = 0; y < 40; y++) {
        double a = 2 * PI * x / 1152;
        double z = (y - 20) / 20.;
        double d = abs(z + .1 * sin(a * 28) + .13 * sin(a * 14) + .06 * cos(a * 55 + 4 * z));
        double eddy =
            sin(a * 6 + .24 * sin(a * 26) + 2 * z)
                + .46 * cos(a * 15 - z + sin(a * 22) + 2 * z)
                + .23 * cos(a * 39 + z * 5);
        int alpha = (int) (max(0, min(1, (.52 + .32 * eddy - d) * 2)) * 204);
        atlas.setRGB(x, y + 704, (alpha << 24) | 0xf2f8ff);
      }
    ImageIO.write(atlas, "png", new File("app/src/main/assets/sealight.png"));
  }
}
