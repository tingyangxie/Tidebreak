package io.tidebreak;

import static io.tidebreak.Layout.Action.*;
import static java.lang.Math.*;

import java.util.HashMap;
import java.util.Random;

class Regression {
  static class Memory implements Game.Store {
    HashMap<String, Integer> data = new HashMap<>();

    public int read(String key, int fallback) {
      return data.getOrDefault(key, fallback);
    }

    public void write(String key, int n) {
      data.put(key, n);
    }
  }

  static int checks;

  static void check(boolean yes, String message) {
    if (!yes) throw new AssertionError(message);
    checks++;
  }

  static void tap(Game g, double x, double y) {
    g.down(5, x, y);
    g.up(5);
  }

  static void tap(Game g, Layout.Action action) {
    g.layout.arrange();
    Layout.Slot s = g.layout.get(action);
    check(s.visible && g.layout.hit(s.x, s.y) == action, "Unreachable " + action + " on " + g.page);
    tap(g, s.x, s.y);
  }

  static void menu(int w, int h) {
    Memory store = new Memory();
    int[] clicks = {0};
    Game g =
        new Game(
            store,
            i -> {
              if (i == Battle.CLICK) clicks[0]++;
            });
    g.w = w;
    g.h = h;
    check(!g.calm, "moderate weather by default");
    g.layout.arrange();
    Layout.Slot button = g.layout.get(SAIL);
    g.down(5, button.x, button.y);
    g.down(3, button.x, button.y);
    g.up(3);
    check(g.menuPointer == 5 && g.page == Game.Page.HOME, "no secondary click");
    g.move(5, 2, 12);
    g.up(5);
    check(g.page == Game.Page.HOME && g.menuPointer == -1, "drag off cancels");
    tap(g, LANGUAGE);
    check(g.english && new Game(store, i -> {}).english, "English choice persists");
    tap(g, SETTINGS);
    tap(g, ZH);
    tap(g, MOTION);
    tap(g, CONTRAST);
    tap(g, TIPS);
    tap(g, FX_LESS);
    tap(g, SEA_LESS);
    Game restored = new Game(store, id -> {});
    check(
        restored.calm && restored.contrast && !restored.tips && !restored.english,
        "display settings saved");
    check(restored.seaVolume == 4 && restored.fxVolume == 4, "volume settings saved");
    g.layout.arrange();
    Layout.Slot bar = g.layout.get(FX_LEVEL);
    int beforeVolume = clicks[0];
    g.down(8, bar.x, bar.y);
    check(clicks[0] == beforeVolume + 1, "One click to audition effects");
    check(g.fxVolume == 3 && new Game(store, i -> {}).fxVolume == 4, "Preview without disk writes");
    g.down(11, bar.x + 80, bar.y);
    g.move(11, bar.x + 400, bar.y + 22);
    g.up(11);
    check(g.fxVolume == 3 && g.menuPointer == 8, "Hold volume with one finger");
    g.move(8, bar.x - 126, bar.y + 70);
    check(g.fxVolume == 0 && g.seaVolume == 4, "Drag to zero");
    check(clicks[0] == beforeVolume + 1, "Mute does not play another preview");
    g.resetInput();
    check(g.fxVolume == 4, "Canceled adjustment rolled back");
    g.down(5, bar.x - 55, bar.y);
    check(g.fxVolume == 1, "First segment");
    g.move(5, bar.x + 250, bar.y + 50);
    g.up(5);
    check(new Game(store, i -> {}).fxVolume == 5, "Release saves");
    tap(g, SEA_LEVEL);
    check(g.seaVolume == 3 && g.fxVolume == 5, "Tap middle of ambience");
    g.focus = SEA_LEVEL;
    g.menuKey(1, 0, 0, false);
    check(g.seaVolume == 4 && new Game(store, i -> {}).seaVolume == 4, "Keyboard volume");
    tap(g, MASTER);
    check(!g.sound && !new Game(store, i -> {}).sound, "mute");
    tap(g, CLOSE);
    tap(g, SAIL);
    check(g.page == Game.Page.GUIDE, "intro");
    for (int j = 0; j < Game.LESSONS; j++) {
      check(g.lesson == j, "guide sequence");
      tap(g, NEXT);
    }
    check(g.page == Game.Page.PLAY && g.chapter == 0, "start");
    g.down(7, 110, h - 165);
    g.down(3, w - 110, h - 105);
    g.move(3, w - 55, h - 105);
    g.tick(.1);
    check(g.battle.aiming && g.dy < -.95 && g.battle.salvos == 0, "independent hands");
    g.move(3, w - 110, h - 105);
    g.tick(.05);
    g.move(3, w - 165, h - 105);
    check(
        g.battle.focus > .1 && cos(g.battle.direction) > .99,
        "smoothing avoids a full-screen snap");
    for (int frame = 0; frame < 21; frame++) g.tick(Battle.STEP);
    check(
        g.battle.focus > .4 && cos(g.battle.direction) < -.99,
        "crossing hub preserves accumulated aim");
    g.move(3, w - 110, h - 105);
    g.up(3);
    check(!g.battle.aiming && g.stick == 7 && g.battle.salvos == 0, "cancel by centering");
    g.down(2, w - 55, h - 105);
    for (int j = 0; j < 5; j++) g.tick(.1);
    g.up(2);
    check(
        g.battle.salvos == 1 && g.battle.shots.size() == Battle.SHELLS && g.stick == 7,
        "volley on release");
    g.up(7);
    tap(g, 110, h - 105);
    g.tick(.1);
    tap(g, 110, h - 105);
    check(g.battle.dash > 0, "double tap");
    g.down(4, w - 55, h - 105);
    g.tick(.1);
    g.pause();
    g.up(4);
    double time = g.battle.time;
    g.tick(.08);
    check(g.battle.time == time && !g.battle.aiming && g.battle.salvos == 1, "pause cancels");
    tap(g, SETTINGS);
    tap(g, MOTION);
    tap(g, EN);
    tap(g, CLOSE);
    check(
        g.english && !g.calm && g.page == Game.Page.PAUSED && g.battle.time == time,
        "settings preserve pause");
    tap(g, GUIDE);
    g.back();
    check(g.page == Game.Page.PAUSED, "guide returns to pause");
    tap(g, LEAVE);
    tap(g, AREA3);
    Layout.Slot launch = g.layout.get(LAUNCH);
    tap(g, launch.x, launch.y);
    check(g.page == Game.Page.CHART && g.region == 2 && !launch.enabled, "locked level preview");
    tap(g, AREA1);
    tap(g, LAUNCH);
    for (int i = 0; i < 4000 && g.page == Game.Page.PLAY; i++) g.tick(.05);
    check(g.page == Game.Page.LOST && g.unlocked == 0, "defeat");
    tap(g, PRIMARY);
    check(g.page == Game.Page.PLAY && g.battle.player.hp == 100, "retry");
    for (int stage = 0; stage < 3; stage++) {
      check(g.chapter == stage, "chapter order");
      g.battle = new Battle(stage, id -> {}, new Random(42));
      for (int j = 0; j < 1800 && g.page == Game.Page.PLAY; j++) {
        Probe.pilot(g, 0, Battle.FOCUS_TIME, true);
        g.tick(.05);
      }
      check(g.page == (stage == 2 ? Game.Page.COMPLETE : Game.Page.WON), "clear " + stage);
      check(g.stars[stage] > 0 && g.best[stage] > 0, "stars and time");
      tap(g, PRIMARY);
    }
    check(g.page == Game.Page.HOME && new Game(store, i -> {}).unlocked == 2, "persistence");
  }

  static Battle fresh() {
    return new Battle(0, i -> {}, new Random(2));
  }

  static void aim() {
    Battle b = fresh();
    double old = 100;
    for (int i = 0; i <= 130; i++) {
      double angle = Battle.spread(i / 60.);
      check(angle <= old && angle > 0, "monotone focus");
      old = angle;
    }
    for (int j = 0; j < 2; j++) {
      b = fresh();
      b.aim(PI - .01);
      for (int i = 0; i < 30 + j * 105; i++) b.step(0, 0);
      check(b.shots.isEmpty(), "no automatic fire");
      b.release();
      check(b.shots.size() == Battle.SHELLS && b.salvos == 1, "three shots");
      for (Battle.Shot shot : b.shots)
        check(abs(Battle.wrap(atan2(shot.vy, shot.vx) - b.direction)) <= b.lastSpread, "cone wrap");
      b.aim(1);
      b.release();
      check(b.shots.size() == Battle.SHELLS, "cannot bypass reload");
    }
    b = fresh();
    b.aim(.41);
    for (int i = 0; i < 400 && b.disrupted == 0; i++) b.step(0, 0);
    check(
        b.disrupted == 1 && b.focus == 0 && b.aiming && b.player.lift > 0,
        "wave resets but preserves aim");
    for (int i = 0; i < 45; i++) b.step(0, 0);
    check(b.disrupted == 1 && b.focus > .7, "recover once per wave");
    Battle.Body e = b.nearest();
    e.warning = .4;
    e.crossed = 0;
    b.swell.travel = 690;
    b.wash(e);
    check(e.cd > 0 && e.warning == 0, "enemy interrupted");
    b = fresh();
    b.damage(20);
    b.damage(20);
    check(b.player.hp == 80, "grace period");
    b.boost();
    b.hurt = 0;
    b.damage(20);
    check(b.player.hp == 80, "dash");
    b.kits.add(new Battle.Body(0, 0, 0, 1, 0));
    b.step(0, 0);
    check(b.player.hp == 100 && b.kits.isEmpty(), "repair");
  }

  static void gunnery() {
    Battle b = fresh();
    b.aim(0);
    for (int j = 0; j < 21; j++) b.step(0, 0);
    b.release();
    check(b.shots.isEmpty() && b.player.cd == 0 && b.salvos == 0, "mistap spends no ammunition");
    for (int tier = 0; tier < 3; tier++) {
      b = fresh();
      b.aim(.1);
      for (int j = 0; j < new int[] {23, 99, 124}[tier]; j++) b.step(0, 0);
      b.release();
      check(
          b.shots.size() == 3 && b.shots.get(0).damage == (16 + 8 * tier),
          "hold to increase damage");
    }
    b.aim(.8);
    for (int j = 0; j < 124; j++) b.step(0, 0);
    check(
        b.player.cd == 0 && b.focus == Battle.FOCUS_TIME, "full charge always ready after reload");
    b.release();
    check(b.salvos == 2, "immediate second hold and release");
    Battle.Body target = new Battle.Body(200, 30, PI / 2, 1, 100);
    target.speed = 64;
    double t = b.leadTime(target);
    check(
        abs(hypot(200, 30 + t * 64) - Battle.MUZZLE_SPEED * t) < .0001, "moving interception time");
  }

  static void missions() {
    for (int i = 0; i < 30; i++) {
      Battle route = new Battle(1, id -> {}, new Random(i));
      check(
          route.kits.size() == 2 && route.boats.get(0).range(route.boats.get(1)) > 1000,
          "offshore route");
      for (Battle.Body kit : route.kits) {
        check(
            abs(kit.x) > 560 && abs(kit.x) < Battle.WEST_EAST && abs(kit.y) < Battle.SOUTH,
            "reachable outer supply");
        for (Battle.Body boat : route.boats)
          check(kit.range(boat) > 180, "distinct rescue markers");
      }
    }
    Battle rescue = new Battle(1, id -> {});
    rescue.enemies.clear();
    rescue.player.x = rescue.harbor.x;
    rescue.player.y = rescue.harbor.y;
    rescue.step(0, 0);
    check(
        !rescue.ended && rescue.boats.size() == 2,
        "combat alone and docking early cannot finish rescue");
    for (int i = 1; i >= 0; i--) {
      Battle.Body boat = rescue.boats.get(i);
      rescue.player.x = boat.x;
      rescue.player.y = boat.y;
      rescue.step(0, 0);
      check(!rescue.ended && rescue.boats.size() == i, "rescue in either order, need return");
    }
    rescue.player.x = rescue.harbor.x;
    rescue.player.y = rescue.harbor.y;
    rescue.step(0, 0);
    check(rescue.ended && rescue.player.hp > 0, "harbor completes rescue");

    Battle storm = new Battle(2, id -> {});
    Battle.Body boss = storm.enemies.get(2);
    for (int i = 2; i >= 0; i--) {
      check(storm.armor() == i * 30, "guard armor");
      int hp = boss.hp;
      storm.shots.add(new Battle.Shot(boss, 0, 0, false, 32, 50));
      storm.projectiles();
      check(hp - boss.hp == new int[] {32, 22, 13}[i], "flagship damage reduction");
      if (i > 0) storm.enemies.remove(0);
    }
    check(!storm.mission.won(storm), "sinking guards is insufficient");
    storm = new Battle(2, id -> {});
    storm.enemies.remove(2);
    storm.step(0, 0);
    check(storm.ended && storm.player.hp > 0 && storm.enemies.size() == 2, "can bypass guards");
  }

  static void night() {
    Memory store = new Memory();
    Game g = new Game(store, id -> {});
    tap(g, NIGHT);
    check(g.page == Game.Page.GUIDE && g.lesson == Game.NIGHT_LESSON, "salvage guide");
    tap(g, NEXT);
    check(
        g.page == Game.Page.PLAY && g.night() && g.battle.enemies.isEmpty(),
        "salvage from a fresh profile");
    tap(g, g.w - 100, g.h - 72);
    check(g.battle.dash > 0 && g.battle.salvos == 0, "night boost");
    g.pause();
    tap(g, GUIDE);
    check(g.lesson == Game.NIGHT_LESSON, "night pause has a relevant manual");
    tap(g, NEXT);
    check(g.page == Game.Page.PAUSED, "night guide returns to pause");
    // A straight dash can land on a northern buoy. Begin the stationary test at spawn.
    tap(g, RESTART);
    Battle b = g.battle;
    check(g.page == Game.Page.PLAY && b.dash == 0, "night restart clears boost");
    for (int k = 0; k < 100; k++) g.tick(.1);
    check(!b.ended && b.swell.id == 0 && b.player.hp == 100, "safe night voyage");
    for (Dive.Site site : b.dive.sites) {
      b.player.x = site.x;
      b.player.y = site.y;
      b.player.speed = 95;
      g.tick(.1);
      check(!site.recovered && site.progress == 0, "passing does not collect treasure");
      for (int j = 0; j < 6; j++) g.tick(.1);
      check(site.progress > 0 && !site.recovered, "visible winch delay");
      b.player.x = 0;
      b.player.y = 0;
      for (int j = 0; j < 8; j++) g.tick(.1);
      check(site.progress == 0, "leaving search circle releases winch");
      b.player.x = site.x;
      b.player.y = site.y;
      for (int j = 0; j < 14; j++) g.tick(.1);
      check(site.recovered && !b.ended, "return required");
    }
    b.player.x = b.harbor.x;
    b.player.y = b.harbor.y;
    for (int i = 0; i < 20; i++) g.tick(.1);
    check(g.page == Game.Page.WON && g.dives == 1, "night results only once");
    Game saved = new Game(store, id -> {});
    check(saved.dives == 1 && saved.unlocked == 0 && saved.stars[0] == 0, "separate night record");
    tap(g, PRIMARY);
    check(
        g.page == Game.Page.PLAY
            && g.battle.dive.collected == 0
            && g.battle.dive.layout != b.dive.layout,
        "new relic set");
    g.pause();
    tap(g, LEAVE);
    check(g.page == Game.Page.HOME, "exit expedition");
  }

  static void routes() {
    // Drive every three-of-five placement with the actual left stick, including braking.
    java.util.HashSet<Integer> layouts = new java.util.HashSet<>();
    for (int seed = 0; seed < 250 && layouts.size() < 10; seed++) {
      Game g = new Game(new Memory(), id -> {});
      g.start(Game.NIGHT);
      Battle b = g.battle = new Battle(Game.NIGHT, id -> {}, new Random(seed));
      if (!layouts.add(b.dive.layout)) continue;
      for (int frame = 0; frame < 800 && !b.ended; frame++) {
        double x = b.harbor.x, y = b.harbor.y;
        if (!b.dive.complete()) {
          for (Dive.Site point : b.dive.sites) {
            if (!point.recovered) {
              x = point.x;
              y = point.y;
              break;
            }
          }
        }
        double dx = x - b.player.x, dy = y - b.player.y, d = hypot(dx, dy);
        if (d < 36) {
          if (g.stick != -1) g.up(1);
        } else {
          if (g.stick == -1) g.down(1, 110, g.h - 105);
          double power = min(60, d * .84);
          g.move(1, 110 + dx / d * power, g.h - 105 + dy / d * power);
        }
        g.tick(.05);
      }
      check(
          b.ended && b.dive.collected == 3 && b.salvos == 0 && g.dives == 1,
          "navigate layout " + b.dive.layout);
      int old = b.dive.layout;
      Dive next = new Dive(new Random(seed));
      next.avoidRepeat(old, new Random(seed + 7));
      check(next.layout != old && Integer.bitCount(next.layout) == 3, "reroll duplicate sites");
    }
    check(layouts.size() == 10, "all ten buoy combinations navigable");
  }

  static void keyboard() {
    Game g = new Game(new Memory(), i -> {});
    g.desktop = true;
    g.start(0);
    g.key(2, true);
    g.down(Game.MOUSE, 710, 270);
    g.tick(.1);
    check(g.dx == 1 && g.battle.aiming && g.battle.focus > 0, "mouse plus keyboard");
    for (int i = 0; i < 5; i++) g.tick(.1);
    check(
        abs(Battle.wrap(g.battle.direction - atan2(-g.battle.player.y, 230 - g.battle.player.x)))
            < .02,
        "stationary cursor follows moving origin");
    g.pointer(480 + g.battle.player.x, 70);
    g.up(Game.MOUSE);
    check(abs(g.battle.direction + PI / 2) < .001 && g.battle.salvos == 1, "shoot at cursor");
    g.down(Game.MOUSE, 600, 270);
    g.cancelShot();
    g.up(Game.MOUSE);
    check(g.battle.salvos == 1 && !g.battle.aiming, "right click");
    g.key(2, false);
    g.key(1, true);
    for (int i = 0; i < 72; i++) {
      double a = g.battle.player.angle;
      g.tick(Battle.STEP);
      check(abs(Battle.wrap(a - g.battle.player.angle)) < .09, "bounded angular velocity");
    }
    check(cos(g.battle.player.angle) < -.98, "reversal");
  }

  public static void main(String[] args) {
    Memory previous = new Memory();
    previous.write("v3-stars0", 3);
    previous.write("v3-stars1", 2);
    previous.write("v3-best1", 11);
    Game upgrade = new Game(previous, id -> {});
    check(
        upgrade.unlocked == 2 && upgrade.best[1] == 0 && upgrade.stars[1] == 0,
        "keep access, separate records on upgrade");
    menu(864, 648);
    menu(960, 540);
    menu(1170, 540);
    aim();
    gunnery();
    SeaTrials.simulate();
    night();
    routes();
    missions();
    keyboard();
    OpeningCheck.run();
    System.out.println(checks + " gameplay checks passed.");
  }
}
