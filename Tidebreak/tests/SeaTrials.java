package io.tidebreak;

import static io.tidebreak.Battle.*;
import static io.tidebreak.Regression.check;
import static java.lang.Math.*;

import java.util.Locale;
import java.util.Random;

/** Fixed-seed checks use the game's normal firing, collision and hull paths. */
final class SeaTrials {
  static double rate(int range, double charge) {
    Battle b = new Battle(0, id -> {}, new Random(8213));
    Body e = b.nearest();
    b.player.x = 520;
    b.player.y = e.y = 515;
    e.x = b.player.x + range;
    e.hp = 1000000;
    int total = 0;
    double minV = 1000, maxV = 0, angle = 0;
    int left = 0, right = 0;
    for (int i = 0; i < 1200; i++) {
      b.aim(0);
      b.focus = charge;
      b.player.cd = 0;
      b.release();
      int side = 0;
      for (Shot s : b.shots) {
        double v = hypot(s.vx, s.vy);
        minV = min(minV, v);
        maxV = max(maxV, v);
        angle = max(angle, abs(atan2(s.vy, s.vx)));
        side += s.vy > 0 ? 1 : -1;
        total++;
      }
      if (side == SHELLS) right++;
      if (side == -SHELLS) left++;
      while (!b.shots.isEmpty()) b.projectiles();
      b.splashes.clear();
    }
    check(total == 3600 && left > 80 && right > 80, "three guns can group on either side");
    check(angle <= spread(charge) && angle > .98 * spread(charge), "random directions match sight");
    check(minV < .97 * MUZZLE_SPEED && maxV > 1.03 * MUZZLE_SPEED, "shot speed varies");
    check(minV > .967 * MUZZLE_SPEED && maxV < 1.033 * MUZZLE_SPEED, "bounded shot speed");
    return b.hits / (double) total;
  }

  /** Sail both pickup orders, with no boosts or weapons, using the left touch control only. */
  static void rescueRoutes() {
    double slowest = 0;
    int lowestHp = 100;
    boolean eastFirst = false, westFirst = false;
    for (int i = 0; i < 60; i++)
      for (int order = 0; order <= 1; order++) {
        Game game = new Game(new Regression.Memory(), id -> {});
        game.start(Mission.RESCUE.ordinal());
        Battle b = game.battle = new Battle(game.chapter, id -> {}, new Random(6137L * i + 53));
        Body first = b.boats.get(order);
        eastFirst |= first.x > 0;
        westFirst |= first.x < 0;
        game.down(3, 110, game.h - 105);
        for (int tick = 0; tick < 500 && !b.ended; tick++) {
          Body target =
              b.boats.size() == 2 ? first : b.boats.size() == 1 ? b.boats.get(0) : b.harbor;
          double a = b.player.bearing(target);
          game.move(3, 110 + 60 * cos(a), game.h - 105 + 60 * sin(a));
          game.tick(.1);
        }
        game.up(3);
        check(
            b.ended
                && b.player.hp > 0
                && b.salvos == 0
                && b.towed.size() == 2
                && b.player.range(b.harbor) <= 53,
            "unarmed rescue " + i + "/" + order);
        check(b.time < b.mission.par, "rescue time medal reachable " + i + "/" + order);
        slowest = max(slowest, b.time);
        lowestHp = min(lowestHp, b.player.hp);
      }
    check(eastFirst && westFirst, "both rescue approaches");
    System.out.printf(
        Locale.ROOT,
        "120 unarmed rescues, both pickup orders, slowest %.1f s, minimum HP %d%n",
        slowest,
        lowestHp);
  }

  static void simulate() {
    rescueRoutes();
    double previous = 1.1;
    for (int range : new int[] {150, 300, 450}) {
      double full = rate(range, FOCUS_TIME), medium = rate(range, 1.55), quick = rate(range, .45);
      check(full < previous && full > medium && medium > quick, "aim and distance both matter");
      check(range != 450 || (full < .72 && full > .49), "long shots are uncertain but worthwhile");
      previous = full;
      System.out.printf(
          Locale.ROOT,
          "Stationary patrol at %d, 3600 shots each at 0.45 / 1.55 / 2.05 s: %.1f%% / %.1f%% /"
              + " %.1f%%%n",
          range,
          100 * quick,
          100 * medium,
          100 * full);
    }
    // A single wave has a leading edge, a crest, a trough and a damped recovery.
    for (int heading = 0; heading < 8; heading++) {
      Body hull = new Body(0, 0, heading * PI / 4, 0, 100);
      Swell crest = new Swell();
      crest.launch(0, 0, 0, 136);
      crest.travel = -160;
      double high = 0, low = 0, maxPitch = 0, maxRoll = 0, maximumStep = 0;
      boolean hit = false, led = false;
      for (int i = 0; i < 220; i++) {
        crest.travel += STEP * crest.velocity;
        crest.age += STEP;
        double prev = hull.motion.height;
        if (!hit && crest.distance(hull.x, hull.y) <= 0) {
          hull.motion.shove(hull, crest);
          hit = true;
        }
        hull.motion.advance(hull, crest);
        HullMotion m = hull.motion;
        if (!hit && m.height > 2) led = true;
        high = max(high, m.height);
        low = min(low, m.height);
        maxPitch = max(maxPitch, abs(m.pitch));
        maxRoll = max(maxRoll, abs(m.roll));
        maximumStep = max(maximumStep, abs(m.height - prev));
      }
      check(
          led && high > 10 && low < -1.5 && maximumStep < 1.5,
          "gradual heave before impact and trough");
      check(hull.x > 9 && hull.x < 17 && hull.y == 0, "bounded drift with the wave");
      check(abs(hull.motion.height) < .05 && abs(hull.motion.bank) < .001, "hull settles");
      if (heading % 4 == 0) check(maxPitch > maxRoll, "bow-on pitch dominates");
      if (heading % 4 == 2) check(maxRoll > maxPitch, "beam-on roll dominates");
    }
    Game game = new Game(new Regression.Memory(), id -> {});
    game.desktop = true;
    game.start(Game.NIGHT);
    Battle b = game.battle;
    for (int i = 0; i < 100; i++) b.step(0, 0);
    check(b.camera.x == 0 && b.camera.y == 0, "moored view remains still");
    double jump = 0, reversal = 0, prev = 0;
    for (int i = 0; i < 2200; i++) {
      double x = b.camera.x;
      b.step(i < 810 ? 1 : -1, 0);
      double dt = b.camera.x - x;
      jump = max(jump, abs(dt));
      reversal = max(reversal, abs(dt - prev));
      prev = dt;
      if (i == 809) check(b.player.x == WEST_EAST && b.camera.x > 900, "beyond east screen");
    }
    check(b.player.x == -WEST_EAST && b.camera.x < -900, "beyond west screen");
    check(jump < 2 && reversal < .17, "no single-frame camera reversal");
    game.start(0);
    b = game.battle;
    game.key(2, true);
    game.down(Game.MOUSE, 785, 140);
    for (int i = 0; i < 230; i++) game.tick(STEP);
    game.pointer(785, 140);
    check(b.camera.x > 190 && b.aiming, "aim stays active while sailing off centre");
    check(
        abs(
                wrap(
                    b.direction
                        - atan2(
                            140 - game.h * .5 + b.camera.y - b.player.y,
                            785 - game.w * .5 + b.camera.x - b.player.x)))
            < 1e-8,
        "panned cursor aims in chart coordinates");
  }
}
