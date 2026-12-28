import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** 浪间齐射. Four individually drawn 20-cell characters. Each run ends on a full pixel. */
public final class Callsign {
  static final int W = 100, H = 26;
  static final BufferedImage img = new BufferedImage(W, H * 3, BufferedImage.TYPE_INT_ARGB);
  static final boolean[][] ink = new boolean[W][H];
  static int origin;

  static void bar(int x, int y, int w, int h) {
    for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) ink[origin + x + i][2 + y + j] = true;
  }

  static void lang() {
    origin = 4;
    bar(1, 1, 2, 2);
    bar(2, 2, 2, 2);
    bar(3, 3, 2, 2);
    bar(0, 7, 3, 2);
    bar(2, 8, 2, 2);
    bar(3, 12, 2, 3);
    bar(2, 14, 2, 3);
    bar(1, 16, 2, 3);
    bar(0, 18, 2, 2);
    bar(10, 0, 3, 2);
    bar(11, 1, 3, 2);
    bar(6, 3, 12, 2);
    bar(6, 3, 2, 17);
    bar(16, 3, 2, 10);
    bar(6, 7, 12, 2);
    bar(6, 11, 12, 2);
    bar(7, 17, 3, 2);
    bar(10, 16, 2, 2);
    bar(10, 12, 3, 2);
    bar(12, 14, 2, 2);
    bar(13, 15, 3, 2);
    bar(17, 13, 2, 2);
    bar(16, 14, 2, 2);
    bar(15, 17, 3, 2);
    bar(17, 18, 3, 2);
  }

  static void jian() {
    origin = 28;
    bar(1, 0, 3, 2);
    bar(2, 1, 3, 2);
    bar(3, 2, 2, 2);
    bar(0, 5, 2, 15);
    bar(6, 1, 13, 2);
    bar(17, 2, 2, 17);
    bar(14, 18, 4, 2);
    bar(5, 5, 9, 2);
    bar(5, 6, 2, 10);
    bar(12, 6, 2, 10);
    bar(6, 9, 7, 2);
    bar(5, 14, 9, 2);
  }

  static void qi() {
    origin = 52;
    bar(8, 0, 3, 2);
    bar(9, 1, 3, 3);
    bar(0, 3, 20, 2);
    for (int i = 0; i < 4; i++) {
      bar(4 + i, 5 + i, 3, 2);
      bar(13 - i, 5 + i, 3, 2);
    }
    bar(8, 8, 4, 2);
    bar(5, 9, 4, 2);
    bar(2, 10, 4, 2);
    bar(0, 11, 3, 2);
    bar(11, 9, 4, 2);
    bar(14, 10, 4, 2);
    bar(17, 11, 3, 2);
    bar(5, 13, 2, 4);
    bar(4, 16, 2, 2);
    bar(3, 17, 2, 2);
    bar(1, 18, 3, 2);
    bar(13, 13, 2, 7);
  }

  static void she() {
    origin = 76;
    bar(5, 0, 3, 2);
    bar(4, 1, 3, 2);
    bar(2, 2, 8, 2);
    bar(2, 3, 2, 9);
    bar(8, 3, 2, 16);
    bar(3, 5, 6, 2);
    bar(3, 8, 6, 2);
    bar(0, 11, 10, 2);
    bar(8, 10, 3, 2);
    bar(6, 12, 2, 2);
    bar(4, 13, 3, 2);
    bar(3, 14, 2, 2);
    bar(1, 15, 3, 2);
    bar(0, 16, 2, 2);
    bar(5, 18, 4, 2);
    bar(15, 0, 2, 19);
    bar(11, 4, 9, 2);
    bar(12, 18, 4, 2);
    bar(11, 8, 2, 3);
    bar(12, 10, 2, 3);
  }

  static void strike(int style) {
    Graphics2D g = img.createGraphics();
    g.translate(0, style * H);
    for (int p = 0; p < 4; p++) {
      for (int x = 1; x < W - 1; x++)
        for (int y = 1; y < H - 1; y++)
          if (ink[x][y]) {
            if (style == 2 && p != 3) continue;
            int color = 0x061324;
            if (p == 1) color = style == 0 ? 0x1b516b : 0x704130;
            if (p == 3) {
              color =
                  style == 0
                      ? (y < 10 ? 0xfffdec : y < 14 ? 0xdeffff : y < 18 ? 0x99e6ec : 0x79c6df)
                      : style == 1
                          ? (y < 10 ? 0xfffbe2 : y < 14 ? 0xffefae : y < 18 ? 0xffd174 : 0xffb751)
                          : 0x242029;
              if (!ink[x][y - 1] && style < 2)
                color = y < 14 ? 0xfffef4 : style == 0 ? 0xc7f3f6 : 0xffeda4;
            }
            g.setColor(new Color(color));
            if (p == 0) g.fillRect(x - 2, y - 2, 5, 7);
            else if (p == 1) g.fillRect(x - 1, y, 3, 4);
            else if (p == 2) g.fillRect(x - 1, y - 1, 3, 3);
            else g.fillRect(x, y, 1, 1);
          }
    }
    g.dispose();
  }

  public static void main(String[] args) throws Exception {
    lang();
    jian();
    qi();
    she();
    for (int i = 0; i < 3; i++) strike(i);
    ImageIO.write(img, "png", new File("app/src/main/assets/callsign.png"));
  }
}
