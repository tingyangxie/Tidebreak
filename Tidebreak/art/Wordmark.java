import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Lettered by hand for the game. Glyphs are integer masks, with a shared chisel & shadow. */
public final class Wordmark {
  static final int W = 214, H = 46;
  static final BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
  static final boolean[][] ink = new boolean[W][H];
  static final String[][] LETTERS = {
    {
      "###########",
      "###########",
      "###########",
      "##..###..##",
      "....###....",
      "....###....",
      "....###....",
      "....###....",
      "....###....",
      "....###....",
      "....###....",
      "....###....",
      "...#####...",
      "...#####..."
    },
    {
      "#####", "#####", ".###.", ".###.", ".###.", ".###.", ".###.", ".###.", ".###.", ".###.",
      ".###.", ".###.", "#####", "#####"
    },
    {
      "########..",
      "#########.",
      ".#########",
      ".###...###",
      ".###...###",
      ".###...###",
      ".###...###",
      ".###...###",
      ".###...###",
      ".###...###",
      ".###...###",
      ".#########",
      "#########.",
      "########.."
    },
    {
      "#########",
      "#########",
      ".########",
      ".###...##",
      ".###.....",
      ".#######.",
      ".#######.",
      ".#######.",
      ".###.....",
      ".###.....",
      ".###...##",
      ".########",
      "#########",
      "#########"
    },
    {
      "########..",
      "#########.",
      ".#########",
      ".###...###",
      ".###...###",
      ".########.",
      ".#######..",
      ".########.",
      ".###...###",
      ".###...###",
      ".###...###",
      ".#########",
      "#########.",
      "########.."
    },
    {
      "########..",
      "#########.",
      ".#########",
      ".###...###",
      ".###...###",
      ".###...###",
      ".########.",
      ".#######..",
      ".###.###..",
      ".###..###.",
      ".###..###.",
      ".###...###",
      "#####..###",
      "#####...##"
    },
    null,
    {
      "...####...",
      "..######..",
      "..######..",
      "..######..",
      ".###..###.",
      ".###..###.",
      ".###..###.",
      ".###..###.",
      "##########",
      "##########",
      "##########",
      "###....###",
      "####..####",
      "####..####"
    },
    {
      "#####..####",
      "#####..####",
      ".###...###.",
      ".###..###..",
      ".###.###...",
      ".#######...",
      ".######....",
      ".######....",
      ".#######...",
      ".###.###...",
      ".###..###..",
      ".###...###.",
      "#####..####",
      "#####..####"
    }
  };

  public static void main(String[] args) throws Exception {
    int x = 5;
    for (int k = 0; k < LETTERS.length; k++) {
      String[] l = LETTERS[k == 6 ? 3 : k];
      for (int j = 0; j < 14; j++) {
        int extra = k == 0 || k == 8 ? 1 : 0;
        for (int i = 0; i < l[j].length(); i++)
          if (l[j].charAt(i) == '#') {
            for (int v = 0; v < 2; v++)
              for (int r = -extra; r < 2 + extra; r++) ink[x + i * 2 + v][9 + j * 2 + r] = true;
          }
      }
      x += 2 * l[0].length() + 4;
    }
    int center = (W - (x - 4 + 5)) / 2;
    Graphics2D g = img.createGraphics();
    g.translate(center, 0);
    for (int p = 0; p < 5; p++) {
      for (int i = 1; i < W - 1; i++)
        for (int j = 1; j < H - 1; j++)
          if (ink[i][j]) {
            int color = 0x071326;
            int d = 3;
            if (p == 1) {
              color = 0x266074;
              d = 2;
            }
            if (p == 2) {
              color = 0x071326;
              d = 1;
            }
            if (p == 3) {
              color = 0x984326;
              d = 0;
            }
            if (p == 4) {
              d = 0;
              color =
                  j < 16
                      ? 0xfff7d3
                      : j < 22
                          ? 0xfff1b3
                          : j < 24 ? 0xffe191 : j < 28 ? 0xffc35e : j < 33 ? 0xffae43 : 0xf9983d;
              if (!ink[i + 1][j]) color = 0xc47035;
              if (!ink[i][j + 1]) color = 0xdc7c2d;
              if (!ink[i - 1][j]) color = j < 20 ? 0xfffffb : 0xffea95;
              if (!ink[i][j - 1]) color = 0xfffef1;
            }
            g.setColor(new Color(color));
            g.fillRect(
                i - d,
                j - d,
                d * 2 + 1,
                2 * d + 1 + (p == 0 ? 3 : p == 1 ? 3 : p == 2 ? 1 : p == 3 ? 1 : 0));
          }
    }
    g.dispose();
    ImageIO.write(img, "png", new File("app/src/main/assets/wordmark.png"));
  }
}
