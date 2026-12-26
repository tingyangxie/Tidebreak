package io.tidebreak;

import static java.lang.Math.*;

import io.tidebreak.Battle.Body;
import java.util.Random;

/** Shallow-water life. All positions are anchored to the seabed, including the fading wake. */
final class Lagoon {
  // Root, shaded leaf, sunlit edge, bud, fish, silver flank, disturbed plankton (RGB).
  private static final int[][] COLORS = {
    {0x99053e4a, 0xbc076865, 0xbc51bb8c, 0xc2d8df82, 0x9c093e51, 0x966ae9cf, 0x8effdc},
    {0x99132645, 0xb224565e, 0xb85e9584, 0xc3f4b781, 0x9e082e48, 0x98e2ccab, 0x6dfff2},
    {0xa1091833, 0xc1154056, 0xbd35667a, 0xac59ccb6, 0xbd071e39, 0x8577badb, 0x4ee5ff},
    {0x9305223b, 0xb5116269, 0xc231ae96, 0xce61ddc8, 0xca0c4a6b, 0xcb8ad6ed, 0x47fdf6}
  };

  // Crooked bands leave open water between the beds. The first one lies across the starting bow.
  private static final int[][] BEDS = {
    {-15, -85}, {114, 77}, {-162, 26}, {235, -133}, {-282, -108}, {-47, 166}, {303, 44}
  };

  // The moonlit meadow runs across the approaches, leaving the objects on the bottom legible.
  private static final int[][] PORT_BEDS = {
    {-12, -53}, {-100, -81}, {92, -44}, {113, 38}, {-100, 37}, {26, 94}
  };

  // Each run of a colour is one block. The dark centre sits behind the translucent leading rim.
  private static final String[] BELL = {
    "      44444      ",
    "    456655544    ",
    "   56555444434   ",
    "  4654443333334  ",
    " 453434433343334 ",
    " 433332333332324 ",
    "43323222232223224",
    "43221124442112234",
    "34444554445544443",
    "  44  43334  44  "
  };
  private static final int[] MINT = {
    0, 0xc8103b65, 0xad1e7186, 0xb72fc0c6, 0xd152eddf, 0xe398fff0, 0xece7fff6
  };
  private static final int[] IRIS = {
    0, 0xcd19215e, 0xb0444fa3, 0xac838afa, 0xc5aeb2ff, 0xe1cadeff, 0xeceafdff
  };

  private static void jelly(
      Renderer r, double x, double y, double time, double size, int[] colors) {
    double stroke = sin(time * 1.48);
    x = round(x + 17 * sin(time * .29));
    y = round(y + 8 * sin(time * .55) - 2 * stroke);
    double unit = size * (1 - .075 * stroke);
    for (int layer = 5; layer > 0; layer--)
      r.dot(x, y - 4, layer * 3.2 * size, tint(colors[4], .09 - layer * .014));
    // The bell contracts first. A travelling wave follows it down each filament.
    for (int strand = -2; strand <= 2; strand++) {
      double anchor = x + strand * 2.6 * unit;
      double u = anchor, v = y;
      double span = size * (3.6 - .6 * abs(strand) + .4 * sin(strand * 4));
      for (int j = 1; j <= 4; j++) {
        double a = round(anchor + j * size * .61 * sin(time * 1.87 + strand * .95 - j * 1.1));
        double b = round(y + j * span);
        r.line(u, v, a, b, size * (strand == 0 ? 1.58 : .84), tint(colors[4], .8 - j * .115));
        u = a;
        v = b;
      }
    }
    for (int row = 0; row < BELL.length; row++) {
      String cells = BELL[row];
      double top = round(y + (row - 8) * size);
      for (int start = 0; start < cells.length(); ) {
        char cell = cells.charAt(start);
        int end = start + 1;
        while (end < cells.length() && cells.charAt(end) == cell) end++;
        if (cell != ' ') {
          double left = round(x + (start - 8.5) * unit);
          r.box(
              left,
              top,
              round(x + (end - 8.5) * unit) - left,
              round(y + (row - 7) * size) - top,
              colors[cell - '0']);
        }
        start = end;
      }
    }
  }

  private static void jellies(Renderer r, double x, double y, double time) {
    jelly(r, x - 137, y - 154, time + 2, 1.9, IRIS);
    jelly(r, x - 174, y - 135, time + 1, 1.18, MINT);
    jelly(r, x - 86, y + 89, time + 11, 1.44, MINT);
    jelly(r, x + 293, y - 38, time + 6, 1.7, IRIS);
  }

  private static int tint(int rgb, double alpha) {
    return ((int) (min(1, max(0, alpha)) * 255) << 24) | (rgb & 0xffffff);
  }

  private static double smooth(double f) {
    return f * f * (3 - 2 * f);
  }

  // Short mechanical stimulus, longer chemical afterglow. The field dies away at rest.
  private static double excite(double current, double stimulus) {
    double target = smooth(min(1, stimulus));
    if (target == 0 && current < .001) return 0;
    return current + (target - current) * (target > current ? .23 : .019);
  }

  private static final int PER_BED = 13;

  private static final class Leaf {
    double x, y, length, lean, bendX, bendY, pressed, phase, fork, glow;
    boolean bud;

    Leaf(int x, int y, int index, Random random) {
      // Build from the back of the clump forward to keep overlapping tips in shadow.
      double across = random.nextDouble() * 2 - 1;
      this.x = x + across * 34 + random.nextDouble() * 4;
      this.y = y + index * 1.5 - 10 + 8 * across + random.nextDouble() * 4;
      length = (10 + random.nextDouble() * 12) * (1 - abs(across) * .45);
      lean = across * .46 + random.nextDouble() * .32 - .16;
      phase = this.x * .058 + this.y * .027;
      bud = index % 5 == 1;
      fork = index % 2 == 0 ? .31 : -.36;
    }

    void push(Body ship) {
      double dx = x - ship.x, dy = y - ship.y;
      if (abs(dx) > 59 || abs(dy) > 59) return;
      double nx = cos(ship.angle), ny = sin(ship.angle);
      double fore = nx * dx + ny * dy, side = nx * dy - ny * dx;
      double force = 1 - fore * fore / 3200 - side * side / 1560;
      if (force < .01 || force <= pressed) return;
      // The keel leaves a channel. The adjacent leaves part on opposite sides.
      double out = copySign(.8, side);
      bendX = (.54 * nx - out * ny) * force;
      bendY = (.54 * ny + out * nx) * force;
      pressed = force;
    }

    void step(Battle battle, double current) {
      double decay = .983;
      bendX *= decay;
      bendY *= decay;
      pressed *= decay;
      push(battle.player);
      if (current > 0 || glow > 0) glow = excite(glow, pressed * current * 1.4);
      for (int i = 0; i < battle.enemies.size(); i++) push(battle.enemies.get(i));
      Battle.Swell wave = battle.swell;
      if (wave.active()) {
        double crest = wave.distance(x, y);
        if (crest > -12 && crest < 15 && pressed < .52) {
          bendX = wave.nx * .56;
          bendY = wave.ny * .56;
          pressed = .52;
        }
      }
    }

    void draw(Renderer r, double ox, double oy, double time, int[] palette, boolean moonlit) {
      double x0 = round(ox + x), y0 = round(oy + y);
      double sway = sin(time * 1.55 - phase) * .21 + sin(time * .77 + phase * .5) * .1;
      double across = length * ((lean + sway) * (1 - pressed) + bendX);
      double rise = length * (pressed - 1 + bendY);
      double elbowX = x0 + round(across * .37 - 1);
      double elbowY = y0 + round(rise * .55);
      double tipX = x0 + round(across);
      double tipY = y0 + round(rise);
      // A dark heel, a jointed ribbon and a glint at the end. The root never moves.
      double splitX = elbowX - round(rise * fork), splitY = elbowY + round(across * fork);
      r.box(x0 - 4, y0 - 2, 11, 4, palette[0]);
      r.line(x0, y0, elbowX, elbowY, moonlit ? 3.1 : 4.7, palette[1]);
      r.line(x0, y0 - 1, splitX, splitY, moonlit ? 2 : 2.7, palette[1]);
      r.line(elbowX, elbowY, tipX, tipY, moonlit ? 1.6 : 2.6, palette[2]);
      if (moonlit) {
        // Small alternating side fronds keep their orientation as the main stem is swept aside.
        double finX = round(elbowX + rise * fork * .63 + across * .17);
        double finY = round(elbowY - across * fork * .63 + rise * .17);
        r.line(elbowX, elbowY, finX, finY, 2, fork < 0 ? 0xa12498a6 : 0x9926b093);
        r.box(finX - 1, finY - 1, 2, 2, bud ? 0xaf9af9df : 0x932fd5c7);
        r.box(elbowX - 1, elbowY - 1, 2, 2, 0x854bcaaa);
      }
      if (bud) r.box(tipX - 1, tipY - 1, 3, 3, palette[3]);
      else r.box(splitX - 1, splitY - 2, 2, 3, palette[2]);
      if (glow > .03) {
        double strength = r.game.calm ? .74 * glow : glow;
        r.dot(elbowX, elbowY, 9, tint(0x00fcdc, .12 * strength));
        r.line(elbowX, elbowY, tipX, tipY, 2, tint(0x48ffdc, strength));
        r.box(tipX - 1, tipY - 1, 3, 3, tint(0xcdfff8, strength));
      }
    }
  }

  private static final class Fish {
    double x, y, vx, vy, schoolX, schoolY, phase, offsetX, offsetY, glow;

    Fish(double cx, double cy, int slot, Random random) {
      schoolX = cx;
      schoolY = cy;
      phase = .25 * slot + .35 * random.nextDouble();
      offsetX = slot * 10 - 31;
      offsetY = random.nextDouble() * 28 - 14;
      x = schoolX + offsetX;
      y = schoolY + offsetY;
    }

    void avoid(Body ship) {
      double dx = x - ship.x, dy = y - ship.y;
      double distance2 = dx * dx + dy * dy;
      if (distance2 >= 78 * 78) return;
      double force = (1 - distance2 / (78 * 78)) * 20 / sqrt(distance2 + 2);
      vx += dx * force;
      vy += dy * force;
    }

    void step(Battle battle, double current) {
      double t = battle.time + phase;
      double targetX = schoolX + offsetX + 87 * sin(t * .5);
      double targetY = schoolY + offsetY + 34 * sin(t * .79);
      // Each fish eases back into its slot instead of reversing as soon as the hull passes.
      vx += (targetX - x) * .075 - vx * .074;
      vy += (targetY - y) * .075 - vy * .074;
      avoid(battle.player);
      if (current > 0 || glow > 0) {
        double dx = battle.player.x - x, dy = battle.player.y - y;
        glow = excite(glow, current * min(1, max(0, 1 - (dx * dx + dy * dy) / 10816) * 1.9));
      }
      for (int i = 0; i < battle.enemies.size(); i++) avoid(battle.enemies.get(i));
      double scale = min(1, 108 / sqrt(vx * vx + vy * vy + 1));
      vx *= scale;
      vy *= scale;
      x += vx * Battle.STEP;
      y += vy * Battle.STEP;
    }

    void draw(Renderer r, double ox, double oy, double time, int[] palette, boolean moonlit) {
      double length = sqrt(vx * vx + vy * vy);
      double dx = length < 1 ? 1 : vx / length, dy = length < 1 ? 0 : vy / length;
      double kick = sin(time * 8 + phase * 13) * 1.65;
      double px = ox + x, py = oy + y, tx = px - dx * 4, ty = py - dy * 4;
      if (glow > .03) {
        double strength = r.game.calm ? .75 * glow : glow;
        r.line(tx - dx * 9, ty - dy * 9, tx, ty, 1.7, tint(0x16f7ed, .29 * strength));
        r.dot(px, py, 9, tint(0x0dfdea, .09 * strength));
        r.dot(px, py, 5, tint(0x0dfdea, .16 * strength));
      }
      r.line(tx, ty, px + dx * 6, py + dy * 6, 2.6, palette[4]);
      r.line(px - dx * 2, py - dy * 2, px + dx * 3, py + dy * 3, 4.4, palette[4]);
      r.line(tx, ty, tx - dx * 4 - dy * (kick - 2), ty - dy * 4 + dx * (kick - 2), 1.8, palette[4]);
      r.line(tx, ty, tx - dx * 4 - dy * (kick + 2), ty - dy * 4 + dx * (kick + 2), 1.8, palette[4]);
      r.line(px - dx * 2, py - dy * 2 - 1, px + dx * 3, py + dy * 3 - 1, 1.5, palette[5]);
      if (glow > .03) r.line(tx, ty, px + dx * 5, py + dy * 5, 1.8, tint(0x81fffa, glow));
      if (moonlit) {
        r.line(
            px - dy * 1.4,
            py + dx * 1.4,
            px - dy * 3 - dx * 2,
            py + dx * 3 - dy * 2,
            1.3,
            0xa23ca6d3);
        r.box(round(px + 4 * dx) - 1, round(py + 4 * dy) - 1, 1.5, 1.5, 0xe3a2f8ff);
      }
    }
  }

  private static final class Spark {
    double x, y, vx, vy, life;
  }

  private final int[] palette;
  private final int[][] roots;
  private final boolean moonlit;
  private final Leaf[] leaves;
  private final Fish[] fish;
  private final Spark[] glow;
  private final Random random;
  private int next;

  Lagoon(int level) {
    int type = min(COLORS.length - 1, max(0, level));
    moonlit = type == 3;
    roots = moonlit ? PORT_BEDS : BEDS;
    glow = new Spark[moonlit ? 112 : 72];
    palette = COLORS[type];
    random = new Random(7351L + type);
    leaves = new Leaf[(moonlit ? roots.length : roots.length - type) * PER_BED];
    for (int i = 0; i < leaves.length; i++) {
      int[] root = roots[i / PER_BED];
      leaves[i] = new Leaf(root[0], root[1], i % PER_BED, random);
    }
    fish = new Fish[type == 2 ? 7 : 14];
    for (int i = 0; i < fish.length; i++) {
      fish[i] =
          moonlit
              ? new Fish(i < 7 ? -115 : 93, i < 7 ? -54 : 72, i % 7, random)
              : new Fish(i < 7 ? -42 : 153, i < 7 ? -106 : 98, i % 7, random);
    }
    for (int i = 0; i < glow.length; i++) glow[i] = new Spark();
  }

  private void disturb(Body ship) {
    if (ship.travelSpeed() < (moonlit ? 6 : 18)) return;
    double nx = cos(ship.angle), ny = sin(ship.angle);
    Spark p = glow[next];
    next = (next + 1) % glow.length;
    if (moonlit) {
      // Short alternating vortices roll the outer grains outwards and leave a dimmer centre.
      double side = (next % 2 == 0 ? 1 : -1) * (9 + random.nextDouble() * 12);
      double forward = random.nextDouble() * 15 - 23;
      p.x = ship.x + nx * forward - ny * side;
      p.y = ship.y + ny * forward + nx * side;
      p.vx = -ny * side * 1.65 - nx * 12;
      p.vy = nx * side * 1.65 - ny * 12;
      p.life = 1;
    } else {
      double offset = (random.nextBoolean() ? -1 : 1) * (12 + random.nextDouble() * 14);
      p.x = ship.x - nx * 23 - ny * offset;
      p.y = ship.y - ny * 23 + nx * offset;
      p.vx = -ny * offset * .5;
      p.vy = nx * offset * .5;
      p.life = .85 + random.nextDouble() * .15;
    }
  }

  void step(Battle b) {
    double speed = b.player.travelSpeed();
    double current = moonlit ? min(1, speed / 45) : 0;
    for (Leaf leaf : leaves) leaf.step(b, current);
    for (Fish f : fish) f.step(b, current);
    for (Spark p : glow) {
      if (p.life <= 0) continue;
      p.life -= Battle.STEP * (moonlit ? .405 : .52);
      p.x += p.vx * Battle.STEP;
      p.y += p.vy * Battle.STEP;
      p.vx *= .977;
      p.vy *= .977;
    }
    // Keep a separate random stream so the decorative wake cannot alter shot dispersion.
    int interval = moonlit ? (speed < 27 ? 5 : 2) : 3;
    if (b.ticks % interval == 0 || (moonlit && speed > 53 && b.ticks % 3 == 0)) disturb(b.player);
    for (int i = 0; i < b.enemies.size(); i++) {
      if ((b.ticks + 4 * i) % 14 == 0) disturb(b.enemies.get(i));
    }
  }

  void draw(Renderer r, double ox, double oy, Battle b) {
    for (int i = 0; i < leaves.length; i += PER_BED) {
      double x = ox + roots[i / PER_BED][0], y = oy + roots[i / PER_BED][1];
      for (int j = -2; j <= 2; j++) {
        int width = 32 - 5 * abs(j);
        r.box(x + j * 13 - width / 2, y + j * 3 - 4, width, 9, 0x26032c3f);
        r.box(x + j * 13 - width / 2 + 6, y + j * 3 + 2, width - 7, 5, 0x22032c3f);
      }
    }
    double time = moonlit && r.game.calm ? b.time * .62 : b.time;
    for (Leaf leaf : leaves) leaf.draw(r, ox, oy, time, palette, moonlit);
    for (Fish f : fish) f.draw(r, ox, oy, time, palette, moonlit);
    if (moonlit) jellies(r, ox, oy, time);
    for (int i = 0; i < glow.length; i++) {
      Spark p = glow[i];
      if (p.life <= 0) continue;
      double x = round(ox + p.x), y = round(oy + p.y);
      if (moonlit) {
        double f = smooth(min(1, (1 - p.life) * 9)) * smooth(min(1, p.life * 1.4));
        double intensity = f * (r.game.calm ? .75 : 1);
        if (intensity < .01) continue;
        int rgb = i % 3 == 1 ? 0x50ffc0 : palette[6];
        if (i % 3 != 0) r.dot(x, y, 14, tint(0x0deae4, .045 * intensity));
        r.dot(x, y, 8, tint(rgb, .075 * intensity));
        r.dot(x, y, 4, tint(rgb, .15 * intensity));
        r.box(x - 1, y - 1, 2.6, 2.6, tint(rgb, intensity));
        r.box(x - 3 + 4 * sin(i), y + 3 + 3 * cos(i), 1.7, 1.7, tint(0xbafff9, .88 * intensity));
        continue;
      }
      double intensity = p.life * (b.level == 0 ? .73 : 1);
      r.box(x - 3, y - 3, 8, 8, ((int) (intensity * 49) << 24) | palette[6]);
      r.box(x, y, 2.5, 2.5, ((int) (intensity * 230) << 24) | palette[6]);
    }
  }
}
