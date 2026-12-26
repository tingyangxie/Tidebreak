package io.tidebreak;

import static java.lang.Math.*;

/** Camera in world units. A short change of heading inside the slack area never pans the sea. */
final class FollowCamera {
  double x, y;
  private double anchorX, anchorY, velocityX, velocityY;
  private static final double FREQ = 8.1;
  private static final double KEEP = exp(-FREQ * Battle.STEP);

  void step(Battle.Body boat) {
    anchorX = Battle.clamp(anchorX, boat.x - 59, boat.x + 59);
    anchorY = Battle.clamp(anchorY, boat.y - 31, boat.y + 31);
    // Exact critically damped step, independent of render refresh rate. Do not
    // follow sight, recoil, swell heave, or weather offsets.
    double dx = x - anchorX, dy = y - anchorY;
    double ax = velocityX + FREQ * dx, ay = velocityY + FREQ * dy;
    x = anchorX + (dx + ax * Battle.STEP) * KEEP;
    y = anchorY + (dy + ay * Battle.STEP) * KEEP;
    velocityX = (velocityX - FREQ * ax * Battle.STEP) * KEEP;
    velocityY = (velocityY - FREQ * ay * Battle.STEP) * KEEP;
  }
}
