package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

import java.util.Random;

/**
 * A second, unsaved session. The camera can join a run in progress. Only touches drive the boat.
 */
final class SeaReplay {
  private static final Game.Store TEMPORARY =
      new Game.Store() {
        public int read(String key, int fallback) {
          return fallback;
        }

        public void write(String key, int value) {}
      };
  final Game game;
  Renderer renderer;
  final Battle sea;
  final Body first, second, boss;
  int cursor;

  SeaReplay(int index, int seed, int lead, Battle.Audio events) {
    cursor = -lead;
    game = new Game(TEMPORARY, events);
    game.tips = false;
    game.sound = false;
    game.start(index, new Random(seed));
    sea = game.battle;
    first = sea.enemies.isEmpty() ? null : sea.enemies.get(0);
    second = sea.enemies.size() > 1 ? sea.enemies.get(1) : null;
    boss = sea.enemies.size() > 2 ? sea.enemies.get(2) : null;
  }

  private void point(int id, double x, double y) {
    if (game.stick == id || game.trigger == id) game.move(id, x, y);
    else game.down(id, x, y);
  }

  private void steer(double angle, double throttle) {
    if (throttle == 0) {
      if (game.stick == 0) game.up(0);
      return;
    }
    double r = 8 + 50 * throttle;
    point(0, 110 + r * cos(angle), game.h - 105 + r * sin(angle));
  }

  private void fire(Body target) {
    Body p = sea.player;
    double dist = sea.leadTime(target) * target.speed;
    double a =
        atan2(target.y - p.y + dist * sin(target.angle), target.x - p.x + dist * cos(target.angle));
    point(1, game.w - 110 + 59 * cos(a), game.h - 105 + 59 * sin(a));
  }

  private void dash() {
    game.down(2, game.boostX(), game.h - 72);
    game.up(2);
  }

  void advance() {
    step(cursor++);
  }

  private void step(int frame) {
    if (sea.ended) {
      game.tick(STEP);
      return;
    }
    game.sound = frame >= 0;
    switch (sea.mission) {
      case REEF:
        reef(frame);
        break;
      case RESCUE:
        rescue();
        break;
      case FLAGSHIP:
        flagship();
        break;
      case SALVAGE:
        salvage();
        break;
    }
    game.tick(STEP);
  }

  private void reef(int f) {
    double a =
        f < 0
            ? -.84 + .54 * cos(f * .041)
            : -.31
                + 2.79 * Cinema.ease(f, 5, 140)
                - 4.61 * Cinema.ease(f, 156, 248)
                + 2.21 * Cinema.ease(f, 262, 449);
    steer(a, f < 0 ? .33 : .42);
    if (f >= 13 && f < 157 || f >= 168 && f < 437) fire(first);
    if (f == 157 || f == 437) game.up(1);
  }

  private void rescue() {
    Body p = sea.player;
    Body boat = sea.boats.isEmpty() ? sea.harbor : sea.boats.get(0);
    double a = p.bearing(boat);
    steer(a, 1);
    if (abs(wrap(a - p.angle)) < .35 && sea.dashCd <= 0 && p.range(boat) > 168) dash();
  }

  private void flagship() {
    double t = sea.time;
    double a =
        -.53
            + 3.03 * Cinema.ease(t, .21, 2.41)
            - 1.30 * Cinema.ease(t, 3.75, 6.8)
            + 2.52 * Cinema.ease(t, 5.91, 7.48)
            + 2.56 * Cinema.ease(t, 7.98, 10.9);
    steer(a, t < 2.7 ? .34 : t < 4.41 ? .86 : t < 6.6 ? .59 : .77);
    int n = sea.ticks;
    if (n == 137 || n == 278 || n == 512) game.up(1);
    else if (n < 137) fire(first);
    else if (n >= 151 && n < 278) fire(second);
    else if (n >= 356 && (n < 512 || n > 532)) fire(boss);
    if (n == 409) dash();
  }

  private void salvage() {
    Body p = sea.player;
    Dive d = sea.dive;
    if (!d.complete()) {
      Dive.Site site = d.sites[d.collected];
      double r = hypot(site.x - p.x, site.y - p.y);
      double a = atan2(site.y - p.y, site.x - p.x);
      steer(a, r > 44 ? 1 : 0);
    } else if (d.sites[2].rise > .19) {
      steer(0, 0);
    } else {
      double a = p.bearing(sea.harbor);
      steer(a, 1);
      if (abs(wrap(a - p.angle)) < .22 && sea.dashCd <= 0) dash();
    }
  }
}
