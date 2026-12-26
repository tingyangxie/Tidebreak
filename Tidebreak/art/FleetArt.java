import static java.lang.Math.*;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/**
 * Original turntable sprites for Tidebreak. This generator runs offline with JDK 17. Project the
 * geometry onto a subpixel depth buffer, then pick a single pigment per pixel to keep linework and
 * glints sharp at low resolutions.
 */
public class FleetArt {
  private static final int TILE = 96, SCALE = 3, SIZE = TILE * SCALE;
  private static final int INK = 0x17182c,
      DARK = 0x322239,
      WOOD = 0x79402c,
      BRASS = 0xe18a35,
      GOLD = 0xffcc59,
      SUN = 0xfff5bd,
      BONE = 0xffe8ae,
      ROPE = 0x56302d;

  private static final int[][] CLOTH = {
    {0x3c6b89, 0x729caa, 0x9ebfc4, 0xc8d9cd, 0xede8c8, 0xfff4d2, 0xfffce0},
    {0x571b37, 0x8b2135, 0xb72c34, 0xd83d31, 0xf25638, 0xff7650, 0xffa46a},
    {0x1b1038, 0x2f1b52, 0x502177, 0x743899, 0x9850c4, 0xbf72dc, 0xe998ff}
  };
  private static final int[][] LIVERY = {
    {0x0e2b51, 0x124b72, 0x097f9c, 0x09b8c9, 0x60f8e6},
    {0x661f34, 0xaa2732, 0xe73932, 0xff652c, 0xffd480},
    {0x371245, 0x601675, 0x9934be, 0xb756ee, 0xe899ff}
  };
  private static final int[][] OAK = {
    {0x421f2b, 0x623029, 0x8d482d, 0xb56134, 0xd98443, 0xeaa758},
    {0x342336, 0x583031, 0x82412d, 0xa75034, 0xc76c40, 0xe69150},
    {0x211832, 0x312038, 0x472638, 0x623134, 0x884734, 0xbc7140}
  };

  private final int type;
  private final int[] cloth, livery, oak;
  private final double c, s;
  private final double[] depth = new double[SIZE * SIZE];
  private final int[] colors = new int[SIZE * SIZE];

  private record P(double x, double y, double d) {}

  private P p(double u, double v, double h) {
    double dx = u * c - v * s, dy = u * s + v * c;
    return new P((48 + dx) * SCALE, (55 + dy * .81 - h * .60) * SCALE, dy * .60 + h * .81);
  }

  private FleetArt(int type, int bearing) {
    this.type = type;
    cloth = CLOTH[type];
    livery = LIVERY[type];
    oak = OAK[type];
    double a = bearing * PI / 32;
    c = cos(a);
    s = sin(a);
    Arrays.fill(depth, Double.NEGATIVE_INFINITY);
  }

  private static double sat(double t) {
    return max(0, min(1, t));
  }

  private static int tone(int[] pal, double t) {
    return pal[(int) round(sat(t) * (pal.length - 1))];
  }

  private void ink(int idx, double d, int rgb) {
    if (d >= depth[idx]) {
      depth[idx] = d;
      colors[idx] = rgb;
    }
  }

  private void tri(int rgb, P a, P b, P c) {
    int xl = max(0, (int) min(a.x, min(b.x, c.x))),
        xh = min(SIZE - 1, (int) max(a.x, max(b.x, c.x)));
    int yl = max(0, (int) min(a.y, min(b.y, c.y))),
        yh = min(SIZE - 1, (int) max(a.y, max(b.y, c.y)));
    double x1 = b.x - a.x, y1 = b.y - a.y, x2 = c.x - a.x, y2 = c.y - a.y;
    double area = x1 * y2 - x2 * y1;
    if (abs(area) < 1e-6) return;
    for (int y = yl; y <= yh; y++)
      for (int x = xl; x <= xh; x++) {
        double u = x + .5 - a.x, v = y + .5 - a.y;
        double f = (u * y2 - v * x2) / area, g = (v * x1 - u * y1) / area;
        if (f >= -1e-7 && g >= -1e-7 && f + g <= 1.0000001)
          ink(y * SIZE + x, a.d + (b.d - a.d) * f + (c.d - a.d) * g, rgb);
      }
  }

  private void quad(int rgb, P a, P b, P c, P d) {
    tri(rgb, a, b, c);
    tri(rgb, a, c, d);
  }

  private void stroke(int rgb, double width, P a, P b) {
    double r = .5 * width * SCALE, dx = b.x - a.x, dy = b.y - a.y;
    int xl = max(0, (int) (min(a.x, b.x) - r)), xh = min(SIZE - 1, (int) (max(a.x, b.x) + r));
    int yl = max(0, (int) (min(a.y, b.y) - r)), yh = min(SIZE - 1, (int) (max(a.y, b.y) + r));
    double denom = dx * dx + dy * dy;
    for (int y = yl; y <= yh; y++)
      for (int x = xl; x <= xh; x++) {
        double u = x + .5 - a.x, v = y + .5 - a.y;
        double t = denom < 1e-6 ? 0 : sat((u * dx + v * dy) / denom);
        u -= t * dx;
        v -= t * dy;
        if (u * u + v * v <= r * r) ink(y * SIZE + x, a.d + t * (b.d - a.d) + .20 * width, rgb);
      }
  }

  private void bead(int rgb, double radius, P pos) {
    stroke(rgb, 2 * radius, pos, pos);
  }

  private void bar(
      int rgb, double width, double u, double v, double h, double x, double y, double z) {
    stroke(rgb, width, p(u, v, h), p(x, y, z));
  }

  private double beam(double u) {
    double mid = type == 2 ? 11.2 : type == 1 ? 9.35 : 10.4;
    if (u < -12) return mid * (1 - .29 * pow((-12 - u) / 11, 1.6));
    if (u > 4) return mid * max(.04, 1 - pow((u - 4) / 23, 2));
    return mid;
  }

  private double rail(double u) {
    return 8.4 + max(0, -u - 13) * .30 + max(0, u - 15) * .29;
  }

  private P side(double u, double v, double f) {
    return p(u * (.915 + .085 * f), v * beam(u) * (.896 + .104 * f), f * rail(u));
  }

  private void hull() {
    for (int sign : new int[] {-1, 1}) {
      for (int u = -23; u < 27; u++) {
        double sun = .50 - .22 * sign * c + .19 * sign * s;
        for (int layer = 0; layer < 9; layer++) {
          double f = layer / 9., g = (layer + 1) / 9.;
          int color =
              switch (layer) {
                case 0 -> 0x132b46;
                case 1 -> INK;
                case 2, 3 -> tone(oak, sun * .66 + (layer - 2) * .13);
                case 4 -> type == 0 ? 0x36c1d8 : GOLD;
                case 5 -> type == 2 ? 0x302038 : livery[0];
                case 6 -> tone(livery, .34 + sun * .70);
                case 7 -> DARK;
                default -> sun > .41 ? GOLD : BRASS;
              };
          if (layer == 2 && u % 7 == 0) color = oak[0];
          quad(
              color,
              side(u, sign, f),
              side(u + 1, sign, f),
              side(u + 1, sign, g),
              side(u, sign, g));
        }
        // Short varnished boards between the strakes.
        for (int v = 0; v < 6; v++) {
          double w = v / 6., q = (v + 1) / 6.;
          double light = .78 - .30 * w * w + .11 * sin(v * 9 + sign) - .07 * cos(u * .35);
          if ((u + v * 7 + 50) % 15 == 0) light -= .12;
          if (abs(u + 4) < 4 && v < 3) light -= .23;
          quad(
              tone(oak, light),
              p(u, w * beam(u) * sign, rail(u)),
              p(u + 1, w * beam(u + 1) * sign, rail(u + 1)),
              p(u + 1, q * beam(u + 1) * sign, rail(u + 1)),
              p(u, q * beam(u) * sign, rail(u)));
        }
        stroke(u % 7 == 0 ? GOLD : BRASS, 1.15, side(u, sign, 1), side(u + 1, sign, 1));
      }
      // Broadside guns in iron cradles.
      for (int u = -11; u <= 13; u += type == 2 ? 4 : 6) {
        double w = beam(u);
        bar(INK, 2.6, u, (w - 2.5) * sign, 9.2, u, (w + 1.85) * sign, 9.5);
        bar(0x737486, 1.1, u, (w - 2) * sign, 10, u, (w + 1.3) * sign, 10.3);
        bead(INK, .95, p(u, (w + 1.85) * sign, 9.8));
      }
      bar(GOLD, 1.55, 17, sign * beam(17), 9.9, 27, 0, 12.4);
      bar(SUN, .83, 20, sign * beam(20) * .88, 10.3, 27, 0, 13.1);
    }
    for (int layer = 0; layer < 15; layer++) {
      int rgb = layer == 0 ? INK : layer % 5 == 0 ? BRASS : layer % 5 == 1 ? oak[0] : oak[1];
      double u = layer < 11 ? -21. - layer * .18 : -23;
      bar(rgb, 1.62, u, -7, layer, u, 7, layer);
    }
    // Raised sterncastle, inset luminous windows and corner lamps.
    for (int sign : new int[] {-1, 1}) {
      quad(
          oak[2],
          p(-23, sign * 7, 9),
          p(-14, sign * 7, 9),
          p(-15, sign * 7, 15),
          p(-23, sign * 7, 15));
      bar(GOLD, 1.4, -23, sign * 7, 15, -15, sign * 7, 15);
      bar(BRASS, 1.05, -23, sign * 7, 11, -15, sign * 7, 11);
      for (int u = -21; u <= -16; u += 3) bar(INK, 1.3, u, sign * 7.1, 12, u, sign * 7.1, 14);
      P lamp = p(-21, sign * 6.9, 17);
      bead(INK, 2.15, lamp);
      bead(GOLD, 1.55, p(-21, sign * 6.9, 17.55));
      bead(SUN, .88, p(-21, sign * 6.9, 18));
    }
    for (int u = -23; u <= -14; u++)
      bar(u == -23 || u == -14 ? GOLD : oak[u % 3 == 0 ? 3 : 4], 1.28, u, -6.6, 15, u, 6.6, 15);
    for (int j = -1; j <= 1; j++) {
      bar(INK, 3.6, -23.8, j * 4, 8, -23.8, j * 4, 11);
      bar(GOLD, 2.1, -24.4, j * 4, 8, -24.4, j * 4, 11);
    }
    bar(livery[1], 1.7, -23.3, -6, 14, -23.3, 6, 14);
    bar(GOLD, 1.3, -23.3, -6, 15, -23.3, 6, 15);
    for (int v = -4; v < 5; v += 2) bar(oak[2], .92, -22, v, 15.9, -15, v, 15.9);
    bar(livery[1], 3.2, -20.4, -3, 16.2, -20.4, 3, 16.2);
    bar(livery[3], 1.6, -20.8, -3, 17.1, -20.8, 3, 17.1);
    bead(GOLD, 1.05, p(-20.5, 0, 18.3));
    // Bowsprit.
    bar(INK, 2.3, 18, 0, 10.7, 34, 0, 15.5);
    bar(BRASS, 1.6, 18, 0, 11.5, 34, 0, 16.3);
    bead(GOLD, 1.25, p(33, 0, 16.4));
    for (int sign : new int[] {-1, 1}) {
      bar(ROPE, .78, 34, 0, 15, 20, sign * 5.4, 10);
      if (type == 2) {
        bar(BRASS, 2.3, 19, sign * 6, 13, 29, sign * 5, 18);
        bar(GOLD, 1.8, 29, sign * 5, 18, 27, sign * 5, 22);
        bar(SUN, .83, 27, sign * 5, 22, 25, sign * 6, 23);
        bar(GOLD, 1.1, -22, sign * 7, 15, -26, sign * 8, 21);
        bar(livery[2], 2.9, -23, sign * 7, 16, -26, sign * 8, 19);
      }
    }
  }

  private void shrouds(double u, double height) {
    for (int sign : new int[] {-1, 1}) {
      for (int i = -1; i <= 1; i += 2)
        bar(ROPE, .65, u, 0, height - 5, u + i * 6.2, sign * 9.2, 10);
      bar(BRASS, .76, u, 0, height - 4, u + 4.3, sign * 8.8, 11.2);
    }
    bar(INK, 2.5, u, 0, 9, u, 0, height);
    bar(BRASS, 1.5, u, 0, 10, u, 0, height + .5);
    bead(GOLD, 1.58, p(u, 0, height));
  }

  private P sheetPoint(double u, double top, double half, double drop, double q, double t) {
    double wind = sin(PI * t), edge = 1 - q * q;
    double side = c * c;
    double bow = wind * (1.15 + side * (3.1 + 1.8 * edge)) + t * (2.1 + 2.1 * edge) * side;
    double v = half * q * (.83 + .17 * t);
    double foot = t * t * (.35 + 1.2 * edge);
    if (type == 2) foot += 1.4 * pow(t, 5) * abs(cos(PI * q * 2));
    return p(u + bow - .42 * q * q, v, top - drop * t - .58 * edge * wind - foot);
  }

  private int canvasColor(double q, double t, boolean crest, boolean topsail) {
    double light = .37 + .57 * sin(PI * (t + .035)) - .49 * pow(abs(q), 2);
    light -= .13 * q * s;
    light += .075 * sin(19 * q - .58 * t) - .18 * t * t;
    if (abs(q) > .94) return t > .75 ? oak[1] : cloth[1];
    if (t < .10) return type == 0 ? livery[0] : cloth[0];
    if (t > .925) return type == 2 ? BRASS : type == 1 ? cloth[0] : livery[2];
    if (t > .73) return type == 0 ? livery[3] : type == 2 ? livery[2] : BONE;
    if (!crest && type == 1 && t < .16) return cloth[0];
    if (crest) {
      double x = q * 9, y = (t - .39) * 13;
      if (type == 0) {
        if (abs(x) + abs(y) < 1.4) return GOLD;
        if (abs(x) + abs(y) < 3.36) return livery[1];
        if (abs(y + .6 * abs(x) - 1.5) < .89 && abs(x) < 5.7) return livery[1];
      } else if (type == 1) {
        if (abs(x) + abs(y) < 2.58) return BONE;
        if (abs(y) + abs(x) * .35 < 1.23 && abs(x) < 5.4) return SUN;
      } else {
        if (abs(x) + abs(y) < 1.82) return GOLD;
        if (abs(x) + abs(y) < 3.4) return livery[3];
        if (abs(y + .43 * abs(x) - 1.2) < 1.04 && abs(x) < 6.6) return GOLD;
      }
    }
    if (topsail && type == 2 && abs(q) < .12) return livery[2];
    return tone(cloth, light);
  }

  private void sail(double u, double top, double half, double drop, boolean crest, boolean upper) {
    int columns = 42, rows = 22;
    P[] prev = new P[columns + 1], next = new P[columns + 1];
    for (int j = 0; j <= rows; j++) {
      double t = (double) j / rows;
      for (int i = 0; i <= columns; i++) {
        double q = 2. * i / columns - 1;
        next[i] = sheetPoint(u, top, half, drop, q, t);
        if (i > 0 && j > 0) {
          int col = canvasColor(q - 1. / columns, t - .5 / rows, crest, upper);
          quad(col, prev[i - 1], prev[i], next[i], next[i - 1]);
        }
      }
      P[] temp = prev;
      prev = next;
      next = temp;
    }
    double w = half * .83 + 1;
    bar(INK, 1.7, u, -w, top, u, w, top);
    bar(BRASS, .88, u, -w, top + .8, u, w, top + .8);
    for (int sign : new int[] {-1, 1}) {
      bead(GOLD, 1, p(u, w * sign, top + .4));
      stroke(ROPE, .76, p(u, w * sign, top), p(u, 0, top + 5));
      P vertex = sheetPoint(u, top, half, drop, sign, 1);
      stroke(ROPE, .73, vertex, p(u - 3, sign * 9, 10));
    }
  }

  private void triangleSail(double u, double height, double extent, boolean front) {
    double du = front ? 1 : -1;
    P head = p(u, 0, height), toe = p(u + du * extent, 0, 16.2), heel = p(u + du * 2.1, 0, 13.8);
    stroke(ROPE, .9, head, toe);
    for (int i = 0; i < 10; i++) {
      double a = i / 10., b = (i + 1) / 10.;
      P in = p(u + du * (.6 + 1.6 * a), 1.2 * sin(a * PI), height + (14.6 - height) * a);
      P out = p(u + du * (.6 + (extent - 1.8) * a), 0, height + (16.8 - height) * a);
      P in2 = p(u + du * (.6 + 1.6 * b), 1.2 * sin(b * PI), height + (14.6 - height) * b);
      P out2 = p(u + du * (.6 + (extent - 1.8) * b), 0, height + (16.8 - height) * b);
      int rgb =
          i == 9
              ? livery[2]
              : i == 8 && type == 2
                  ? GOLD
                  : i == 7 && type == 1 ? BONE : tone(cloth, .43 + .43 * sin(a * PI) - a * .29);
      quad(rgb, in, out, out2, in2);
    }
    stroke(ROPE, .82, toe, heel);
  }

  private void pennant(double u, double h, double phase) {
    // A prevailing wind keeps the flag legible when motion points into the screen.
    P origin = p(u, 0, h);
    double dx = -15 * c + 9 * s * s, dy = -11 * exp(-.016 * dx * dx) - s;
    double norm = hypot(dx, dy), nx = -dy / norm, ny = dx / norm;
    P[] prev = new P[4], next = new P[4];
    for (int i = 0; i <= 18; i++) {
      double t = i / 18.;
      double wave = sin(PI * 2 * t - phase) * sat(t * 3.5) * (.65 + t * .92);
      double w = 3.28 - .55 * t;
      double x = origin.x / SCALE + dx * t + nx * 1.25 * wave;
      double y = origin.y / SCALE + dy * t + ny * 1.25 * wave;
      double fork = sat((t - .67) / .33);
      double[] cuts = {-w, -w * fork, w * fork, w};
      for (int j = 0; j < 4; j++) {
        next[j] = new P((x + nx * cuts[j]) * SCALE, (y + ny * cuts[j]) * SCALE, origin.d + 2);
      }
      if (i > 0) {
        int rgb = tone(livery, .74 - .24 * wave);
        quad(rgb, prev[0], next[0], next[1], prev[1]);
        quad(rgb, prev[2], next[2], next[3], prev[3]);
      }
      P[] temp = prev;
      prev = next;
      next = temp;
    }
    bead(SUN, 1.25, p(u, 0, h + 1.2));
  }

  private void rig() {
    double mainU = type == 1 ? -1.8 : -5.4, foreU = 12.2;
    double main = type == 2 ? 48 : type == 0 ? 45 : 42;
    double fore = type == 2 ? 37 : 35;
    shrouds(mainU, main);
    if (type == 1) {
      // A low, fast cutter with a single tall red square rig and a light staysail.
      triangleSail(mainU, main - 5, 34, true);
      sail(mainU, main - 7, 10, 9.7, false, true);
      sail(mainU, main - 19, 15, 12.5, true, false);
      bead(SUN, 1.25, p(mainU, 0, main + 1.2));
      bar(ROPE, .86, mainU, 0, main - 5, -20, 0, 17);
      bar(INK, 1.3, -19, 0, 15, -19, 0, 23);
      bar(livery[2], 2.55, -19, 0, 22, -26, 0, 21);
      return;
    }
    shrouds(foreU, fore);
    bar(ROPE, .76, mainU, 0, main - 3, foreU, 0, fore - 2);
    triangleSail(foreU, fore - 3, 20.5, true);
    if (type == 2) {
      shrouds(-17.6, 34);
      sail(-17.6, 29, 8.5, 10.7, false, false);
    } else triangleSail(mainU, main - 6, 16.5, false);
    sail(mainU, main - 7, type == 2 ? 12 : 11.4, 9.7, false, true);
    sail(mainU, main - 19, type == 2 ? 15 : 14.2, 12.9, true, false);
    sail(foreU, fore - 5, 8.9, 7.8, false, true);
    sail(foreU, fore - 14.4, 10.9, 9.8, true, false);
    bead(SUN, 1.25, p(mainU, 0, main + 1.2));
  }

  private void resolve(BufferedImage atlas, int x0, int y0) {
    int[] pigments = new int[SCALE * SCALE];
    int[] tile = new int[TILE * TILE];
    for (int y = 0; y < TILE; y++)
      for (int x = 0; x < TILE; x++) {
        int found = 0;
        for (int j = 0; j < SCALE; j++)
          for (int i = 0; i < SCALE; i++) {
            int col = colors[(y * SCALE + j) * SIZE + x * SCALE + i];
            if (col != 0) pigments[found++] = col;
          }
        if (found < 3) continue;
        int best = 0, winning = 0;
        for (int i = 0; i < found; i++) {
          int n = 0;
          for (int j = 0; j < found; j++) if (pigments[j] == pigments[i]) n++;
          if (n > winning) {
            best = pigments[i];
            winning = n;
          }
        }
        tile[y * TILE + x] = best;
      }
    for (int i = TILE; i < tile.length - TILE; i++) {
      int col = tile[i];
      if (col == 0
          && (tile[i - 1] != 0 || tile[i + 1] != 0 || tile[i - TILE] != 0 || tile[i + TILE] != 0))
        col = INK;
      if (col != 0) atlas.setRGB(x0 + i % TILE, y0 + i / TILE, 0xff000000 | col);
    }
  }

  public static void main(String[] args) throws Exception {
    BufferedImage atlas = new BufferedImage(8 * TILE, 24 * TILE, BufferedImage.TYPE_INT_ARGB);
    // Only the pixels changed by a flag need a second texture. Each flag is still
    // depth-tested against the mast and sails for every bearing and phase.
    BufferedImage flags = new BufferedImage(32 * 52, 48 * 36, BufferedImage.TYPE_INT_ARGB);
    for (int i = 0; i < 192; i++) {
      FleetArt f = new FleetArt(i / 64, i % 64);
      f.hull();
      f.rig();
      int x0 = i % 8 * TILE, y0 = i / 8 * TILE;
      f.resolve(atlas, x0, y0);
      int[] colors = f.colors.clone();
      double[] depth = f.depth.clone();
      for (int j = 0; j < 8; j++) {
        System.arraycopy(colors, 0, f.colors, 0, colors.length);
        System.arraycopy(depth, 0, f.depth, 0, depth.length);
        f.pennant(f.type == 1 ? -1.8 : -5.4, f.type == 2 ? 48 : f.type == 0 ? 45 : 42, j * PI / 4);
        BufferedImage posed = new BufferedImage(TILE, TILE, BufferedImage.TYPE_INT_ARGB);
        f.resolve(posed, 0, 0);
        int id = i * 8 + j;
        for (int y = 0; y < TILE; y++)
          for (int x = 0; x < TILE; x++) {
            int rgb = posed.getRGB(x, y);
            if (rgb == atlas.getRGB(x0 + x, y0 + y)) continue;
            if (x < 22 || x >= 74 || y < 6 || y >= 42 || rgb == 0)
              throw new AssertionError("Bad flag crop " + id + " at " + x + "," + y);
            flags.setRGB((id % 32) * 52 + x - 22, (id / 32) * 36 + y - 6, rgb);
          }
      }
    }
    ImageIO.write(flags, "png", new File("app/src/main/assets/pennants.png"));
    ImageIO.write(atlas, "png", new File("app/src/main/assets/fleet.png"));
  }
}
