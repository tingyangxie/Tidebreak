import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Large profile for the port and film. The battle sprite is a separate, top-down design. */
public final class Clipper {
  static final int W = 248, H = 192, FRAMES = 8;
  static final int INK = 0x141833,
      RIG = 0x33243c,
      SHADE = 0x50283b,
      WOOD = 0x904333,
      LIGHT = 0xf48d45,
      BRASS = 0xffbb58,
      PALE = 0xffef9b,
      SEA = 0x104363,
      TEAL = 0x117d92,
      IVORY = 0xfff1bb;
  static BufferedImage im = new BufferedImage(W * 4, H * 2, BufferedImage.TYPE_INT_ARGB);
  static Graphics2D g;
  static double phase;

  static int mix(int a, int b, double f) {
    int l = (int) (max(0, min(1, f)) * 256), r = 256 - l;
    return (((a & 0xff00ff) * r + (b & 0xff00ff) * l) >>> 8 & 0xff00ff)
        | (((a & 0xff00) * r + (b & 0xff00) * l) >>> 8 & 0xff00);
  }

  static void box(int c, int x, int y, int w, int h) {
    g.setColor(new Color(c));
    g.fillRect(x, y, w, h);
  }

  static void line(int c, int x, int y, int u, int v) {
    g.setColor(new Color(c));
    g.drawLine(x, y, u, v);
  }

  static void poly(int c, int... a) {
    Polygon p = new Polygon();
    for (int j = 0; j < a.length; j += 2) p.addPoint(a[j], a[j + 1]);
    g.setColor(new Color(c));
    g.fillPolygon(p);
  }

  static void pennant(int x, int y, int len, int h, boolean red) {
    for (int j = 0; j < len; j++) {
      double t = j / (double) len;
      int top =
          (int) (y + t * 2 + (2 - 1.8 * t) * sin(phase + 3 * t) + t * 3 * sin(phase * 2 - 6 * t));
      int n = (int) round(h * (1 - .25 * t - .7 * max(0, (t - .64) / .36)));
      box(INK, x - j, top - 1, 1, n + 2);
      box(
          red ? (j < len / 3 ? 0xe04334 : 0xa22c37) : sin(6 * t + phase) < 0 ? 0x097088 : 0x0e99ac,
          x - j,
          top,
          1,
          n);
      box(red ? 0xffae61 : 0x7ae4de, x - j, top, 1, 1);
      if (t >= .2 && t <= .42 && abs(t - .31) * len < 4) {
        int m = (int) (3 - abs(t - .31) * len * .8);
        box(IVORY, x - j, top + n / 2 - m, 1, 2 * m + 1);
      }
    }
  }

  static void mast(int x, int top, int tower, int depth) {
    box(INK, x - 2, top - 1, 5, depth - top + 1);
    box(WOOD, x - 1, top, 3, depth - top);
    box(BRASS, x - 1, top, 1, depth - top);
    for (int y = top + 2; y < depth; y += 9) box(SHADE, x - 1, y, 4, 2);
    for (int y = top + 21; y < depth; y += 34) box(PALE, x - 1, y, 2, 1);
    for (int k = -7; k <= 7; k += 7) line(RIG, x + k, tower, x, tower + 8);
    box(INK, x - 7, tower, 15, 4);
    box(BRASS, x - 6, tower, 11, 1);
    box(WOOD, x - 5, tower + 1, 11, 1);
    for (int k = -6; k <= 6; k += 3) box(INK, x + k, tower - 3, 1, 3);
    box(INK, x - 7, tower - 4, 15, 1);
    box(LIGHT, x - 7, tower - 4, 8, 1);
    box(PALE, x - 1, top - 2, 3, 2);
  }

  static void rig(int x, int y, int anchor, int floor, int half, boolean ladder) {
    for (int u = -half; u <= half; u += max(1, half)) line(RIG, x + u / 5, y, anchor + u, floor);
    if (ladder)
      for (int k = 5; k < floor - y; k += 4) {
        int u = (int) round(x + (anchor - x) * (double) k / (floor - y));
        int m = 1 + half * k / (floor - y);
        line(RIG, u - m, y + k, u + m, y + k);
      }
  }

  // A square sail: tension at the yard and clews, a convex belly, curved hems and stitched gores.
  static void sail(int x, int top, int w, int h, int offset, boolean mark, int trim) {
    int half = w / 2;
    int bulge = (int) round(w * (.19 + .036 * cos(phase + x * .33 + top * .06)));
    for (int y = 0; y < h; y++) {
      double f = y / (h - 1.);
      double belly = sin(f * PI);
      int left = (int) round(x - half - f * offset - bulge * belly - 5 * f);
      int right = (int) round(x + half - f * offset + 4 * f - .27 * bulge * belly);
      for (int u = left; u <= right; u++) {
        double t = (u - left) / (double) (right - left);
        int row = top + y + (int) round(sin(t * PI) * (2.7 - 7 * f) + t * 1.5);
        double light = .69 + .40 * belly - .54 * pow(t, 1.6) + .1 * sin(t * PI * 2);
        double fold = sin((t * 5 + .14 * belly) * PI * 2);
        double under = pow(max(0, f - .75) * 4, 2.);
        light -= under * (.19 + .25 * t);
        light += .073 * fold;
        if (f < .07) light -= .22;
        if (t < .042) light = .98;
        double q = floor(9 * min(1, light)) / 9.;
        int c =
            q < .34
                ? mix(0x6d4751, 0xe29a63, q * 3)
                : q < .7
                    ? mix(0xdd985d, 0xffdc90, (q - .34) * 2.9)
                    : mix(0xffdc90, 0xfff8d2, (q - .7) * 3.4);
        boolean band = trim > 0 && f > .75 && f < .91;
        if (band) c = mix(0x113757, 0x1a98ac, light);
        if ((t * 6 + .06 * belly) % 1 < .063 || f > .94 && f < .985) c = mix(c, 0x87514d, .32);
        if (f > .973) c = 0xbd7649;
        if (u == left || u == right || y == h - 1) c = RIG;
        box(c, u, row, 1, 2);
      }
    }
    line(INK, x - half - 6, top - 1, x + half + 5, top);
    line(INK, x - half - 5, top, x + half + 5, top + 1);
    line(0xcb6e45, x - half - 6, top - 1, x + half, top);
    for (int u = x - half - 2; u <= x + half + 3; u += 7) box(SHADE, u, top - 1, 1, 3);
    int clew = x + half - offset + 4;
    line(RIG, clew, top + h + 1, x + half + 6, top + 2);
    if (mark) {
      int cx = x - offset / 2 - bulge * 2 / 3, cy = top + h / 2 - 2;
      // Two-colour compass rose on the mainsail.
      for (int i = 0; i < 4; i++) {
        g.rotate(PI / 2, cx, cy);
        int length = i % 2 == 1 ? 23 : 16;
        poly(0x123b5c, cx, cy - length, cx + 6, cy - 5, cx + 14, cy - 13, cx + 6, cy + 1, cx, cy);
        poly(0x0e7285, cx, cy - length, cx - 5, cy - 6, cx - 13, cy - 13, cx - 4, cy + 1, cx, cy);
      }
      poly(0xfbdd88, cx, cy - 7, cx + 7, cy, cx, cy + 7, cx - 7, cy);
      poly(0x9d4838, cx, cy - 4, cx + 4, cy, cx, cy + 4, cx - 4, cy);
      box(PALE, cx - 1, cy - 1, 2, 2);
    }
  }

  static void jib(int tx, int ty, int left, int y, int right, int bottom, int offset) {
    line(RIG, left - 6, y - 2, tx + 1, ty - 5);
    for (int i = 0; i <= bottom - ty; i++) {
      double f = i / (double) (bottom - ty), t = i / (double) (y - ty);
      double b = sin(PI * f);
      int from =
          t < 1
              ? (int) round(tx + (left - tx) * t - b * 3)
              : (int) round(left + (right - left) * (t - 1) * (y - ty) / (bottom - y));
      int to = (int) (tx + (right - tx) * f - b * (10 + 3 * cos(phase + offset)));
      for (int j = from; j <= to; j++) {
        double a = (j - from) / (double) max(1, to - from);
        int c = a < .46 ? 0xffefb6 : a < .63 ? 0xffdc8b : a < .83 ? 0xefa367 : 0xb56749;
        if (t > .89 && t < .97 && offset == 1) c = TEAL;
        if (j == from || j == to) c = RIG;
        box(c, j, ty + i, 1, 1);
      }
    }
  }

  static void hull() {
    // Side elevation of a curved stepped gun deck.
    for (int x = 37; x <= 226; x++) {
      double f = (x - 37) / 189.;
      int top = (int) (132 + 9 * sin(PI * f) - max(0, (f - .73) * 62) - max(0, (.14 - f) * 38));
      int keel =
          (int) (178 - 39 * pow(max(0, (.23 - f) / .23), 2) - 49 * pow(max(0, (f - .81) / .19), 3));
      for (int y = top; y <= keel; y++) {
        int d = y - top;
        double l = 1 - ((double) d / (keel - top + 1)) * .46 - f * .5;
        int c = mix(SHADE, WOOD, l);
        if (d % 4 == 1) c = mix(c, 0xff9954, .17);
        if (d % 5 == 0) c = mix(c, INK, .52);
        if ((x + 6 * (d / 5)) % 23 == 0) c = mix(c, INK, .33);
        if (d < 4 || d > 9 && d < 25) c = mix(INK, SEA, l);
        if (d == 4 || d == 8 || d == 23 || d == 26 || d == 0) c = mix(LIGHT, BRASS, l);
        if (d == 1 || d == 6 || d == 12 || d == 25) c = INK;
        if (d == 0 && f < .69) c = PALE;
        if (y >= keel - 2) c = INK;
        if (y >= keel - 6 && y < keel - 2) c = mix(c, 0x492b43, .55);
        box(c, x, y, 1, 1);
      }
      if (x % 7 == 0 && x < 190) {
        box(INK, x, top - 5, 2, 6);
        box(LIGHT, x, top - 5, 1, 6);
      }
      if (x < 190) {
        box(RIG, x, top - 5, 1, 2);
        box(BRASS, x, top - 6, 1, 1);
      }
    }
    for (int x = 65; x <= 186; x += 13) {
      int y = (int) (142 + 9 * sin((x - 37) * PI / 189.) - max(0, (x - 175) * .34));
      box(0xc9793c, x - 1, y + 2, 10, 9);
      box(INK, x, y + 3, 9, 8);
      box(0x110f26, x - 3, y + 6, 8, 4);
      box(0x45526a, x - 3, y + 6, 7, 1);
      box(0x141632, x - 4, y + 5, 2, 5);
      box(0x9b7b6b, x - 4, y + 5, 2, 1);
      box(BRASS, x, y + 2, 6, 1);
      box(0x0b1e37, x + 3, y + 15, 3, 3);
    }
    poly(INK, 186, 114, 232, 107, 222, 141, 189, 150);
    poly(WOOD, 188, 116, 230, 109, 223, 140, 191, 148);
    for (int i = 0; i <= 5; i++) {
      int u = 190 + i * 6, v = 119 - i;
      box(INK, u, v, 5, 12);
      box(0xf77631, u + 1, v + 2, 3, 9);
      box(0xffdb64, u + 1, v + 3, 3, 6);
      box(IVORY, u + 1, v + 3, 2, 3);
      box(SHADE, u, v + 6, 5, 1);
      box(BRASS, u - 1, v, 1, 12);
      box(INK, u + 1, v - 9, 2, 6);
      box(LIGHT, u + 2, v - 9, 1, 6);
      box(0x203e56, u + 1, v + 15, 5, 8);
      box(BRASS, u + 2, v + 16, 2, 5);
    }
    for (int y : new int[] {110, 116, 131, 133, 143}) {
      line(INK, 187, y + 2, 227, y - 5);
      line(BRASS, 187, y + 1, 227, y - 6);
      line(PALE, 187, y, 210, y - 4);
    }
    for (int j = 0; j < 3; j++) {
      int x = 194 + j * 16, y = 107 - j * 3;
      box(INK, x - 3, y - 5, 6, 9);
      box(0xff9840, x - 2, y - 4, 4, 6);
      box(PALE, x - 1, y - 4, 2, 5);
      box(INK, x - 4, y - 6, 8, 2);
      box(INK, x - 1, y - 9, 2, 4);
      box(BRASS, x - 1, y - 9, 1, 2);
    }
    // Beakhead and gilded carving.
    poly(INK, 7, 116, 57, 128, 71, 151, 44, 146, 27, 127);
    poly(WOOD, 14, 119, 54, 129, 66, 149, 48, 145, 34, 128);
    line(BRASS, 6, 117, 54, 130);
    line(BRASS, 20, 123, 64, 148);
    for (int x = 33; x < 60; x += 5) line(BRASS, x, x / 4 + 122, x + 3, x / 3 + 126);
    poly(BRASS, 29, 122, 35, 119, 43, 130, 43, 137, 32, 130, 27, 128);
    poly(0xffec9d, 27, 122, 33, 120, 39, 126, 31, 125);
    box(INK, 32, 123, 2, 1);
  }

  static void sprite() {
    line(INK, 4, 114, 72, 135);
    line(INK, 4, 115, 72, 136);
    line(BRASS, 4, 114, 70, 134);
    line(RIG, 13, 116, 57, 153);
    line(RIG, 4, 114, 77, 46);
    line(RIG, 14, 118, 77, 50);
    line(RIG, 72, 51, 141, 27);
    line(RIG, 75, 46, 141, 17);
    line(RIG, 139, 20, 193, 54);
    line(RIG, 139, 33, 192, 62);
    line(RIG, 195, 57, 230, 103);
    line(RIG, 140, 22, 230, 109);
    line(RIG, 141, 28, 44, 131);
    rig(138, 59, 108, 147, 11, true);
    rig(78, 65, 54, 138, 7, true);
    rig(190, 70, 205, 119, 7, true);
    mast(190, 50, 68, 128);
    mast(77, 41, 68, 138);
    mast(140, 13, 40, 141);
    pennant(188, 53, 25, 7, true);
    pennant(75, 44, 31, 8, true);
    pennant(139, 15, 53, 12, false);
    jib(60, 66, 12, 112, 48, 125, 0);
    jib(70, 74, 29, 113, 62, 129, 1);
    sail(196, 70, 35, 37, 4, false, 1);
    sail(76, 70, 38, 24, 4, false, 0);
    sail(76, 95, 45, 36, 4, false, 1);
    sail(140, 45, 47, 29, 3, false, 1);
    sail(140, 76, 62, 58, 8, true, 0);
    line(RIG, 77, 53, 97, 143);
    line(RIG, 145, 44, 182, 130);
    rig(170, 78, 188, 138, 7, true);
    rig(96, 98, 111, 142, 6, true);
    hull();
    line(RIG, 53, 75, 41, 136);
    line(RIG, 49, 99, 55, 136);
    line(RIG, 193, 108, 192, 58);
    line(INK, 140, 26, 169, 75);
    for (int x : new int[] {53, 86, 109, 141, 179, 192, 210}) {
      int y = (int) (140 + 8 * sin((x - 37) * PI / 189.) - max(0, (x - 175) * .34));
      line(INK, x - 4, y - 13, x, y + 4);
      box(LIGHT, x - 1, y, 2, 4);
    }
  }

  public static void main(String[] args) throws Exception {
    for (int i = 0; i < FRAMES; i++) {
      phase = i * PI / 4;
      g = im.createGraphics();
      g.translate(i % 4 * W, i / 4 * H);
      g.setClip(0, 0, W, H);
      sprite();
      g.dispose();
    }
    ImageIO.write(im, "png", new File("app/src/main/assets/clipper.png"));
  }
}
