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
    {0xa1091833, 0xc1154056, 0xbd35667a, 0xac59ccb6, 0xbd071e39, 0x8577badb, 0x4ee5ff}
  };

  // Crooked bands leave open water between the beds. The first one lies across the starting bow.
  private static final int[][] BEDS = {
    {-15, -85}, {114, 77}, {-162, 26}, {235, -133}, {-282, -108}, {-47, 166}, {303, 44}
  };

  private static final int PER_BED = 13;

  private static final class Leaf {
    double x, y, length, lean, bendX, bendY, pressed, phase, fork;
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

    void step(Battle battle) {
      double decay = .983;
      bendX *= decay;
      bendY *= decay;
      pressed *= decay;
      push(battle.player);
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

    void draw(Renderer r, double ox, double oy, double time, int[] palette) {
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
      r.line(x0, y0, elbowX, elbowY, 4.7, palette[1]);
      r.line(x0, y0 - 1, splitX, splitY, 2.7, palette[1]);
      r.line(elbowX, elbowY, tipX, tipY, 2.6, palette[2]);
      if (bud) r.box(tipX - 1, tipY - 1, 3, 3, palette[3]);
      else r.box(splitX - 1, splitY - 2, 2, 3, palette[2]);
    }
  }

  private static final class Fish {
    double x, y, vx, vy, schoolX, schoolY, phase, offsetX, offsetY;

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

    void step(Battle battle) {
      double t = battle.time + phase;
      double targetX = schoolX + offsetX + 87 * sin(t * .5);
      double targetY = schoolY + offsetY + 34 * sin(t * .79);
      // Each fish eases back into its slot instead of reversing as soon as the hull passes.
      vx += (targetX - x) * .075 - vx * .074;
      vy += (targetY - y) * .075 - vy * .074;
      avoid(battle.player);
      for (int i = 0; i < battle.enemies.size(); i++) avoid(battle.enemies.get(i));
      double scale = min(1, 108 / sqrt(vx * vx + vy * vy + 1));
      vx *= scale;
      vy *= scale;
      x += vx * Battle.STEP;
      y += vy * Battle.STEP;
    }

    void draw(Renderer r, double ox, double oy, double time, int[] palette) {
      double length = sqrt(vx * vx + vy * vy);
      double dx = length < 1 ? 1 : vx / length, dy = length < 1 ? 0 : vy / length;
      double kick = sin(time * 8 + phase * 13) * 1.65;
      double px = ox + x, py = oy + y, tx = px - dx * 4, ty = py - dy * 4;
      r.line(tx, ty, px + dx * 6, py + dy * 6, 2.6, palette[4]);
      r.line(px - dx * 2, py - dy * 2, px + dx * 3, py + dy * 3, 4.4, palette[4]);
      r.line(tx, ty, tx - dx * 4 - dy * (kick - 2), ty - dy * 4 + dx * (kick - 2), 1.8, palette[4]);
      r.line(tx, ty, tx - dx * 4 - dy * (kick + 2), ty - dy * 4 + dx * (kick + 2), 1.8, palette[4]);
      r.line(px - dx * 2, py - dy * 2 - 1, px + dx * 3, py + dy * 3 - 1, 1.5, palette[5]);
    }
  }

  private static final class Spark {
    double x, y, vx, vy, life;
  }

  private final int[] palette;
  private final Leaf[] leaves;
  private final Fish[] fish;
  private final Spark[] glow = new Spark[72];
  private final Random random;
  private int next;

  Lagoon(int level) {
    int type = min(COLORS.length - 1, max(0, level));
    palette = COLORS[type];
    random = new Random(7351L + type);
    leaves = new Leaf[(BEDS.length - type) * PER_BED];
    for (int i = 0; i < leaves.length; i++) {
      int[] root = BEDS[i / PER_BED];
      leaves[i] = new Leaf(root[0], root[1], i % PER_BED, random);
    }
    fish = new Fish[type == 2 ? 7 : 14];
    for (int i = 0; i < fish.length; i++) {
      fish[i] = new Fish(i < 7 ? -42 : 153, i < 7 ? -106 : 98, i % 7, random);
    }
    for (int i = 0; i < glow.length; i++) glow[i] = new Spark();
  }

  private void disturb(Body ship) {
    if (ship.speed < 18) return;
    double nx = cos(ship.angle), ny = sin(ship.angle);
    double offset = (random.nextBoolean() ? -1 : 1) * (12 + random.nextDouble() * 14);
    Spark p = glow[next];
    next = (next + 1) % glow.length;
    p.x = ship.x - nx * 23 - ny * offset;
    p.y = ship.y - ny * 23 + nx * offset;
    p.vx = -ny * offset * .5;
    p.vy = nx * offset * .5;
    p.life = .85 + random.nextDouble() * .15;
  }

  void step(Battle b) {
    for (Leaf leaf : leaves) leaf.step(b);
    for (Fish f : fish) f.step(b);
    for (Spark p : glow) {
      if (p.life <= 0) continue;
      p.life -= Battle.STEP * .52;
      p.x += p.vx * Battle.STEP;
      p.y += p.vy * Battle.STEP;
      p.vx *= .977;
      p.vy *= .977;
    }
    // Keep a separate random stream so the decorative wake cannot alter shot dispersion.
    if (b.ticks % 3 == 0) disturb(b.player);
    for (int i = 0; i < b.enemies.size(); i++) {
      if ((b.ticks + 4 * i) % 14 == 0) disturb(b.enemies.get(i));
    }
  }

  void draw(Renderer r, double ox, double oy, Battle b) {
    for (int i = 0; i < leaves.length; i += PER_BED) {
      double x = ox + BEDS[i / PER_BED][0], y = oy + BEDS[i / PER_BED][1];
      for (int j = -2; j <= 2; j++) {
        int width = 32 - 5 * abs(j);
        r.box(x + j * 13 - width / 2, y + j * 3 - 4, width, 9, 0x26032c3f);
        r.box(x + j * 13 - width / 2 + 6, y + j * 3 + 2, width - 7, 5, 0x22032c3f);
      }
    }
    for (Leaf leaf : leaves) leaf.draw(r, ox, oy, b.time, palette);
    for (Fish f : fish) f.draw(r, ox, oy, b.time, palette);
    for (Spark p : glow) {
      if (p.life <= 0) continue;
      double x = round(ox + p.x), y = round(oy + p.y);
      double intensity = p.life * (b.level == 0 ? .73 : 1);
      r.box(x - 3, y - 3, 8, 8, ((int) (intensity * 49) << 24) | palette[6]);
      r.box(x, y, 2.5, 2.5, ((int) (intensity * 230) << 24) | palette[6]);
    }
  }
}
