import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Under Sail. The royal pennant, a sunlit mainsail passing the camera and a breaking green sea. */
public final class Crossing {
  static final String ASSETS = "app/src/main/assets/";
  static final BufferedImage page = new BufferedImage(1024, 1024, BufferedImage.TYPE_INT_ARGB);

  // Preserve the hand-inked rigging, windows and gunports in the night palette.
  static int flagship(int base, int x, int y) {
    int r = base >> 16 & 255, g = base >> 8 & 255, b = base & 255;
    if (g > 100 && r > 225 && b < 145) return base;
    if (y > 137) {
      if (r > 170) return base;
      return Tempest.mix(base, 0x10102e, .43);
    }
    if (r < 48 || r < b * .88) return base;
    double shade = (r - 49) / 172.;
    int paint = Tempest.mix(0x211844, 0xbe72fb, shade);
    if (y < 32 && x > 84 && x < 152 && r > 189) paint = Tempest.mix(0x743580, 0xffdb88, shade);
    // Gold trim below the yards, and a three-point crown on the main course.
    if (r > 95 && ((y >= 78 && y < 80 && x > 101 && x < 166) || (y == 95 && x > 45 && x < 89)))
      paint = 0xf7c167;
    double u = abs(x - 127), v = y - 104;
    if (u < 12 && v <= 6 && v >= -9 && (v >= 3 || v >= -8 + u * 1.17 || v >= 6 - u * 1.17)) {
      paint = v > 1 && v < 3 ? 0x734064 : v < 0 ? 0xffefaa : 0xffac54;
      if (u + abs(v) < 2) paint = 0x793379;
    }
    return paint;
  }

  static void pennants() throws Exception {
    BufferedImage ship = ImageIO.read(new File(ASSETS + "clipper.png"));
    for (int k = 0; k < 8; k++) {
      int x0 = k % 4 * 248, y0 = k / 4 * 192;
      for (int y = 0; y < 192; y++)
        for (int x = 0; x < 248; x++) {
          int src = ship.getRGB(x + x0, y + y0);
          if (src >>> 24 == 0) continue;
          int rgb = flagship(Tempest.palette(src, x, y, true), x, y);
          if (y > 0 && ship.getRGB(x + x0, y + y0 - 1) >>> 24 == 0 && x < 215)
            rgb = Tempest.mix(rgb, 0xffdbb1, .6);
          page.setRGB(x0 + x, y0 + y, rgb | 0xff000000);
        }
    }
    Squall.wreck(page, 0, page, 768, 384);
  }

  static void canvas() {
    for (int y = 0; y < 384; y++) {
      double left = 40 + .22 * y + 9 * sin(y * .01), span = 667 - 78 * pow((y - 175) / 240., 2);
      for (int x = 0; x < 768; x++) {
        double u = x - left;
        if (u < 0 || u > span) continue;
        double v = y + 14 * cos(u * .018) - 5 * sin(u * .047 + y * .003);
        double roll = cos(u * .03 + .55 * cos(v * .011)) + .46 * sin(u * .058 - v * .002);
        double f = .64 + roll * .178 + .16 * sin(v * .009 + u * .005) - .36 * pow(u / span, 5);
        double noise = Tempest.n(.074 * u, .099 * v);
        f = floor((f + noise * .076) * 10) * .10;
        int color = Tempest.mix(0x9d4532, 0xffedbb, f);
        double seam = (v + 150 - .08 * u) % 78;
        if (seam < 2.5 || seam > 76) color = Tempest.mix(color, 0x532332, .34);
        else if (seam < 5 && (x % 8) < 5) color = Tempest.mix(color, 0xfffbd8, .65);
        double edge = min(u, span - u);
        if (edge < 11 || (edge > 16 && edge < 20)) color = Tempest.mix(0x151d38, 0x25537a, f);
        if (edge < 3) color = 0xfff6b0;
        if (edge > 28 && edge < 30 && (y % 11) < 6) color = 0x893d2e;
        double a = (u - span * .48) * .92, b = (v - 180) * 1.04;
        double d = hypot(a, b), diagonal = abs(a) + abs(b);
        double ray =
            min(
                max(abs(a), abs(b)) * .34 + min(abs(a), abs(b)) * 1.18,
                diagonal * .47 + abs(abs(a) - abs(b)) * 1.44);
        if (abs(d - 97) < 4 || abs(d - 87) < 1.6 || ray < 63) {
          color = Tempest.mix(0x0d1d39, 0x0d7191, f);
          if (ray < 58 && a * b > 0) color = Tempest.mix(0x082845, 0x1e9fb4, f);
          if (diagonal < 47) color = Tempest.mix(0xc07846, 0xffdd8a, f);
          if (diagonal < 21) color = 0x142741;
        }
        if ((x * 59 + y * 17) % 11 == 0 && noise < .45) color = Tempest.mix(color, 0x5f2027, .072);
        page.setRGB(x, 384 + y, color | 0xff000000);
      }
    }
  }

  // A broad lip, backlit filaments and foam islands breaking into little cells.
  static void surf() {
    for (int x = 0; x < 1024; x++) {
      double top =
          66
              + 16 * cos(x * .028)
              + 12 * sin(x * .017 + 1)
              + 6 * cos(x * .059)
              + 15 * Tempest.n(x * .078, 3)
              + 7 * Tempest.n(x * .27, 0);
      for (int y = 0; y < 256; y++) {
        double a = y - top;
        double n = Tempest.n(x * .031 + y * .008, y * .049);
        double foam = Tempest.n(x * .16, y * .19);
        double f = Tempest.n((x + y * .51) * .013, .062 * y);
        double ratio = .42 * n + .29 * foam + .29 * f;
        if (a < 0 && (ratio < .66 - a * .0029 || foam < .75)) continue;
        int color;
        if (a < 7 || (a < 85 && ratio > .37 + a * .0045)) {
          color = Tempest.mix(0x7ecfd8, 0xfefff8, round((ratio - .24) * 12) / 6.);
        } else {
          double light = .48 * n + .36 * f + .14 * foam + max(0, 1 - a / 66) * .44;
          light = ceil(light * 13) / 13.;
          color = Tempest.mix(0x075677, 0x52d2c9, light);
          color = Tempest.mix(color, 0x06364f, (a - 32.) / 139.);
          if (a > 10 && a < 98 && (n < .14 || n > .89)) color = Tempest.mix(color, 0xe9fff0, .56);
        }
        page.setRGB(x, y + 768, Squall.alpha(color, min(1, (256 - y) / 32.)));
      }
    }
  }

  public static void main(String[] args) throws Exception {
    pennants();
    canvas();
    surf();
    ImageIO.write(page, "png", new File(ASSETS + "crossing.png"));
  }
}
