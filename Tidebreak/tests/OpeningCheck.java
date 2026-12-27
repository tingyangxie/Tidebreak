package io.tidebreak;

import static io.tidebreak.Layout.Action.*;
import static io.tidebreak.Regression.*;

import java.util.Arrays;
import java.util.HashMap;

/** Replay, skip and settings must be isolated from the active save and from one another. */
final class OpeningCheck {
  private static final class Events implements Battle.Audio {
    final int[] cues = new int[Battle.FX_COUNT + 3];

    public void play(int k) {
      cues[k]++;
    }

    public void foley(int k) {
      cues[Battle.FX_COUNT + k]++;
    }
  }

  static void run() {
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
        do {
          if (g.opening.voyage != null) maxHit = Math.max(maxHit, g.opening.voyage.hits);
          g.tick(1 / rate);
          steps++;
        } while (g.page == Game.Page.INTRO && steps < 2000);
        check(g.page == Game.Page.GALLERY && g.opening.voyage == null, "Back to films");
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
    }
    Game g = new Game(new Memory(), i -> {});
    g.opening.boot();
    for (int i = 0; i < 119; i++) g.tick(.1);
    g.down(7, 267, 316);
    g.tick(.1);
    g.up(7);
    check(g.page == Game.Page.HOME && g.battle == null, "Late skip does not start a game");
    System.out.println(
        "Verified one-time startup, all opening cuts at four frame rates, replay and return to"
            + " pause.");
  }
}
