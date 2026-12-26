package io.tidebreak;

import static java.lang.Math.*;

import java.util.HashMap;

public class Regression {
  static class Memory implements Game.Store {
    HashMap<String, Integer> data = new HashMap<>();

    public int read(String k, int fallback) {
      return data.getOrDefault(k, fallback);
    }

    public void write(String k, int v) {
      data.put(k, v);
    }
  }

  static int checks;

  static void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
    checks++;
  }

  static void tap(Game g, double x, double y) {
    g.down(5, x, y);
    g.up(5);
  }

  static void menu(int w, int h) {
    Memory save = new Memory();
    Game g = new Game(save, i -> {});
    g.w = w;
    g.h = h;
    double x = w / 2., y = h / 2.;
    tap(g, w - 51, 43);
    check(!g.sound && !new Game(save, id -> {}).sound, "sound setting");
    tap(g, w * .27, y + 46);
    check(g.page == Game.Page.GUIDE, "first launch");
    for (int i = 0; i < 3; i++) {
      check(g.lesson == i, "page order");
      tap(g, x + 216, y + 149);
    }
    check(g.page == Game.Page.PLAY && g.chapter == 0, "first launch battle");
    g.down(3, 110, h - 163);
    g.down(4, w - 98, h - 99);
    g.tick(.08);
    check(g.dy < -.9 && g.battle.salvos == 1, "simultaneous steering and firing");
    g.up(4);
    check(g.stick == 3 && g.trigger == -1, "independent pointer release");
    g.down(7, w - 224, h - 77);
    check(g.battle.dashCd > 0, "dash");
    g.pause();
    double t = g.battle.time;
    g.tick(.08);
    check(g.battle.time == t && g.stick == -1, "pause resets touch and freezes clock");
    tap(g, x, y + 24);
    g.back();
    check(g.page == Game.Page.PAUSED, "guide returns to pause");
    tap(g, x, y + 152);
    tap(g, x + 258, y + 17);
    check(g.page == Game.Page.CHART, "locked level");
    tap(g, x - 258, y + 17);
    for (int i = 0; i < 4000 && g.page == Game.Page.PLAY; i++) g.tick(.05);
    check(g.page == Game.Page.LOST && g.unlocked == 0, "defeat");
    tap(g, x + 126, y + 142);
    check(g.page == Game.Page.PLAY && g.battle.player.hp == 100, "retry");
    for (int stage = 0; stage < 3; stage++) {
      check(g.chapter == stage, "chapter order");
      g.down(1, w - 98, h - 99);
      for (int j = 0; j < 2400 && g.page == Game.Page.PLAY; j++) {
        Battle b = g.battle;
        if (!b.ended) {
          Battle.Body n = b.nearest();
          double d = b.player.range(n);
          double a = b.player.bearing(n) - (d > 320 ? .5 : d < 125 ? 1.95 : 1.45);
          if (j == 0) g.down(2, 110, h - 105);
          g.move(2, 110 + 60 * cos(a), h - 105 + 60 * sin(a));
        }
        g.tick(.05);
      }
      check(g.page == (stage == 2 ? Game.Page.COMPLETE : Game.Page.WON), "clear " + stage);
      check(g.stars[stage] == 3 && g.best[stage] > 0, "medals and time");
      tap(g, x + 126, y + 142);
    }
    Game restored = new Game(save, i -> {});
    check(
        g.page == Game.Page.HOME && restored.unlocked == 2 && restored.stars[2] == 3,
        "persistence");
  }

  public static void main(String[] args) {
    menu(864, 648);
    menu(960, 540);
    menu(1170, 540);
    Battle b = new Battle(2, i -> {});
    b.damage(20);
    b.damage(20);
    check(b.player.hp == 80, "grace period");
    b.boost();
    b.hurt = 0;
    b.damage(20);
    check(b.player.hp == 80, "dash invulnerability");
    b.kits.add(new Battle.Body(0, 0, 0, 1, 0));
    b.step(0, 0, false);
    check(b.player.hp == 100 && b.kits.isEmpty(), "repair cap and consumption");
    for (int i = 0; i < 3000 && !b.ended; i++) b.step(0, 0, true);
    check(b.ended && b.player.hp <= 0, "stationary firing cannot win final level");
    System.out.println(checks + " gameplay checks passed.");
  }
}
