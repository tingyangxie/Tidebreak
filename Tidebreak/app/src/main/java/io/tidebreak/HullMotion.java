package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

/** Waterline motion measured at the bow, stern, port and starboard, in chart coordinates. */
final class HullMotion {
  static final double SPRAY = .91;
  double height, pitch, roll, driftX, driftY, bank;
  private double vz, pitchRate, rollRate;
  double strength;
  int sprayId;

  private static double profile(double d) {
    // Broad push ahead of the breaking front, short trough astern, then a soft secondary crest.
    return 21 * exp(-d * d / 1550)
        - 8.2 * exp(-(d + 59) * (d + 59) / 1280)
        + 3.1 * exp(-(d + 114) * (d + 114) / 1650);
  }

  void advance(Body ship, Swell swell) {
    double h = 0, p = 0, r = 0;
    double nx = cos(ship.angle), ny = sin(ship.angle);
    if (swell.active()) {
      double d = swell.distance(ship.x, ship.y);
      if (d < 134 && d > -230) {
        double length = ship.kind == 2 ? 43 : ship.kind == 1 ? 27 : 34;
        double width = length * .49;
        double head = profile(swell.distance(ship.x + nx * length, ship.y + ny * length));
        double stern = profile(swell.distance(ship.x - nx * length, ship.y - ny * length));
        double starboard = profile(swell.distance(ship.x - ny * width, ship.y + nx * width));
        double port = profile(swell.distance(ship.x + ny * width, ship.y - nx * width));
        double incidence = nx * swell.nx + ny * swell.ny;
        double push = Battle.clamp(.88 - incidence * ship.speed / 385, .69, 1.22);
        if (ship.kind == 2) push *= .79;
        h = push * (head + stern + starboard + port + 2 * profile(d)) / 6;
        p = push * atan2(head - stern, 2 * length);
        r = push * atan2(starboard - port, 2 * width);
        // A shell of foam reaches the leading edge before the keel crosses the crest.
        if (sprayId != swell.id && d <= 24 && d >= -28) {
          sprayId = swell.id;
          ship.lift = SPRAY;
          strength = push;
        }
      }
    }
    // Separate rotative and vertical suspension. A larger hull reacts more slowly.
    double stiffness = ship.kind == 2 ? 12 : 16;
    vz += STEP * (stiffness * stiffness * (h - height) - 1.18 * stiffness * vz);
    height += vz * STEP;
    pitchRate += STEP * (237 * (p - pitch) - 18 * pitchRate);
    rollRate += STEP * (166 * (r - roll) - 12.5 * rollRate);
    pitch += pitchRate * STEP;
    roll += rollRate * STEP;
    bank = Battle.clamp(-.72 * (pitch * nx - roll * ny), -.245, .245);
    // A short impulse in the propagation direction, decaying in the water.
    ship.x += driftX * STEP;
    ship.y += driftY * STEP;
    driftX *= .949;
    driftY *= .949;
  }

  void shove(Body ship, Swell swell) {
    double sideways = abs(sin(ship.angle) * swell.nx - cos(ship.angle) * swell.ny);
    double push = (ship.kind == 2 ? 25 : 34) * (1 + .4 * sideways);
    driftX = push * swell.nx;
    driftY = push * swell.ny;
  }
}
