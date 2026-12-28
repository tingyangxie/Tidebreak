import static java.lang.Math.*;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Intermediate light between Horizon and Tempest, moving cloud banks and in-camera transitions. */
public final class Squall {
  static final String ASSETS = "app/src/main/assets/";
  static final BufferedImage air = new BufferedImage(1280, 1024, BufferedImage.TYPE_INT_ARGB);
  static final BufferedImage sea = new BufferedImage(1280, 1504, BufferedImage.TYPE_INT_ARGB);
  static final Random random = new Random(60041);

  static double noise(double x, double y) {
    return Tempest.n(x, y);
  }

  static int mix(int a, int b, double f) {
    return Tempest.mix(a, b, f);
  }

  static int alpha(int rgb, double a) {
    return rgb | (int) (max(0, min(1, a)) * 255) << 24;
  }

  static double steps(double v, int n) {
    return floor(v * n) / n;
  }

  // A valley of light under an advancing shelf cloud. Lines converge on the submerged sun.
  static void dusk() {
    for (int x = 0; x < 1024; x++) {
      double dx = x - 492;
      double headland =
          265 - steps(30 * noise(x * .011, 24) + 6 * noise(x * .13, 4), 1) * min(1, abs(dx) / 149);
      double shoal = 281 - 21 * noise(x * .013, 74) - 9 * noise(x * .043, 23);
      for (int y = 0; y < 284; y++) {
        double dy = 216 - y;
        double glow = exp(-hypot(dx * .63, dy) / 159);
        double a = Tempest.air(x + 340, y * 2.62 + 893);
        double z = Tempest.air(x + 120 * a, y * 2.36 - 40 * a + 95);
        double f = z + .32 * (1 - y / 234.) + .047 * abs(dx) / 290. - .08 * glow;
        int c = mix(0x26375f, 0xa58092, y / 240.);
        c = mix(c, 0xf69572, (glow - .21) * 1.43);
        c = mix(c, 0xffdb84, pow(glow, 3.4) * 1.68);
        if (hypot(dx, dy) < 35) c = 0xfff5bf;
        if (f > .376) {
          int body =
              f > .8
                  ? 0x101d40
                  : f > .684 ? 0x232e52 : f > .595 ? 0x38436c : f > .49 ? 0x50537a : 0x916b82;
          double glint = (1 - abs(f - .404) * 15) * glow + max(0, a - .41) * glow * .9;
          c = mix(c, mix(body, 0xffc68d, glint), (f - .376) * 13);
        }
        double shaft = noise((x + y * .46) / 51, 9) + .38 * noise((x + y * .46) / 12, 67);
        c =
            mix(
                c,
                0xffbb89,
                steps(
                    max(0, shaft - .67) * (.32 + .26 * glow) * min(1, max(0, 1 - abs(dy) / 92)),
                    13));
        if (y > headland) c = mix(0x554e74, 0xbd7986, .87 * glow);
        if (y > shoal + 2 * noise(x / 3., 1)) c = mix(0x232e50, 0x77475e, glow);
        if (y > 279) c = mix(c, 0xa49ec1, .17);
        air.setRGB(x, y, 0xff000000 | c);
      }
      for (int y = 284; y < 448; y++) {
        double d = (y - 284.) / 164;
        double w = x / (.78 + 1.4 * d);
        double l = noise(w / 25, y * .24) + .47 * noise(w / 6, y * 1.2) + .18 * noise(x / 3., y);
        double highlight = exp(-abs(dx) / (37 + 65 * d));
        double flash = l + .45 * highlight - .14 * d;
        int c =
            flash < .58
                ? 0x0c2543
                : flash < .81
                    ? 0x153652
                    : flash < .96 ? 0x214769 : flash < 1.15 ? 0x3a6782 : 0x7597a3;
        c =
            mix(
                c,
                flash > 1.24 ? 0xffdd92 : flash > .94 ? 0xee9066 : 0x905866,
                highlight * (.52 + .65 * l));
        if (flash > 1.48) c = 0xffe474;
        air.setRGB(x, y, 0xff000000 | c);
      }
    }
    Graphics2D g = air.createGraphics();
    for (int i = 0; i < 710; i++) {
      int x = random.nextInt(970), y = random.nextInt(238) + 38;
      g.setColor(new Color(0x20ffcea5, true));
      g.fillRect(x, y, random.nextInt(21) + 2, 1);
    }
    g.dispose();
  }

  static double cloud(double x, double y) {
    double curl = Tempest.air(x + 631, 1.72 * y);
    return Tempest.air(x + 35 * curl, y * 1.21 - 31 * curl) + .04 * noise(x / 4, y / 3);
  }

  // The lip is sunlit on the first layer. The higher one is already blue in the same air.
  static void shelf(boolean dark) {
    int base = dark ? 736 : 448;
    for (int x = 0; x < 1280; x++) {
      double v = x / 1280.;
      for (int y = 0; y < 288; y++) {
        double u = x + (dark ? 500 : 0);
        double wind = cloud(u, y);
        double distance = wind + .58 - y / 281. - .43 * max(0, 1 - v * 2.3);
        double kink = wind - cloud(u + 5, y + 6);
        if (distance < .24 || y > 272) continue;
        double rim = 1 - min(1, abs(distance - .36) * 7);
        int color =
            distance > .74
                ? 0x081327
                : distance > .6
                    ? 0x172543
                    : distance > .52 ? 0x27375a : distance > .43 ? 0x394970 : 0x56648a;
        color =
            mix(
                color,
                dark ? 0x83bada : 0xf8a277,
                .11 + rim * (dark ? .29 : .76) + steps(kink * 2, 18));
        double coverage = min(1, x / 106.) * min(1, (271. - y) / 29) * min(1, (distance - .24) * 9);
        air.setRGB(x, base + y, alpha(color, coverage));
      }
    }
  }

  // Light and shadow side of a rolling billow of spray or burnt powder.
  static void billow(boolean smoke) {
    for (int x = 0; x < 256; x++)
      for (int y = 0; y < 224; y++) {
        double a = Tempest.air(x * 2.4, y * 2.3 + 131);
        double n = cloud(x * 2.7 + 56 * a, y * 2.45 + 51 * a);
        double mask = 1 - hypot((x - 128) / 121., (y - 112) / 97.) + (n - .56) * 1.51;
        if (mask <= 0) continue;
        double edge = max(0, 1 - abs(mask - .18) * 4);
        double light = .27 + .36 * edge + .37 * (1 - y / 224.) + .78 * (a - .53);
        int color = mix(smoke ? 0x091225 : 0x23527d, smoke ? 0x64637c : 0xc7faff, steps(light, 10));
        if (smoke && y > 128) color = mix(color, 0xd07e58, steps(.46 * (y - 128) / 96., 10));
        air.setRGB(
            1024 + x,
            y + (smoke ? 0 : 224),
            alpha(color, min(1, mask * 2.3) * min(1, min(min(y, 223 - y), min(x, 255 - x)) / 20.)));
      }
  }

  // Water raised by the ranging shot. The centre is opaque for a cut to the overhead camera.
  static void column() {
    for (int x = 0; x < 704; x++)
      for (int y = 0; y < 512; y++) {
        double dx = x - 313;
        double bend = 18 * noise(x * .021, y * .018) + .072 * dx * (y - 256) / 50.;
        double wind = noise((x + bend) * .033, y * .017);
        double crest = Tempest.air(x + 41 * wind + 13, y + 470);
        double fine = noise((x + bend) * .103, y * .117);
        double speck = noise(x / 4., y / 3.);
        double ripple = .59 * wind + .23 * fine + .18 * speck;
        double edge =
            min(y - 64 - (dx * dx * .00036), 445 - y) - 47 * (1 - crest) + 26 * (ripple - .48);
        if (edge < -15) continue;
        double white = ripple * .64 + crest * .36 + .38 * exp(-abs(edge) / 32.) - .07 * (y / 512.);
        int c =
            white > .87
                ? 0xe2f9ff
                : white > .76
                    ? 0xa5dcef
                    : white > .655
                        ? 0x74b7df
                        : white > .578
                            ? 0x5196c3
                            : white > .495
                                ? 0x3a7cab
                                : white > .43 ? 0x286293 : white > .32 ? 0x244979 : 0x142f58;
        if (ripple > .75 && edge < 72) c = 0xfaffff;
        double a = edge > 17 ? 1 : (edge > 0 ? .54 : .04) + ripple * .76;
        if (edge < 0 && speck < .78) continue;
        sea.setRGB(x, y, alpha(c, a));
      }
  }

  // A very close pass under the blue ensign, including seams, the compass rose and the stay.
  static void colours() {
    for (int y = 0; y < 512; y++) {
      double a = 128 + 71 * sin(y * .005) - .23 * y;
      for (int x = 0; x < 1024; x++) {
        double u = x - a;
        if (u < 0 || u > 862 - 18 * cos(y * .012)) continue;
        double fall = 17 * sin(u * .013) + 12 * cos(u * .024) + y;
        double fold =
            .48
                + .23 * cos(.025 * u + fall * .0038)
                + .16 * sin(.012 * u)
                + .1 * sin(.056 * u - fall * .007);
        double shadow = (.8 - fold) * .48;
        int c = mix(0x060f21, 0x205486, steps(fold * .913, 11));
        double seam = (u + 8 * sin(y * .01)) % 134;
        if (seam < 5) c = mix(c, 0x010a1b, .49);
        else if (seam < 8 && y % 13 < 7) c = mix(c, 0x93c8d8, .28);
        double edge = min(u, 862 - 18 * cos(y * .012) - u);
        if (edge < 5 || (edge > 13 && edge < 26)) c = mix(0x2e2340, 0xf5bf64, fold * .74);
        if (edge < 2) c = 0xa6e6ff;
        double sx = (u - 423) * .96, sy = fall - 239;
        double angular = atan2(sy, sx), radius = hypot(sx, sy), d = abs(sx) + abs(sy);
        double rose = radius * (.45 + .74 * abs(sin(angular * 2)));
        if (abs(radius - 132) < 7 || rose < 110 || d < 62) {
          c = mix(0x133354, 0x4fa0b0, fold * .86);
          if (d < 62) c = mix(0x523844, 0xf2bd67, fold * .99);
          if (d < 25) c = 0x14223d;
        }
        c = mix(c, 0x040c20, .28 + shadow + .11 * noise(u * .004, fall * .02));
        sea.setRGB(x, y + 512, 0xff000000 | c);
      }
    }
    Graphics2D g = sea.createGraphics();
    for (int j = 0; j < 3; j++) {
      int dx = j == 0 ? 0 : j == 1 ? 29 : 792;
      g.setColor(new Color(0x050c1a));
      g.setStroke(new BasicStroke(j == 0 ? 12 : 6));
      g.drawLine(93 + dx, 512, dx - 70, 1024);
      g.setColor(new Color(j == 0 ? 0x634452 : 0x305178));
      g.setStroke(new BasicStroke(2));
      g.drawLine(88 + dx, 512, dx - 75, 1024);
    }
    g.dispose();
  }

  // Each lobe expands from the same ignition point, rises, cools to red and breaks into soot.
  static void fire(int i) {
    double t = i / 23.;
    int x0 = 1024 + (i % 3) * 84, y0 = (i / 3) * 84;
    double spread = 1 - exp(-6 * t);
    for (int y = 0; y < 84; y++)
      for (int x = 0; x < 84; x++) {
        double dx = x - 42 + 4 * t * t, dy = y - 48 + 11 * t;
        double density = 1 - hypot(dx, dy) / (3 + 21 * spread);
        for (int j = 0; j < 8; j++) {
          double angle = j * PI * .25 + .63;
          double arm = spread * (11 + 6 * sin(j * 134.75)) + t * 4;
          double px = cos(angle) * arm, py = sin(angle) * arm;
          double radius = 3 + (13 + 4 * cos(j * 5143)) * spread;
          density = max(density, .89 - hypot(dx - px, dy - py) / radius);
        }
        double grain = noise(x * .159 + t * 3.2, y * .152 + t * 4.8);
        double churn = noise(x * .069 - 2.32 * t, y * .066 + t * 3.82) + .48 * grain;
        density += (churn - .79) * .54;
        if (density <= 0) continue;
        double heat = density + .37 * churn + .12 * grain - 1.12 * t;
        int col =
            heat > 1.04
                ? 0xfffde7
                : heat > .87
                    ? 0xffe48c
                    : heat > .62
                        ? 0xffb239
                        : heat > .44
                            ? 0xf36823
                            : heat > .27
                                ? 0xbb361c
                                : heat > .07 ? 0x7d2a29 : heat > -.15 ? 0x552636 : 0x302438;
        double edge = min(min(x, 83 - x), min(y, 83 - y)) / 5.;
        sea.setRGB(
            x0 + x,
            y0 + y,
            alpha(col, min(1, edge) * min(1, density * 8) * min(1, (1 - t) * 2.57)));
      }
  }

  // A steep, left-running crest. The lip overtakes the trough as the blue bow reaches it.
  static void breaker(int frame) {
    int x0 = frame % 4 * 320, y0 = 1024 + frame / 4 * 120;
    double phase = frame * PI / 8.;
    for (int x = 0; x < 320; x++) {
      double u = x / 320.;
      double d = u - .416 - .012 * cos(phase);
      double width = d < 0 ? .093 : .214;
      double ridge = exp(-pow(d / width, 2));
      double energy = .88 + .09 * cos(phase + u * 11) + .03 * sin(phase * 3 + u * 28);
      double crest =
          81 - 63 * ridge * energy - 5 * cos(phase + u * 30) - 2 * sin(phase * 2 + u * 87);
      double edge = min(1, min(x, 319 - x) / 63.);
      for (int y = 0; y < 120; y++) {
        double v = y - crest;
        double streak = sin(x * .058 + phase) + .34 * sin(x * .16 + phase * 2);
        double q =
            noise((x - v * .26) / 9 + cos(phase), v / 4 + sin(phase)) + .20 * noise(x * .6, v * .6);
        double l = q * .39 + exp(-v * .031) * .76 + .093 * streak;
        double lip = (3 + ridge * 15) * (.18 + q);
        if (v < -q * 3) continue;
        int color =
            l > .92
                ? 0x68bce1
                : l > .755
                    ? 0x4187af
                    : l > .58 ? 0x225789 : l > .49 ? 0x174275 : l > .35 ? 0x102e58 : 0x0a1c3c;
        if (v < lip) color = (q > .49 || v < 3) ? 0xe3fbff : 0x9bd9fc;
        else if (v < lip * 1.58) color = 0x71c2ee;
        else if (v < lip * 2.3 && q > .79) color = 0x9edff6;
        double fade = min(1, (119 - y) / 17.);
        sea.setRGB(x0 + x, y0 + y, alpha(color, min(fade, edge)));
      }
      if (ridge > .08 && noise(x / 1.5, 1 + sin(phase)) > .42) {
        int z = (int) (crest - (6 + ridge * 24) * noise(x * .17 + cos(phase), sin(phase) * 1.4));
        if (z > 1) sea.setRGB(x0 + x, y0 + z, alpha(0xe0fdff, .6 + ridge * .4));
      }
    }
  }

  // Periodic veils of wind-driven rain and horizontal fog on the horizon.
  static void haze() {
    for (int x = 0; x < 320; x++) {
      double u = 2 * PI * x / 320;
      for (int y = 0; y < 122; y++) {
        double a = u + .32 * y / 122.;
        double m =
            sin(3 * a + .36 * sin(16 * a))
                + .74 * cos(9 * a)
                + .28 * sin(39 * a)
                + .18 * sin(111 * a);
        double fade = pow(sin(PI * y / 121.), 1.25);
        sea.setRGB(704 + x, 262 + y, alpha(0xa4c9e3, fade * (.21 + .117 * m)));
      }
      for (int y = 0; y < 128; y++) {
        double v = (y - 64) / 63.;
        double b = .16 * sin(5 * u) + .08 * cos(13 * u + 2 * v) + .04 * sin(47 * u + 3 * v);
        double z =
            .52
                + .19 * cos(2 * u)
                + .16 * sin(8 * u + 3 * v)
                + .08 * sin(37 * u)
                + .04 * cos(91 * u + 4 * v);
        double d = max(0, 1 - abs(v + b) * 1.53);
        sea.setRGB(704 + x, 384 + y, alpha(0xbdd9ee, z * d * d));
      }
    }
  }

  // Separate the topmast along the broken spar, so its rotation has a physical pivot.
  static void wreck() throws Exception {
    BufferedImage ship = ImageIO.read(new File(ASSETS + "broadside.png"));
    wreck(ship, 384, sea, 704, 0);
  }

  static void wreck(BufferedImage ship, int sourceY, BufferedImage dest, int dx, int dy) {
    for (int y = 0; y < 192; y++)
      for (int x = 0; x < 248; x++) {
        int c = ship.getRGB(x, sourceY + y);
        if (c >>> 24 == 0) continue;
        boolean mast = y < 69 && x > 79 && x < 181;
        if (y < 54 && (x < 80 || x >= 181) && y < 41) continue;
        double hole = min(hypot(x - 114, y - 109), 1.45 * hypot(x - 71, y - 87));
        double charred = hole + 10 * noise(x * .16, y * .24) + 4 * noise(x * .4, y * .31);
        if (charred < 21 || (x > 89 && x < 134 && y > 112 && y < 129 && noise(x * .31, 9) > .55))
          continue;
        int burnt = mix(c, 0x0b1023, .32 + .42 * noise(.05 * x, y * .03));
        if (charred < 24) burnt = 0xff9534;
        else if (charred < 33) burnt = mix(burnt, 0xa33724, .62);
        dest.setRGB(x + dx, dy + y + (mast ? 192 : 0), 0xff000000 | burnt);
      }
  }

  public static void main(String[] args) throws Exception {
    dusk();
    shelf(false);
    shelf(true);
    billow(true);
    billow(false);
    column();
    colours();
    wreck();
    haze();
    for (int i = 0; i < 16; i++) breaker(i);
    for (int i = 0; i < 24; i++) fire(i);
    ImageIO.write(air, "png", new File(ASSETS + "squall.png"));
    ImageIO.write(sea, "png", new File(ASSETS + "gale.png"));
  }
}
