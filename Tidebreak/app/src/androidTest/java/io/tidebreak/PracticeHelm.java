package io.tidebreak;

import static java.lang.Math.*;

/**
 * Varied touch inputs for the captioned walkthrough. Keeps the original accuracy regression
 * separate. Reads a battle, never writes to it, and does not select a world seed.
 */
final class PracticeHelm {
  // Short shots, ordinary draws and time to observe the result of the previous broadside.
  private static final double[] DRAW = {.78, 1.72, 2.21, 1.38, 2.20, 1.85, 2.27, 1.67, 2.16};
  private static final double[] REST = {1.35, .93, 1.24, .86, 1.52, .75, 1.15, 1.31, 1.06};
  private static final double[] OFFSET = {-.133, .045, -.018, .092, -.032, .055, .015, -.048, .022};

  private double heading, radius, lookAt, courseAt, aimAt, nextDraw, since, angle, desired, power;
  private Battle.Body target;
  private boolean holding;
  double leftX, leftY, rightX, rightY;
  boolean press, release, dash;

  void sample(Battle b) {
    double now = b.time;
    Battle.Body ship = b.player;
    boolean rescue = b.mission == Mission.RESCUE;
    Battle.Body goal = rescue ? (b.boats.isEmpty() ? b.harbor : b.boats.get(0)) : b.nearest();
    press = release = dash = false;
    if (goal == null) return;
    double distance = ship.range(goal), bearing = ship.bearing(goal);
    if (now >= courseAt) {
      double correction = .19 * sin(now * 1.86) + .11 * sin(now * .68);
      if (rescue) {
        heading = bearing + correction * min(1, distance / 148);
        radius = distance > 120 ? 58 : 43;
        courseAt = now + (distance > 145 ? .59 : .22);
      } else {
        // Hold a course between glances, ease off the helm to line up, then turn away.
        heading = bearing - (distance > 268 ? .57 : distance < 127 ? 2.06 : 1.49) + correction;
        radius = 47 + 11 * sin(1.48 * now) - (holding && b.focus > .7 ? 11 : 0);
        courseAt = now + .48 + .16 * cos(now * 1.33);
      }
    }
    leftX += (radius * cos(heading) - leftX) * .45;
    leftY += (radius * sin(heading) - leftY) * .45;
    if (rescue) {
      dash =
          b.dashCd <= 0
              && distance > 330
              && abs(Battle.wrap(bearing - ship.angle)) < .26
              && (now > 2 && now < 3 || now > 12 && now < 14 || now > 21 && now < 22);
      return;
    }
    if (b.level == 2 && now >= lookAt && now > 5.7 && b.dashCd <= 0) {
      dash = true;
      lookAt = now + 7.65 + 1.8 * sin(now);
    }
    if (!holding && now >= nextDraw && now > 1.16) {
      press = holding = true;
      target = goal;
      since = aimAt = now;
      angle = bearing + sin(now * 1.1) * .34;
      power = 17;
    }
    if (!holding) return;
    int i = b.salvos % DRAW.length;
    if (now >= aimAt) {
      // Estimate where a ship is headed and correct in small steps, without locking the reticle
      // to the exact moving intercept. A change of target costs time to swing the right thumb.
      if (target.hp <= 0 || ship.range(target) > 400) target = goal;
      double lead = ship.range(target) / 460;
      double dx = target.x - ship.x + lead * target.speed * cos(target.angle);
      double dy = target.y - ship.y + lead * target.speed * sin(target.angle);
      desired = atan2(dy, dx) + OFFSET[i] + .03 * sin(now * 3.7);
      aimAt = now + .155 + .058 * cos(3.35 * now);
    }
    angle = Battle.turn(angle, desired, .125);
    power = min(power + 9, 52 + 6 * sin(2.7 * now));
    rightX = power * cos(angle);
    rightY = power * sin(angle);
    double draw = b.level == 0 && i == 1 ? 2.54 : DRAW[i];
    if (now - since >= draw && b.focus >= .48 && b.player.cd <= 0) {
      release = true;
      holding = false;
      nextDraw = now + REST[i];
    }
  }
}
