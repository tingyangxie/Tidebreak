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

  // Counts across the entire chart, including a strip of sea beyond the navigable boundary.
  private static final int[] BEDS = {58, 48, 36, 54}, SCHOOLS = {17, 14, 9, 17};

  // Place each new group in the largest of several sampled gaps. This keeps open water between
  // groups without a grid or a repeating tile. The first group marks a route past the starting bow.
  private static final class Spot {
    final double x, y;

    Spot(double x, double y) {
      this.x = x;
      this.y = y;
    }
  }

  private static Spot[] scatter(int count, double firstX, double firstY, Random random) {
    Spot[] spots = new Spot[count];
    spots[0] = new Spot(firstX, firstY);
    double halfWidth = Battle.WEST_EAST + 300;
    double top = Battle.NORTH - 180, bottom = Battle.SOUTH + 180;
    for (int i = 1; i < count; i++) {
      double best = -1, pickX = 0, pickY = 0;
      for (int sample = 0; sample < 9; sample++) {
        double x = random.nextDouble() * (2 * halfWidth) - halfWidth;
        double y = top + random.nextDouble() * (bottom - top);
        double nearest = Double.POSITIVE_INFINITY;
        for (int j = 0; j < i; j++) {
          double dx = spots[j].x - x, dy = (spots[j].y - y) * 1.3;
          nearest = min(nearest, dx * dx + dy * dy);
        }
        if (nearest > best) {
          best = nearest;
          pickX = x;
          pickY = y;
        }
      }
      spots[i] = new Spot(pickX, pickY);
    }
    return spots;
  }

  private static boolean visible(Renderer r, double x, double y, double margin) {
    return x >= -margin && y >= -margin && x <= r.w + margin && y <= r.h + margin;
  }

  private static boolean nearby(Battle b, Spot spot, double margin) {
    if (abs(b.player.x - spot.x) <= margin && abs(b.player.y - spot.y) <= margin) return true;
    for (int i = 0; i < b.enemies.size(); i++) {
      Body ship = b.enemies.get(i);
      if (abs(ship.x - spot.x) <= margin && abs(ship.y - spot.y) <= margin) return true;
    }
    return false;
  }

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
    x += 17 * sin(time * .29);
    y += 8 * sin(time * .55) - 2 * stroke;
    if (!visible(r, x, y, 36)) return;
    double unit = size * (1 - .075 * stroke);
    for (int layer = 5; layer > 0; layer--)
      r.dot(x, y - 4, layer * 3.2 * size, tint(colors[4], .09 - layer * .014));
    // The bell contracts first. A travelling wave follows it down each filament.
    for (int strand = -2; strand <= 2; strand++) {
      double anchor = x + strand * 2.6 * unit;
      double u = anchor, v = y;
      double span = size * (3.6 - .6 * abs(strand) + .4 * sin(strand * 4));
      for (int j = 1; j <= 4; j++) {
        double a = anchor + j * size * .61 * sin(time * 1.87 + strand * .95 - j * 1.1);
        double b = y + j * span;
        r.line(u, v, a, b, size * (strand == 0 ? 1.58 : .84), tint(colors[4], .8 - j * .115));
        u = a;
        v = b;
      }
    }
    for (int row = 0; row < BELL.length; row++) {
      String cells = BELL[row];
      double top = round((row - 8) * size);
      for (int start = 0; start < cells.length(); ) {
        char cell = cells.charAt(start);
        int end = start + 1;
        while (end < cells.length() && cells.charAt(end) == cell) end++;
        if (cell != ' ') {
          double left = round((start - 8.5) * unit);
          r.box(
              x + left,
              y + top,
              round((end - 8.5) * unit) - left,
              round((row - 7) * size) - top,
              colors[cell - '0']);
        }
        start = end;
      }
    }
  }

  private void jellies(Renderer r, double ox, double oy, double time) {
    for (int i = 0; i < bells.length; i++) {
      double x = ox + bells[i].x, y = oy + bells[i].y;
      if (!visible(r, x, y, 88)) continue;
      double phase = time * (.82 + i % 7 * .061) + i * 3.41 + 2;
      jelly(r, x, y, phase, 1.6 + .3 * cos(i * 71), i % 3 == 1 ? MINT : IRIS);
      if (i % 5 == 0) jelly(r, x - 37 * cos(i), y + 19 + 17 * sin(i * 1.3), phase - 1, 1.15, MINT);
    }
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

  private static final class Bed {
    final Spot root;
    final Leaf[] leaves;
    final double width, slope;
    boolean settling;

    Bed(Spot root, Random random) {
      this.root = root;
      width = 23 + 25 * random.nextDouble();
      slope = random.nextDouble() * .85 - .425;
      leaves = new Leaf[5 + (int) (width / 6) + random.nextInt(3)];
      for (int i = 0; i < leaves.length; i++) leaves[i] = new Leaf(this, i, random);
    }

    void step(Battle b, double current) {
      boolean contact = nearby(b, root, 116);
      // A crest may pass between the camera and a distant ship. Test the whole patch first.
      boolean crest = b.swell.active() && abs(b.swell.distance(root.x, root.y)) < 150;
      if (!contact && !crest && !settling) return;
      settling = false;
      for (Leaf leaf : leaves) {
        leaf.step(b, current, contact, crest);
        settling |= leaf.pressed > .004 || leaf.glow > .003;
      }
    }

    void draw(Renderer r, double ox, double oy, double time, int[] palette, boolean moonlit) {
      double x = ox + root.x, y = oy + root.y;
      if (!visible(r, x, y, 90)) return;
      for (int j = -2; j <= 2; j++) {
        double offset = j * width * .38;
        double span = width * (.95 - abs(j) * .14);
        double left = x + offset - span * .5, top = y + offset * slope;
        if (left >= r.w || left + span <= 0 || top - 4 >= r.h || top + 7 <= 0) continue;
        r.box(left, top - 4, span, 9, 0x26032c3f);
        r.box(left + 6, top + 2, span - 7, 5, 0x22032c3f);
      }
      for (Leaf leaf : leaves)
        if (visible(r, ox + leaf.x, oy + leaf.y, 35)) leaf.draw(r, ox, oy, time, palette, moonlit);
    }
  }

  private static final class Leaf {
    final double x, y, length, lean, phase, fork;
    final boolean bud;
    double bendX, bendY, pressed, glow;

    Leaf(Bed bed, int index, Random random) {
      // Build from the back of the clump forward to keep overlapping tips in shadow.
      double across = random.nextDouble() * 2 - 1;
      x = bed.root.x + across * bed.width + random.nextDouble() * 4;
      y =
          bed.root.y
              + (index - bed.leaves.length * .5) * 1.5
              + across * bed.width * bed.slope
              + random.nextDouble() * 4;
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

    void step(Battle battle, double current, boolean contact, boolean crest) {
      double decay = .983;
      bendX *= decay;
      bendY *= decay;
      pressed *= decay;
      if (contact) {
        push(battle.player);
        for (int i = 0; i < battle.enemies.size(); i++) push(battle.enemies.get(i));
      }
      if (current > 0 || glow > 0) glow = excite(glow, pressed * current * 1.4);
      Battle.Swell wave = battle.swell;
      if (crest) {
        double distance = wave.distance(x, y);
        // The blades begin bending on the approaching slope and straighten slowly behind it.
        if (distance > -12 && distance < 34) {
          double force = .52 * smooth(min(1, 1 - distance / 34));
          if (force > pressed) {
            bendX = wave.nx * force * 1.08;
            bendY = wave.ny * force * 1.08;
            pressed = force;
          }
        }
      }
    }

    void draw(Renderer r, double ox, double oy, double time, int[] palette, boolean moonlit) {
      // Snap the sprite to its own pixel grid, not to the scrolling camera.
      double x0 = ox + round(x), y0 = oy + round(y);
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
        double finX = elbowX + round(rise * fork * .63 + across * .17);
        double finY = elbowY + round(-across * fork * .63 + rise * .17);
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

  private static final class School {
    final Spot home;
    final Fish[] members;
    final double ux, uy, rate, major, minor, turn, reach;
    boolean scattered;

    School(Spot home, Random random) {
      this.home = home;
      double heading = random.nextDouble() * PI * 2;
      ux = cos(heading);
      uy = sin(heading);
      rate = .31 + random.nextDouble() * .29;
      major = 58 + random.nextDouble() * 46;
      minor = 18 + random.nextDouble() * 26;
      turn = random.nextDouble() * 2 * PI;
      reach = hypot(major, minor) + 39; // Radius of the path plus the widest formation.
      members = new Fish[4 + random.nextInt(5)];
      for (int i = 0; i < members.length; i++) members[i] = new Fish(this, i, random);
    }

    void step(Battle b, double current) {
      // The path itself is a function of world time. Only evasion needs persistent simulation.
      if (!scattered && !nearby(b, home, reach + 105)) return;
      scattered = false;
      for (Fish fish : members) {
        fish.step(b, current, this);
        scattered |= fish.moving();
      }
    }

    void draw(Renderer r, double ox, double oy, double time, int[] palette, boolean moonlit) {
      if (!visible(r, ox + home.x, oy + home.y, reach + (scattered ? 96 : 0) + 18)) return;
      for (Fish fish : members) fish.draw(r, ox, oy, time, palette, moonlit, this);
    }
  }

  private static final class Fish {
    final double phase, offsetX, offsetY, size;
    double x, y, vx, vy, glow;

    Fish(School school, int slot, Random random) {
      phase = school.turn + .12 * slot + .27 * random.nextDouble();
      size = .80 + .35 * (school.minor - 18) / 26 + .06 * cos(phase * 8);
      double along = (slot - (school.members.length - 1) * .5) * 10;
      double across = random.nextDouble() * 28 - 14;
      offsetX = school.home.x + along * school.ux - across * school.uy;
      offsetY = school.home.y + along * school.uy + across * school.ux;
    }

    void avoid(Body ship, double px, double py) {
      double dx = px - ship.x, dy = py - ship.y;
      double distance2 = dx * dx + dy * dy;
      if (distance2 >= 78 * 78) return;
      double force = (1 - distance2 / (78 * 78)) * 20 / sqrt(distance2 + 2);
      vx += dx * force;
      vy += dy * force;
    }

    boolean moving() {
      return abs(x) + abs(y) + abs(vx) + abs(vy) > .04 || glow > .003;
    }

    void step(Battle battle, double current, School s) {
      double t = battle.time * s.rate + phase;
      double along = s.major * sin(t), across = s.minor * sin(t * 1.57 + s.turn);
      double px = offsetX + s.ux * along - s.uy * across + x;
      double py = offsetY + s.uy * along + s.ux * across + y;
      // Integrate only the displacement from a fish's moving slot, with a damped return.
      vx -= x * .075 + vx * .074;
      vy -= y * .075 + vy * .074;
      avoid(battle.player, px, py);
      if (current > 0 || glow > 0) {
        double dx = battle.player.x - px, dy = battle.player.y - py;
        glow = excite(glow, current * min(1, max(0, 1 - (dx * dx + dy * dy) / 10816) * 1.9));
      }
      for (int i = 0; i < battle.enemies.size(); i++) avoid(battle.enemies.get(i), px, py);
      double scale = min(1, 108 / sqrt(vx * vx + vy * vy + 1));
      vx *= scale;
      vy *= scale;
      x += vx * Battle.STEP;
      y += vy * Battle.STEP;
      double distance2 = x * x + y * y;
      if (distance2 > 96 * 96) {
        double limit = 96 / sqrt(distance2);
        x *= limit;
        y *= limit;
      }
    }

    void draw(
        Renderer r, double ox, double oy, double time, int[] palette, boolean moonlit, School s) {
      double t = time * s.rate + phase;
      double along = s.major * sin(t), across = s.minor * sin(t * 1.57 + s.turn);
      double px = ox + offsetX + s.ux * along - s.uy * across + x;
      double py = oy + offsetY + s.uy * along + s.ux * across + y;
      if (!visible(r, px, py, 17)) return;
      double forward = s.major * s.rate * cos(t),
          lateral = s.minor * 1.57 * s.rate * cos(t * 1.57 + s.turn);
      double courseX = s.ux * forward - s.uy * lateral + vx,
          courseY = s.uy * forward + s.ux * lateral + vy;
      double length = sqrt(courseX * courseX + courseY * courseY);
      double dx = size * (length < 1 ? s.ux : courseX / length),
          dy = size * (length < 1 ? s.uy : courseY / length);
      double kick = sin(time * (moonlit && r.game.calm ? 5 : 8) + phase * 13) * 1.65;
      double tx = px - dx * 4, ty = py - dy * 4;
      if (glow > .03) {
        double strength = r.game.calm ? .75 * glow : glow;
        r.line(tx - dx * 9, ty - dy * 9, tx, ty, 1.7, tint(0x16f7ed, .29 * strength));
        r.dot(px, py, 9, tint(0x0dfdea, .09 * strength));
        r.dot(px, py, 5, tint(0x0dfdea, .16 * strength));
      }
      r.line(tx, ty, px + dx * 6, py + dy * 6, 2.6 * size, palette[4]);
      r.line(px - dx * 2, py - dy * 2, px + dx * 3, py + dy * 3, 4.4 * size, palette[4]);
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
        r.box(px + 4 * dx - 1, py + 4 * dy - 1, 1.5, 1.5, 0xe3a2f8ff);
      }
    }
  }

  private static final class Spark {
    double x, y, vx, vy, life;
  }

  private final int[] palette;
  private final boolean moonlit;
  private final Bed[] beds;
  private final School[] schools;
  private final Spot[] bells;
  private final Spark[] glow;
  private final Random random;
  private int next;

  Lagoon(int level) {
    int type = min(COLORS.length - 1, max(0, level));
    moonlit = type == 3;
    glow = new Spark[moonlit ? 112 : 72];
    palette = COLORS[type];
    random = new Random(7351L + type);
    Spot[] roots = scatter(BEDS[type], -12, moonlit ? -53 : -85, random);
    beds = new Bed[roots.length];
    for (int i = 0; i < beds.length; i++) beds[i] = new Bed(roots[i], random);
    Spot[] shoals = scatter(SCHOOLS[type], moonlit ? -90 : -42, moonlit ? -51 : -106, random);
    schools = new School[shoals.length];
    for (int i = 0; i < schools.length; i++) schools[i] = new School(shoals[i], random);
    bells = moonlit ? scatter(22, -137, -154, random) : new Spot[0];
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
    for (Bed bed : beds) bed.step(b, current);
    for (School school : schools) school.step(b, current);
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
    double time = moonlit && r.game.calm ? b.time * .62 : b.time;
    for (Bed bed : beds) bed.draw(r, ox, oy, time, palette, moonlit);
    for (School school : schools) school.draw(r, ox, oy, b.time, palette, moonlit);
    if (moonlit) jellies(r, ox, oy, time);
    for (int i = 0; i < glow.length; i++) {
      Spark p = glow[i];
      if (p.life <= 0) continue;
      double x = ox + p.x, y = oy + p.y;
      if (!visible(r, x, y, 15)) continue;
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
