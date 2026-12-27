package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

import java.util.Random;

/**
 * A film has its own clock, input script and sea. It cannot award medals or replace a paused game.
 */
final class Opening {
  static final int DAWN = 0, LOG = 1, STORM = 2, FPS = 60;
  static final int[] LENGTH = {12, 12, 13};
  static final Words[] NAMES = {Words.FIRST_LIGHT, Words.JOURNAL, Words.STORM};
  static final Words[] STYLES = {Words.FIRST_STYLE, Words.SECOND_STYLE, Words.THIRD_STYLE};
  final Game g;
  Game.Page from = Game.Page.HOME;
  boolean everyLaunch, automatic, music;
  int style, frame;
  double time;
  Battle voyage;

  Opening(Game game) {
    g = game;
    music = g.store.read("filmMusic", 1) == 1;
    style = max(0, min(LENGTH.length - 1, g.store.read("opening", 0)));
    everyLaunch = g.store.read("showOpening", 0) == 1;
  }

  void boot() {
    boolean first = g.store.read("seenOpening", 0) == 0;
    // An existing reduced-motion profile should not get a delayed surprise on a later launch.
    if (first && g.calm) g.saveOption("seenOpening", true);
    if (!g.calm && (everyLaunch || first)) start(true);
  }

  void choose(int index) {
    style = index;
    g.store.write("opening", index);
  }

  void toggle() {
    if (g.calm) return;
    everyLaunch = !everyLaunch;
    g.saveOption("showOpening", everyLaunch);
  }

  void start(boolean auto) {
    automatic = auto;
    frame = 0;
    time = 0;
    voyage = null;
    g.show(Game.Page.INTRO);
  }

  void exit() {
    if (automatic) g.saveOption("seenOpening", true);
    voyage = null;
    g.show(automatic ? Game.Page.HOME : Game.Page.GALLERY);
  }

  void advance(double seconds) {
    time += seconds;
    int target = (int) floor(time * FPS + 1e-7);
    while (frame < target) {
      frame++;
      if (frame >= FPS * LENGTH[style]) {
        exit();
        return;
      }
      if (style == DAWN) dawn();
      else if (style == STORM) storm();
      else log();
    }
  }

  void cue(int id, double x, double depth) {
    if (g.sound) g.audio.at(id, x, depth);
  }

  // Each cut is on an integer step, so an audio event never depends on the render rate.
  void dawn() {
    switch (frame) {
      case 14:
        cue(GULL, 135, 120);
        break;
      case 109:
        cue(STRAIN, -120, 40);
        break;
      case 178:
        cue(SPLASH, 35, 110);
        break;
      case 246:
        cue(BREAKER, 110, 90);
        break;
      case 252:
        voyage = new Battle(0, g.events, new Random(581));
        voyage.player.angle = -2.66;
        voyage.player.speed = 86;
        voyage.nextWave = 30;
        voyage.swell.launch(0, 0, .38, 143);
        voyage.swell.travel = -480;
        break;
      case 326:
        voyage.boost();
        break;
      case 514:
        voyage = null;
        cue(STRAIN, 70, 108);
        break;
      case 552:
        cue(GULL, -180, 35);
        break;
      case 583:
        cue(ABOARD, 0, 105);
        break;
    }
    if (voyage != null) {
      double a = -2.74 + .86 * sin((frame - 273) * .018);
      voyage.step(cos(a), sin(a));
    }
  }

  void log() {
    switch (frame) {
      case 9:
      case 484:
        g.audio.foley(0);
        break;
      case 83:
        cue(READY, -150, 75);
        break;
      case 101:
      case 260:
        g.audio.foley(1);
        break;
      case 240:
        cue(ABOARD, -12, 106);
        break;
      case 368:
        cue(SPLASH, 178, 94);
        break;
      case 475:
        cue(READY, 53, 25);
        break;
      case 556:
        g.audio.foley(2);
        break;
      case 609:
        cue(GULL, -110, 170);
        break;
    }
  }

  void storm() {
    switch (frame) {
      case 29:
        cue(THUNDER, -134, 54);
        break;
      case 79:
        cue(BREAKER, 90, 36);
        break;
      case 154:
        cue(BROADSIDE, -45, 85);
        break;
      case 167:
        voyage = new Battle(2, g.events, new Random(62));
        voyage.nextWave = 30;
        voyage.stormTimer = 3.78;
        voyage.player.angle = -1.1;
        voyage.player.speed = 77;
        voyage.swell.launch(0, 0, .53, 166);
        voyage.swell.travel = -175;
        break;
      case 387:
        voyage.boost();
        break;
      case 481:
        voyage = null;
        break;
      case 518:
        cue(BROADSIDE, 118, 8);
        break;
      case 546:
        cue(SINK, -158, 30);
        break;
      case 592:
        cue(THUNDER, 105, 105);
        break;
      case 635:
        cue(STRAIN, -40, 85);
        break;
    }
    if (voyage != null) {
      Battle b = voyage;
      Body target = b.enemies.get(0);
      double a = -.78 + 1.52 * sin((frame - 179) * .016);
      if (frame > 242 && frame < 378) {
        double lead = b.player.range(target) / MUZZLE_SPEED;
        b.aim(
            atan2(
                target.y - b.player.y + sin(target.angle) * target.speed * lead,
                target.x - b.player.x + cos(target.angle) * target.speed * lead));
      }
      if (frame == 378) b.release();
      b.step(cos(a) * .81, sin(a) * .81);
    }
  }
}
