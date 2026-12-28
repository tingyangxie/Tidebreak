package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

import java.util.Random;

/**
 * A film has its own clock, input script and sea. It cannot award medals or replace a paused game.
 */
final class Opening {
  static final int DAWN = 0, LOG = 1, STORM = 2, GALE = 3, SHOWCASE = 4, FPS = 60;
  static final int[] LENGTH = {12, 12, 13, 36, 36};
  static final Words[] NAMES = {
    Words.FIRST_LIGHT, Words.JOURNAL, Words.STORM, Words.GALE, Words.SHOWCASE
  };
  static final Words[] STYLES = {
    Words.FIRST_STYLE, Words.SECOND_STYLE, Words.THIRD_STYLE, Words.FULL, Words.PLAY_STYLE
  };
  final Game g;
  Game.Page from = Game.Page.HOME;
  boolean everyLaunch, automatic, music;
  int style, frame;
  double time, controlsUntil;
  Battle voyage;
  Showcase showcase;

  static boolean feature(int style) {
    return style == GALE || style == SHOWCASE;
  }

  boolean feature() {
    return feature(style);
  }

  Opening(Game game) {
    g = game;
    music = g.store.read("filmMusic", 1) == 1;
    style = max(0, min(LENGTH.length - 1, g.store.read("opening", SHOWCASE)));
    everyLaunch = g.store.read("showOpening", 0) == 1;
  }

  void boot() {
    // Only introduce the new film once. Keep explicit selections and launch preferences.
    boolean first = g.store.read("seenOpening", 0) == 0;
    boolean feature = g.store.read("seenUnderSail8", 0) == 0 && g.store.read("opening", -1) == -1;
    boolean disabled = g.calm || g.store.read("showOpening", -1) == 0;
    if (disabled) {
      if (first) g.saveOption("seenOpening", true);
      if (feature) g.saveOption("seenUnderSail8", true);
    } else if (everyLaunch || first || feature) start(true);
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
    controlsUntil = 3.42;
    voyage = null;
    showcase = style == SHOWCASE ? new Showcase() : null;
    g.show(Game.Page.INTRO);
  }

  void revealControls() {
    controlsUntil = max(controlsUntil, time + 1.8);
  }

  void foley(int id) {
    if (g.sound) g.audio.foley(id);
  }

  void exit() {
    finish(false);
  }

  boolean returnsHome() {
    return automatic
        || (feature()
            && (from == Game.Page.HOME
                || (from == Game.Page.SETTINGS && g.settingsFrom == Game.Page.HOME)));
  }

  private void finish(boolean complete) {
    if (automatic) {
      g.saveOption("seenOpening", true);
      if (style == SHOWCASE) g.saveOption("seenUnderSail8", true);
    }
    voyage = null;
    showcase = null;
    boolean landing =
        (complete || automatic && time >= LENGTH[style] - 2.26) && returnsHome() && feature();
    g.show(automatic || landing ? Game.Page.HOME : Game.Page.GALLERY);
    if (landing) {
      // The final shot already contains the live sky, ship and title. Fade in controls alone.
      g.enteredAt -= 1;
      if (!g.calm) g.landfall = g.clock;
    }
  }

  void advance(double seconds) {
    time += seconds;
    int target = (int) floor(time * FPS + 1e-7);
    while (frame < target) {
      frame++;
      if (frame >= FPS * LENGTH[style]) {
        finish(true);
        return;
      }
      if (style == DAWN) dawn();
      else if (style == STORM) storm();
      else if (style == GALE) Passage.step(this);
      else if (style == SHOWCASE) showcase.step(this);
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
        foley(0);
        break;
      case 83:
        cue(READY, -150, 75);
        break;
      case 101:
      case 260:
        foley(1);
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
        foley(2);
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
    duel(frame - 167, 314);
  }

  // Use the same combat rules for both scripts, while reserving a wider pass for the long cut.
  void duel(int step, int duration) {
    if (step < 0 || step > duration) return;
    if (step == 0) {
      voyage = new Battle(2, g.events, new Random(62));
      voyage.nextWave = 30;
      voyage.stormTimer = 3.78;
      voyage.player.angle = -1.1;
      voyage.player.speed = 77;
      voyage.swell.launch(0, 0, .53, 166);
      voyage.swell.travel = -175;
      if (style == GALE) {
        // Keep red to starboard in screen space. The other ships stay beyond the camera.
        voyage.enemies.clear();
        voyage.kits.clear();
        voyage.spawn(428, 36, 1, 162, 2.2);
        voyage.spawn(-930, 54, 1, 90, 3.7);
        voyage.spawn(-680, 610, 2, 242, 4.6);
        voyage.stormTimer = 3.08;
        voyage.player.angle = -.8;
        voyage.swell.travel = -158;
      }
    } else if (step == duration) {
      voyage = null;
      return;
    }
    if (step == 220 && style == STORM) voyage.boost();
    if (voyage != null) {
      Battle b = voyage;
      Body target = b.enemies.get(0);
      double a =
          style == GALE
              ? -.43 + 1.92 * sin((step - 12) * .021)
              : -.78 + 1.52 * sin((step - 12) * .016);
      double throttle = style == GALE ? .68 : .81;
      if (step > 75 && step < 211) {
        double lead = b.player.range(target) / MUZZLE_SPEED;
        b.aim(
            atan2(
                target.y - b.player.y + sin(target.angle) * target.speed * lead,
                target.x - b.player.x + cos(target.angle) * target.speed * lead));
      }
      if (step == 211) b.release();
      b.step(cos(a) * throttle, sin(a) * throttle);
    }
  }
}
