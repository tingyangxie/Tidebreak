import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

/**
 * Render the README from the same pixel lettering and sprite sheets as the game. Run at repo root.
 */
public class ReadmeArt {
  static final String assets = "Tidebreak/app/src/main/assets/";
  static final int INK = 0x081e30,
      SEA = 0x103e50,
      GOLD = 0xffca61,
      CREAM = 0xfff4d8,
      GREEN = 0x65f0d5;
  static BufferedImage page, sigils, fleet, pennants, rescue;
  static Graphics2D g;
  static Font face;
  static final int SCALE = 2;

  static BufferedImage art(String name) throws IOException {
    return ImageIO.read(new File(assets + name + ".png"));
  }

  static void begin(int width, int height) {
    page = new BufferedImage(SCALE * width, SCALE * height, BufferedImage.TYPE_INT_ARGB);
    g = page.createGraphics();
    g.scale(SCALE, SCALE);
    g.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    g.setRenderingHint(
        RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint(
        RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
  }

  static void save(String name) throws IOException {
    g.dispose();
    ImageIO.write(page, "PNG", new File("docs/brand/" + name + ".png"));
  }

  static void box(int ink, int x, int y, int w, int h) {
    g.setColor(new Color(ink));
    g.fillRect(x, y, w, h);
  }

  static void rim(int c, int x, int y, int w, int h) {
    box(c, x + 8, y, w - 16, h);
    box(c, x + 4, y + 4, w - 8, h - 8);
    box(c, x, y + 8, w, h - 16);
  }

  static void cut(BufferedImage png, int x, int y, int w, int h, int u, int v, int sw, int sh) {
    g.drawImage(png, x, y, x + w, y + h, u, v, u + sw, v + sh, null);
  }

  static void icon(int key, int x, int y, int size, boolean dark) {
    cut(sigils, x, y, size, size, key % 8 * 32, key / 8 * 32 + (dark ? 96 : 0), 32, 32);
  }

  static void diamond(int x, int y, int r, int c) {
    for (int i = -r; i <= r; i++) box(c, x - r + Math.abs(i), y + i, (r - Math.abs(i)) * 2 + 1, 1);
  }

  static int measure(String text, int size) {
    if (face.canDisplayUpTo(text) >= 0)
      throw new IllegalArgumentException(text.substring(face.canDisplayUpTo(text)));
    g.setFont(face.deriveFont((float) size));
    return g.getFontMetrics().stringWidth(text);
  }

  static int label(String text, int size, int x, int y, int color) {
    int w = measure(text, size);
    g.setColor(new Color(color));
    g.drawString(text, x, y + Math.round(size * .34f));
    return w;
  }

  static void masthead() throws IOException {
    begin(432, 146);
    cut(art("wordmark"), 2, 0, 428, 92, 0, 0, 214, 46);
    cut(art("callsign"), 131, 98, 170, 44, 0, 0, 100, 26);
    for (int x : new int[] {77, 355}) {
      box(0xa76b31, x - 38, 119, 77, 3);
      box(0xffcb6a, x - 38, 119, 77, 1);
      diamond(x, 120, 9, INK);
      diamond(x, 120, 6, GOLD);
      diamond(x, 120, 3, SEA);
    }
    save("tidebreak");
  }

  static void button(int key, String name, String text, boolean primary) throws IOException {
    int w = 246, h = 58, size = 23;
    begin(w, h + 4);
    rim(INK, 0, 4, w, h);
    rim(INK, 0, 0, w, h);
    rim(primary ? 0xac602d : 0x072139, 2, 2, w - 4, h - 3);
    rim(primary ? 0xffedaa : 0x558396, 2, 2, w - 4, h - 7);
    rim(primary ? GOLD : SEA, 4, 5, w - 8, h - 12);
    box(primary ? 0xffdf8a : 0x37677c, 10, 5, w - 20, 2);
    int width = measure(text, size);
    while (width > w - 64) width = measure(text, --size);
    int x = (w - 38 - width) / 2;
    icon(key, x, 12, 30, primary);
    label(text, size, x + 38, 27, primary ? INK : 0xf4fffb);
    save(name);
  }

  static int mapY(int x, int x0, int len) {
    return 35 + (int) (8 * Math.cos(3 * Math.PI * (x - x0) / len));
  }

  static void section(int index, String text, String name, int width) throws IOException {
    begin(width, 72);
    rim(INK, 0, 0, width, 72);
    rim(0xc08a48, 2, 2, width - 4, 68);
    rim(CREAM, 4, 4, width - 8, 64);
    box(0xffdfa0, 9, 63, width - 18, 5);
    rim(SEA, 10, 9, 86, 52);
    icon(new int[] {15, 1, 4}[index], 16, 18, 33, false);
    label("0" + (index + 1), 22, 54, 35, GOLD);
    int font = 28;
    while (measure(text, font) > width - 215) font--;
    label(text, font, 115, 35, SEA);
    if (width > 600) {
      int x0 = width - 403, last = width - 69, len = last - x0;
      for (int x = x0; x < last - 12; x += 13) box(0xc3965d, x, mapY(x, x0, len), 6, 3);
      for (int step = 0; step < 3; step++) {
        int x = x0 + step * len / 3, y = mapY(x, x0, len);
        if (step == index) {
          int k = step == 1 ? 3 : 60;
          int f = k * 8 + 2;
          int cy = 35;
          box(0x76c2b2, x - 35, cy + 14, 63, 3);
          box(0x47a9a5, x - 18, cy + 18, 47, 2);
          box(0x76c2b2, x - 43, cy + 20, 17, 2);
          cut(fleet, x - 45, cy - 49, 90, 90, k % 8 * 96, k / 8 * 96, 96, 96);
          cut(pennants, x - 24, cy - 43, 48, 33, f % 32 * 52, f / 32 * 36, 52, 36);
        } else {
          diamond(x, y, 8, SEA);
          diamond(x, y, 5, step < index ? GREEN : GOLD);
        }
      }
    }
    cut(rescue, width - 89, 4, 64, 64, 0, 0, 96, 96);
    save(name);
  }

  public static void main(String[] args) throws Exception {
    face = Font.createFont(Font.TRUETYPE_FONT, new File("docs/port/Harbor.ttf"));
    sigils = art("sigils");
    fleet = art("fleet");
    pennants = art("pennants");
    rescue = art("rescue");
    masthead();
    for (int language = 0; language < 2; language++) {
      boolean en = language == 1;
      String tag = en ? "-en" : "";
      button(18, "trial" + tag, en ? "Play now" : "直接试玩", true);
      button(9, "package" + tag, en ? "Full download" : "完整提交包", false);
      button(22, "play" + tag, en ? "Playthrough  02:15" : "完整通关演示  02:15", false);
      button(6, "trailer" + tag, en ? "Trailer  00:36" : "宣传片  00:36", false);
      String[] titles =
          en
              ? new String[] {"Three seas", "Controls", "Build and test"}
              : new String[] {"三片海域", "掌舵与开炮", "构建与测试"};
      for (int i = 0; i < 3; i++) {
        String base = new String[] {"seas", "controls", "build"}[i] + tag;
        section(i, titles[i], base, 936);
        section(i, titles[i], base + "-small", 440);
      }
    }
  }
}
