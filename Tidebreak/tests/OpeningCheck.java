package io.tidebreak;

import static io.tidebreak.Layout.Action.*;
import static io.tidebreak.Regression.*;

import java.util.Arrays;
import java.util.HashMap;

/** Replay, skip and settings must be isolated from the active save and from one another. */
final class OpeningCheck {
  private static final class Events implements Battle.Audio {
    final int[] cues = new int[Battle.FX_COUNT + Passage.PLUME + 1];

    public void play(int k) {
      cues[k]++;
    }

    public void foley(int k) {
      cues[Battle.FX_COUNT + k]++;
    }
  }

  /** Check outcomes, not just the duration: gameplay tuning can invalidate an old take. */
  private static final class OnScreen {
    boolean interrupted, refocused, sunk, towed, returned, avoided, exposed, crown, moored;
    int liveFrames, visited, armor;

    void sample(Opening opening) {
      Battle b = opening.voyage;
      if (b == null) return;
      liveFrames++;
      visited |= 1 << b.level;
      SeaReplay play = opening.showcase.live;
      check(
          play.sea == b && play.game.page == Game.Page.PLAY && !play.game.desktop,
          "Each gameplay shot uses a live mobile session");
      switch (b.mission) {
        case REEF:
          interrupted |= b.disrupted == 1 && b.waveNotice > 0 && b.focus < .2 && b.aiming;
          refocused |= interrupted && b.focus >= Battle.FOCUS_TIME;
          sunk |= b.ended && b.enemies.isEmpty() && b.salvos == 2 && b.hits >= 5;
          break;
        case RESCUE:
          towed |= b.towed.size() == 2 && b.towed.get(0).range(b.towed.get(1)) > 39;
          returned |= b.ended && b.player.hp > 0 && b.mission.won(b);
          break;
        case FLAGSHIP:
          armor |= 1 << (b.armor() / 30);
          avoided |=
              b.lightning > 0
                  && b.dashCd > 0
                  && Math.hypot(b.stormX - b.player.x, b.stormY - b.player.y) > 67;
          exposed |= b.armor() == 0 && play.boss.hp < play.boss.maxHp && play.boss.x > b.player.x;
          break;
        case SALVAGE:
          crown |= b.dive.complete() && b.dive.sites[2].rise > .9 && b.player.speed < 20;
          moored |= b.ended && b.mission.won(b);
          break;
      }
    }

    void verify(double rate) {
      check(
          visited == 15 && Math.abs(liveFrames * 60 / rate - 2038) < 13,
          "All four live shots at " + rate);
      check(interrupted && refocused && sunk, "Wave interrupts focus before the final salvo");
      check(towed && returned, "Both skiffs in tow and back at port");
      check(avoided && exposed && armor == 7, "Lightning dodge and 60/30/0 armor progression");
      check(crown && moored, "Recover the final relic and sail back to the beacon");
    }
  }

  static void upgradeAndPause() {
    Memory v5 = new Memory();
    v5.write("seenOpening", 1);
    v5.write("seenGale", 1);
    v5.write("v4-stars0", 2);
    Game feature = new Game(v5, i -> {});
    feature.opening.boot();
    check(
        feature.page == Game.Page.INTRO && feature.opening.style == Opening.SHOWCASE,
        "Default upgrade film");
    feature.back();
    Game revisit = new Game(v5, i -> {});
    revisit.opening.boot();
    check(revisit.page == Game.Page.HOME && revisit.stars[0] == 2, "Upgrade is shown just once");
    Memory policy = new Memory();
    policy.write("seenOpening", 1);
    policy.write("opening", Opening.DAWN);
    Game choice = new Game(policy, i -> {});
    choice.opening.boot();
    check(
        choice.page == Game.Page.HOME && choice.opening.style == Opening.DAWN,
        "Existing short preserved");
    policy.write("opening", Opening.GALE);
    choice = new Game(policy, i -> {});
    choice.opening.boot();
    check(
        choice.page == Game.Page.HOME && choice.opening.style == Opening.GALE,
        "Keep a saved Gale selection");
    Memory optOut = new Memory();
    optOut.write("seenOpening", 1);
    optOut.write("showOpening", 0);
    Game quiet = new Game(optOut, i -> {});
    quiet.opening.boot();
    check(quiet.page == Game.Page.HOME, "Explicit opt-out preserved");

    revisit.start(2);
    for (int j = 0; j < 30; j++) revisit.tick(.05);
    revisit.pause();
    Battle paused = revisit.battle;
    double time = paused.time;
    tap(revisit, SETTINGS);
    tap(revisit, FILMS);
    tap(revisit, GALE);
    tap(revisit, PREVIEW);
    for (int j = 0; j < Opening.LENGTH[Opening.GALE] * 10; j++) revisit.tick(.1);
    check(
        revisit.page == Game.Page.GALLERY && revisit.opening.voyage == null,
        "Preview returns to paused gallery");
    tap(revisit, SHOWCASE);
    tap(revisit, PREVIEW);
    for (int j = 0; j < Opening.LENGTH[Opening.SHOWCASE] * 10; j++) revisit.tick(.1);
    check(
        revisit.page == Game.Page.GALLERY
            && revisit.opening.showcase == null
            && revisit.battle == paused,
        "Discard the preview after all four replays");
    tap(revisit, BACK);
    tap(revisit, CLOSE);
    check(
        revisit.page == Game.Page.PAUSED && revisit.battle == paused && paused.time == time,
        "Paused combat remains untouched through both long films");
    tap(revisit, RESUME);
    check(revisit.page == Game.Page.PLAY && revisit.battle == paused, "Resume original voyage");
    tap(quiet, SETTINGS);
    tap(quiet, FILMS);
    tap(quiet, PREVIEW);
    for (int j = 0; j < Opening.LENGTH[quiet.opening.style] * 10; j++) quiet.tick(.1);
    check(quiet.page == Game.Page.HOME && quiet.battle == null, "Land at home from main settings");
  }

  static void run() {
    upgradeAndPause();
    Memory legacy = new Memory();
    legacy.write("v4-calm", 1);
    legacy.write("v4-stars0", 3);
    legacy.write("v4-stars1", 2);
    legacy.write("v4-best1", 36);
    legacy.write("v4-dives", 7);
    legacy.write("learnedV4", 1);
    Game captain = new Game(legacy, i -> {});
    captain.opening.boot();
    check(captain.page == Game.Page.HOME && captain.calm, "Respect reduced motion on upgrade");
    check(
        captain.chartReady()
            && captain.unlocked == 2
            && captain.medals() == 5
            && captain.best[1] == 36
            && captain.dives == 7,
        "V4 progress survives upgrade");
    tap(captain, SETTINGS);
    tap(captain, MOTION);
    captain = new Game(legacy, i -> {});
    captain.opening.boot();
    check(captain.page == Game.Page.HOME && !captain.calm, "No delayed first-launch film");
    tap(captain, FILMS);
    tap(captain, LOG);
    captain.menuKey(0, 0, 0, true);
    check(
        captain.page == Game.Page.INTRO && captain.opening.style == Opening.LOG,
        "Preview highlighted film");
    captain.back();
    captain.back();
    tap(captain, SAIL);
    captain.menuKey(0, 0, 0, true);
    check(captain.page == Game.Page.PLAY && captain.chapter == 2, "Launch highlighted sea");
    Memory state = new Memory();
    Game game = new Game(state, id -> {});
    game.opening.boot();
    check(game.page == Game.Page.INTRO && game.opening.automatic, "Welcome new captain");
    game.down(1, 20, 21);
    game.up(1);
    check(game.page == Game.Page.HOME && game.pressed == null, "Tap to skip");
    game = new Game(state, id -> {});
    game.opening.boot();
    check(game.page == Game.Page.HOME, "No forced replay");
    tap(game, FILMS);
    tap(game, STORM);
    tap(game, SCORE);
    tap(game, AUTOPLAY);
    game = new Game(state, id -> {});
    game.opening.boot();
    check(
        game.page == Game.Page.INTRO && game.opening.style == Opening.STORM && !game.opening.music,
        "Saved opening policy");
    game.menuKey(0, 0, 0, true);
    check(game.page == Game.Page.HOME, "Enter skips");
    tap(game, SETTINGS);
    tap(game, MOTION);
    game = new Game(state, id -> {});
    game.opening.boot();
    check(game.page == Game.Page.HOME, "Reduce motion suppresses autoplay");
    game.start(1);
    for (int i = 0; i < 50; i++) game.tick(.04);
    game.pause();
    Battle original = game.battle;
    double elapsed = original.time, x = original.player.x, y = original.player.y;
    tap(game, SETTINGS);
    tap(game, FILMS);
    check(game.page == Game.Page.GALLERY, "Settings to gallery");
    tap(game, PREVIEW);
    for (int i = 0; i < 87; i++) game.tick(.07);
    check(game.opening.voyage != null && game.opening.voyage != game.battle, "Separate live scene");
    tap(game, SKIP);
    tap(game, BACK);
    tap(game, CLOSE);
    check(
        game.page == Game.Page.PAUSED && game.battle == original && game.opening.voyage == null,
        "Restore pause");
    check(
        original.time == elapsed && original.player.x == x && original.player.y == y,
        "No movement in pause");
    tap(game, RESUME);
    check(game.page == Game.Page.PLAY, "Resume after replay");
    for (int style = 0; style < Opening.LENGTH.length; style++) {
      int[] previous = null;
      for (double rate : new double[] {60, 24, 37, 10}) {
        Events sound = new Events();
        Game g = new Game(state, sound);
        tap(g, FILMS);
        tap(g, Layout.FILM_OPTIONS[style]);
        HashMap<String, Integer> data = new HashMap<>(state.data);
        tap(g, PREVIEW);
        int maxHit = 0, steps = 0;
        OnScreen shown = new OnScreen();
        boolean aligned = true, crest = false;
        do {
          if (style == Opening.SHOWCASE) shown.sample(g.opening);
          if (g.opening.voyage != null) maxHit = Math.max(maxHit, g.opening.voyage.hits);
          if (style == Opening.GALE && g.opening.voyage != null) {
            Battle b = g.opening.voyage;
            aligned &= b.player.x + 65 < b.enemies.get(0).x;
            crest |= b.disrupted > 0;
          }
          g.tick(1 / rate);
          steps++;
        } while (g.page == Game.Page.INTRO && steps < Opening.FPS * Opening.LENGTH[style] + 1);
        check(
            g.page == (Opening.feature(style) ? Game.Page.HOME : Game.Page.GALLERY)
                && g.opening.voyage == null,
            "Correct destination");
        if (style == Opening.SHOWCASE) {
          shown.verify(rate);
          check(
              sound.cues[Battle.ABOARD] == 1 && sound.cues[Battle.WINCH] == 2,
              "Off-camera pickups are silent");
          check(
              g.opening.showcase == null && g.dives == 0,
              "Playback releases its session and treasure");
        }
        if (style == Opening.GALE) {
          check(maxHit == 3, "Feature return fire");
          check(aligned && crest, "Bow crosses the crest without breaking screen direction");
          check(
              sound.cues[Battle.FX_COUNT + Passage.GUNS] == 1
                  && sound.cues[Battle.FX_COUNT + Passage.PLUME] == 1
                  && sound.cues[Battle.FX_COUNT + Passage.ECHO] == 1,
              "One plume and broadside with echo");
          check(
              sound.cues[Battle.FX_COUNT + Passage.SHOT] == 2
                  && sound.cues[Battle.FX_COUNT + Passage.TIMBER] == 1,
              "Passing shots and one broken mast");
        }
        check(steps == (int) (Opening.LENGTH[style] * rate), "Exact cut length");
        check(g.battle == null && data.equals(state.data), "No save in preview");
        check(style != Opening.STORM || maxHit >= 2, "Cannon shot lands in the night cut");
        check(style != Opening.DAWN || sound.cues[Battle.BREAKER] >= 2, "Crest hits the clipper");
        check(style != Opening.LOG || sound.cues[Battle.FX_COUNT + 2] == 1, "One seal");
        check(
            previous == null || Arrays.equals(previous, sound.cues),
            "No duplicate cues at other frame rates");
        previous = sound.cues;
      }
      Events choppySound = new Events();
      Game delayed = new Game(new Memory(), choppySound);
      tap(delayed, FILMS);
      tap(delayed, Layout.FILM_OPTIONS[style]);
      tap(delayed, PREVIEW);
      // A missed render can span a live cut. All cues must survive, once and in time.
      for (int j = 0; j < Opening.LENGTH[style]; j++) {
        delayed.tick(.35);
        delayed.tick(.12);
        delayed.tick(.48);
        delayed.tick(.05);
      }
      check(
          delayed.page == (Opening.feature(style) ? Game.Page.HOME : Game.Page.GALLERY)
              && delayed.opening.frame == Opening.LENGTH[style] * Opening.FPS,
          "A late draw cannot stretch a cut");
      check(Arrays.equals(previous, choppySound.cues), "Cues survive a late draw");
    }
    Game g = new Game(new Memory(), i -> {});
    g.opening.boot();
    for (int i = 0; i < Opening.LENGTH[g.opening.style] * 10 - 1; i++) g.tick(.1);
    g.down(7, 267, 316);
    g.tick(.1);
    g.up(7);
    check(g.page == Game.Page.HOME && g.battle == null, "Late skip does not start a game");
    System.out.println(
        "Verified one-time startup, all opening cuts at four frame rates, replay and return to"
            + " pause.");
  }
}
