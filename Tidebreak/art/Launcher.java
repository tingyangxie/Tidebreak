import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Launcher art on a 108-unit grid. The compass sail stays inside the circular mask. */
public final class Launcher extends Artwork {
  static final int NAVY = 0x08172e, WHITE = 0xfff9d4, AQUA = 0x43f4dc;

  static void sky() {
    for (int y = 0; y < 108; y++) rect(blend(0x081c48, 0x22c6d0, (y - 14) / 52.), 0, y, 108, 1);
    for (int i = 0; i < 2; i++) {
      color(i == 0 ? 0xffab48 : 0xffdf75);
      g.fillOval(24 + i, 30 + i, 43 - 2 * i, 43 - 2 * i);
    }
    for (int i = 0; i < 4; i++) {
      int x = 18 + i * 19, y = 48 + (i % 3) * 5;
      rect(0xffb460, x - 9, y, 24, 3);
      rect(WHITE, x - 8, y - 1, 19, 1);
      rect(WHITE, x - 3, y - 3, 7, 2);
    }
    for (int x : new int[] {32, 70, 79}) {
      int y = x == 32 ? 34 : x == 70 ? 31 : 44;
      rect(WHITE, x - 2, y, 5, 1);
      rect(WHITE, x, y - 3, 1, 7);
    }
    rect(0x096385, 0, 62, 108, 46);
    for (int i = 0; i < 47; i++)
      rect(i % 2 == 0 ? 0xffb235 : 0xffec94, 20 + i * 17 % 43, 62 + i * 7 % 16, 2 + i % 8, 1);
    poly(0x0a375d, 0, 58, 20, 66, 55, 81, 95, 60, 108, 61, 108, 108, 0, 108);
    poly(0x0a2044, 0, 71, 32, 78, 62, 84, 108, 66, 108, 108, 0, 108);
  }

  static void clipper() {
    // Forked ensign, mast, stays and forward jib.
    rect(NAVY, 51, 22, 4, 48);
    rect(GOLD, 52, 23, 1, 42);
    poly(NAVY, 52, 23, 63, 25, 72, 24, 68, 29, 71, 32, 63, 33, 52, 31);
    poly(AQUA, 54, 25, 64, 27, 68, 26, 65, 29, 67, 30, 63, 31, 54, 29);
    line(NAVY, 52, 31, 23, 67);
    line(NAVY, 54, 32, 79, 62);
    poly(NAVY, 39, 48, 39, 63, 24, 66);
    poly(WHITE, 37, 53, 36, 61, 28, 63);
    poly(NAVY, 69, 46, 81, 59, 71, 61);
    poly(0xffae54, 71, 50, 78, 58, 73, 58);
    // Curved canvas with a broad dark seam.
    poly(NAVY, 36, 36, 68, 32, 68, 41, 72, 52, 74, 60, 61, 59, 47, 61, 32, 65, 35, 57, 37, 47);
    poly(0xffb247, 39, 38, 66, 35, 66, 43, 71, 58, 61, 57, 46, 59, 35, 62, 39, 51);
    poly(0xffdf87, 40, 38, 65, 35, 65, 45, 69, 56, 54, 55, 37, 60, 40, 51);
    poly(WHITE, 41, 39, 63, 36, 63, 44, 66, 53, 51, 54, 38, 57, 41, 49);
    poly(0x083e5a, 52, 37, 56, 44, 64, 46, 56, 50, 54, 58, 50, 51, 42, 49, 49, 45);
    poly(0x18aeba, 53, 41, 55, 46, 60, 46, 54, 48, 53, 54, 51, 48, 46, 48, 52, 46);
    poly(GOLD, 53, 44, 56, 47, 53, 50, 50, 47);
    // Deep hull, brass strake and gunports.
    poly(NAVY, 21, 64, 43, 66, 67, 63, 82, 57, 80, 66, 73, 76, 53, 80, 36, 78);
    poly(0xa13d28, 28, 67, 48, 69, 67, 65, 79, 61, 76, 68, 67, 74, 45, 76, 37, 74);
    poly(GOLD, 27, 66, 45, 67, 68, 64, 80, 59, 79, 62, 68, 66, 45, 70, 30, 68);
    for (int i = 0; i < 5; i++) rect(NAVY, 37 + 8 * i, 70 - i * i / 4, 4, 4);
    poly(0xf17a29, 35, 73, 50, 75, 65, 72, 76, 68, 67, 75, 49, 78);
    poly(0x036c99, 13, 62, 34, 72, 52, 80, 72, 74, 94, 58, 85, 79, 64, 87, 43, 88, 22, 78);
    poly(AQUA, 17, 64, 38, 74, 56, 81, 72, 72, 92, 60, 78, 75, 58, 83, 40, 80, 26, 74);
    poly(0xe5ffff, 18, 63, 31, 69, 38, 75, 48, 79, 34, 76, 25, 71);
    poly(0xe5ffff, 59, 80, 71, 72, 89, 61, 79, 71, 66, 79);
    for (int i = 0; i < 6; i++) {
      rect(0xe5ffff, 21 + i * 3, 60 + i * 2 + (i % 2) * 3, 2, 2);
      rect(AQUA, 78 + i * 2, 73 - i * 3, 2, 2);
    }
  }

  static void output(BufferedImage image, String name, int size, int inset, boolean rounded)
      throws Exception {
    BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D ctx = out.createGraphics();
    if (rounded)
      ctx.setClip(
          new java.awt.geom.RoundRectangle2D.Double(0, 0, size, size, size * .36, size * .36));
    ctx.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    ctx.drawImage(image, 0, 0, size, size, inset, inset, 108 - inset, 108 - inset, null);
    ctx.dispose();
    ImageIO.write(out, "PNG", new File(name + ".png"));
  }

  public static void main(String[] args) throws Exception {
    String dir = "app/src/main/res/drawable-nodpi/";
    canvas(108, 108);
    sky();
    g.dispose();
    BufferedImage bg = img;
    output(bg, dir + "tide_sky", 432, 0, false);
    canvas(108, 108);
    clipper();
    g.dispose();
    output(img, dir + "tide_ship", 432, 0, false);
    g = bg.createGraphics();
    g.drawImage(img, 0, 0, null);
    g.dispose();
    // Cut out the compass, rail and ports for Android's single-color themed icons.
    for (int y = 0; y < 108; y++)
      for (int x = 0; x < 108; x++) {
        int pixel = img.getRGB(x, y);
        int rgb = pixel & 0xffffff;
        boolean cut =
            rgb == 0x083e5a
                || rgb == 0x18aeba
                || rgb == GOLD && y > 40
                || y >= 65 && y < 74 && rgb == NAVY && x >= 37 && x < 73;
        img.setRGB(x, y, pixel == 0 || cut ? 0 : 0xffffffff);
      }
    output(img, dir + "tide_mono", 432, 0, false);
    output(bg, dir + "crest", 256, 12, true);
    output(bg, "art/tidebreak-icon", 512, 12, false);
  }
}
