package io.tidebreak;

import static java.lang.Math.*;

import java.util.Random;

class Probe {
  static double angle(Battle b, Battle.Body n) {
    double lead = b.leadTime(n);
    return atan2(
        n.y + sin(n.angle) * n.speed * lead - b.player.y,
        n.x + cos(n.angle) * n.speed * lead - b.player.x);
  }

  static void pilot(Game g, double error, double charge, boolean steer) {
    Battle b = g.battle;
    if (b.ended) return;
    Battle.Body n = b.nearest();
    if (b.mission == Mission.RESCUE && steer) {
      Battle.Body goal = b.boats.isEmpty() ? b.harbor : b.boats.get(0);
      double a = b.player.bearing(goal);
      if (g.stick == -1) g.down(1, 110, g.h - 105);
      g.move(1, 110 + 60 * cos(a), g.h - 105 + 60 * sin(a));
      if (n == null) return;
    } else if (steer && n != null) {
      double d = b.player.range(n);
      double a = b.player.bearing(n) - (d > 315 ? .55 : d < 135 ? 1.92 : 1.48);
      if (g.stick == -1) g.down(1, 110, g.h - 105);
      g.move(1, 110 + 60 * cos(a), g.h - 105 + 60 * sin(a));
    }
    if (n == null) return;
    double a = angle(b, n) + error;
    if (g.trigger == -1 && b.player.cd < 1.65) g.down(2, g.w - 110, g.h - 105);
    if (g.trigger != -1) {
      g.move(2, g.w - 110 + 60 * cos(a), g.h - 105 + 60 * sin(a));
      if (b.focus >= min(charge, Battle.FOCUS_TIME) && b.player.cd == 0) g.up(2);
    }
  }

  public static void main(String[] args) {
    for (int level = 0; level < 3; level++)
      for (int mode = 0; mode < 5; mode++) {
        int won = 0, hp = 0, hits = 0, salvos = 0;
        double time = 0;
        for (int i = 0; i < 20; i++) {
          Random r = new Random(i);
          Game g = new Game(new Regression.Memory(), id -> {});
          g.start(level);
          Battle b = g.battle = new Battle(level, id -> {}, r);
          while (!b.ended && b.time < 100) {
            double error = mode < 2 ? 0 : r.nextGaussian() * (mode == 2 ? .09 : .055);
            pilot(g, error, mode == 4 ? .45 : mode == 3 ? 1.25 : Battle.FOCUS_TIME, mode != 0);
            g.tick(.1);
          }
          if (b.ended && b.player.hp > 0) won++;
          hp += b.player.hp;
          time += b.time;
          hits += b.hits;
          salvos += b.salvos;
        }
        System.out.printf(
            "L%d mode%d  %d/20 wins, avg %.1fs, hp %d, accuracy %d%%, %.1f salvos%n",
            level + 1,
            mode,
            won,
            time / 20,
            hp / 20,
            hits * 100 / max(1, Battle.SHELLS * salvos),
            salvos / 20.);
      }
  }
}
