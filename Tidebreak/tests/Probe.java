package io.tidebreak;

import static java.lang.Math.*;

class Probe {
  public static void main(String[] args) {
    for (int level = 0; level < 3; level++)
      for (int mode = 0; mode < 6; mode++) {
        Battle b = new Battle(level, id -> {});
        while (!b.ended && b.time < 150) {
          double dx = 0, dy = 0;
          if (mode == 1 && b.stormTimer < 1) b.boost();
          if (mode >= 2) {
            Battle.Body n = b.nearest();
            double a = b.player.bearing(n), d = n.range(b.player);
            double angle = a + (mode % 2 == 0 ? 1 : -1) * (d > 320 ? .5 : d < 125 ? 1.95 : 1.45);
            dx = cos(angle);
            dy = sin(angle);
            if (mode >= 4 && b.stormTimer < 1) b.boost();
          }
          b.step(dx, dy, true);
        }
        System.out.printf(
            "stage %d mode %d  %.1fs hp %d  enemies %d  salvos %d hits %d%n",
            level + 1, mode, b.time, b.player.hp, b.enemies.size(), b.salvos, b.hits);
      }
  }
}
