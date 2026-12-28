package io.tidebreak;

import static io.tidebreak.Battle.*;
import static io.tidebreak.Regression.check;
import static java.lang.Math.*;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Locale;

/** Renders actual game assets off-line. No speaker or microphone is required. */
final class SoundCheck {
  static Soundscape load(long seed) throws IOException {
    return new Soundscape(name -> new FileInputStream("app/src/main/assets/" + name), seed);
  }

  static final class Readout {
    long frames, left, right, hash = 17, difference;
    int peak;

    void add(short[] samples) {
      for (int i = 0; i < samples.length; i += 2) {
        int a = samples[i], b = samples[i + 1];
        left += (long) a * a;
        right += (long) b * b;
        difference += abs(a - b);
        peak = max(peak, max(abs(a), abs(b)));
        hash = (hash * 31 + a) * 31 + b;
        frames++;
      }
    }

    double rms() {
      return sqrt((left + right) / (frames * 2.));
    }
  }

  static Readout render(Soundscape mix, int blocks) {
    short[] pcm = new short[Soundscape.BLOCK * 2];
    Readout data = new Readout();
    for (int j = 0; j < blocks; j++) {
      mix.render(pcm);
      data.add(pcm);
    }
    return data;
  }

  static Readout shot(int x, int y) throws IOException {
    Soundscape mix = load(3981);
    mix.at(FIRE, x, y);
    return render(mix, 180);
  }

  static long take(int style, long seed, boolean previouslyPlayed) throws Exception {
    Soundscape mixer = load(seed);
    Game g = new Game(new Regression.Memory(), mixer);
    g.seaVolume = 0;
    g.opening.music = false;
    g.opening.style = style;
    mixer.scene(g);
    if (previouslyPlayed) {
      mixer.play(BROADSIDE);
      mixer.play(GULL);
      mixer.play(CLICK);
    }
    render(mixer, 215);
    g.opening.start(false);
    short[] block = new short[Soundscape.BLOCK * 2];
    Readout recording = new Readout();
    for (int i = 0; i < Opening.LENGTH[style] * 100; i++) {
      g.tick(.01);
      mixer.render(block);
      recording.add(block);
    }
    mixer.close();
    check(recording.peak > 2000, "Film effects missing");
    return recording.hash;
  }

  static void passage() throws Exception {
    for (int style : new int[] {Opening.GALE, Opening.SHOWCASE})
      check(
          take(style, 41, false) == take(style, 20, true),
          "Opening cues changed with gameplay sound history");
    Soundscape mixer = load(168);
    Game g = new Game(new Regression.Memory(), mixer);
    g.opening.boot();
    check(g.opening.style == Opening.SHOWCASE, "New captain's feature");
    int seconds = Opening.LENGTH[g.opening.style];
    short[] pcm = new short[Soundscape.BLOCK * 2];
    Readout total = new Readout(),
        end = new Readout(),
        home = new Readout(),
        window = new Readout();
    for (int b = 0; b < (seconds + 1) * 100; b++) {
      g.tick(.01);
      mixer.render(pcm);
      window.add(pcm);
      total.add(pcm);
      if (b >= seconds * 100) home.add(pcm);
      else if (b >= (seconds - 1) * 100) end.add(pcm);
      if (b % 10 == 9) {
        if (b > 29) check(window.rms() > 40, "Unplanned silence during passage at " + b);
        window = new Readout();
      }
    }
    check(g.page == Game.Page.HOME, "Feature returned to port");
    check(total.peak < 31800 && total.difference / total.frames > 90, "Headroom and stereo image");
    check(
        end.rms() > 60 && home.rms() > 60 && abs(20 * log10(home.rms() / end.rms())) < 6,
        "Unbroken surf through landfall");
    System.out.printf(
        Locale.ROOT,
        "Feature peak %.1f dBFS, surf at handoff %.0f / %.0f RMS.%n",
        20 * log10(total.peak / 32768.),
        end.rms(),
        home.rms());
    g.sound = false;
    g.opening.start(false);
    render(mixer, 9);
    for (int i = 0; i < seconds * 10; i++) {
      g.tick(.1);
      check(render(mixer, 10).peak == 0, "No muted cue leaks");
    }
    mixer.close();
  }

  static long openingWithStall(boolean stall) throws Exception {
    Soundscape m = load(35);
    Game g = new Game(new Regression.Memory(), m);
    g.fxVolume = g.seaVolume = 0;
    g.opening.boot();
    short[] block = new short[Soundscape.BLOCK * 2];
    Readout meter = new Readout();
    for (int i = 0; i < 150; i++) {
      if (!stall || i < 50 || i >= 84) g.tick(stall && i == 84 ? .35 : .01);
      m.render(block);
      meter.add(block);
    }
    check(g.opening.frame == 90, "Frame clock recovers a 350 ms draw gap");
    check(meter.peak > 500, "Music is audible through a slow draw");
    m.close();
    return meter.hash;
  }

  static void score() throws Exception {
    Soundscape m = load(15);
    Game g = new Game(new Regression.Memory(), m);
    g.fxVolume = g.seaVolume = 0;
    m.scene(g);
    render(m, 100);
    for (int index = 0; index < Opening.LENGTH.length; index++) {
      for (boolean music : new boolean[] {true, false}) {
        g.opening.music = music;
        g.opening.style = index;
        g.opening.start(false);
        short[] block = new short[Soundscape.BLOCK * 2];
        Readout meter = new Readout();
        for (int i = 0; i < 350; i++) {
          g.tick(.01);
          m.render(block);
          meter.add(block);
        }
        check(music ? meter.peak > 500 : meter.peak == 0, "Separate music channel " + index);
        g.back();
        render(m, 15);
        check(render(m, 10).peak == 0, "No score after skip");
      }
    }
    g.opening.music = true;
    g.sound = false;
    g.opening.start(false);
    for (int i = 0; i < 100; i++) {
      g.tick(.01);
      check(render(m, 1).peak == 0, "Master mute overrides music");
    }
    m.close();
  }

  public static void main(String[] args) throws Exception {
    score();
    check(
        openingWithStall(false) == openingWithStall(true),
        "Display hiccups must not repeat or skip samples in the score");
    passage();
    Readout west = shot(-265, 0), east = shot(265, 0), near = shot(0, 0), far = shot(0, 600);
    check(west.left > 3 * west.right && east.right > 3 * east.left, "audible bearing");
    check(west.left == east.right && west.right == east.left, "mirror symmetry");
    check(near.rms() > far.rms() * 2 && far.rms() > 10, "attenuate distant guns");
    check(shot(818, 0).peak == 0, "out-of-earshot culling");
    Soundscape mix = load(99);
    int events = 0;
    for (int id = 0; id < FX_COUNT; id++) {
      mix.play(id);
      Readout first = render(mix, id == GULL ? 1520 : 520);
      mix.play(id);
      Readout next = render(mix, 520);
      check(first.peak > 300 && next.peak > 300, "audible " + id);
      check(first.hash != next.hash, "vary successive cues " + id);
      events += Soundscape.COUNTS[id];
    }
    Soundscape ref = load(7), fast = load(7);
    ref.play(BREAKER);
    fast.play(BREAKER);
    fast.play(BREAKER);
    check(render(ref, 210).hash == render(fast, 210).hash, "suppress duplicate wave");
    Game game = new Game(new Regression.Memory(), mix);
    game.start(0);
    render(mix, 200);
    Readout harbor = render(mix, 260);
    check(harbor.rms() > 30 && harbor.difference > harbor.frames * 20, "stereo sea");
    game.seaVolume = 0;
    mix.scene(game);
    render(mix, 300);
    check(render(mix, 60).peak == 0, "ambience off silences the sea");
    mix.play(FIRE);
    check(render(mix, 20).peak > 1000, "guns independent of ambience");
    game.fxVolume = 0;
    mix.scene(game);
    render(mix, 300);
    mix.play(FIRE);
    check(render(mix, 100).peak == 0, "no effects at zero");
    game.seaVolume = game.fxVolume = 5;
    mix.scene(game);
    render(mix, 200);
    game.battle.player.x += 1.9;
    mix.scene(game);
    render(mix, 50);
    Readout moving = render(mix, 260);
    check(moving.rms() > harbor.rms() * 1.12, "speed brings in bow wash");
    game.start(2);
    Readout storms = new Readout();
    short[] out = new short[Soundscape.BLOCK * 2];
    for (int i = 0; i < 2000; i++) {
      game.battle.time = i * .01;
      mix.scene(game);
      if (i % 7 == 0) mix.play(i / 7 % FX_COUNT);
      mix.render(out);
      storms.add(out);
    }
    check(storms.peak > 10000 && storms.peak < 31500, "overload limiter");
    game.pause();
    render(mix, 400);
    check(render(mix, 10).peak == 0, "pause fades to silence");
    game.back();
    mix.play(BROADSIDE);
    check(render(mix, 15).peak > 3000, "back to sea");
    game.sound = false;
    mix.scene(game);
    render(mix, 5);
    mix.play(BROADSIDE);
    check(render(mix, 100).peak == 0, "mute ambience and cannon");
    game.sound = true;
    mix.scene(game);
    mix.foreground(false);
    check(render(mix, 50).peak == 0, "background silence");
    mix.foreground(true);
    check(render(mix, 50).peak > 100, "foreground resumes");
    System.out.printf(
        Locale.ROOT,
        "%d cues + 4 loops. Stationary / moving RMS %.0f / %.0f. Stress peak %.1f dBFS.%n",
        events,
        harbor.rms(),
        moving.rms(),
        20 * log10(storms.peak / 32768.));
  }
}
