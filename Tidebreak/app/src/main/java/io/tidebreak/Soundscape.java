package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

import java.io.*;
import java.util.Arrays;
import java.util.Random;

/**
 * One platform-independent stereo mixer for the phone, the desktop and offline tests. The sample
 * bank contains edited recordings. Its random stream never affects gameplay.
 */
final class Soundscape implements Battle.Audio {
  interface Assets {
    InputStream open(String path) throws IOException;
  }

  interface Device {
    void open() throws Exception;

    void write(short[] stereo) throws IOException;

    void close();
  }

  static final int RATE = 48000, BLOCK = 480;
  static final int[] COUNTS = {4, 4, 3, 3, 2, 2, 2, 3, 4, 3, 6, 2, 2, 4, 3, 2, 3, 2, 1, 1, 1, 1};
  // Play levels are independent of peak sample normalization. No loudness setting touches OS
  // volume.
  private static final float[] LEVELS = {
    .62f, .36f, .46f, .28f, .25f, .37f, .33f, .16f, .38f, .22f, .73f, .28f, .40f, .255f, .097f,
    .065f, .43f, .31f
  };
  private static final double[] INTERVAL = {
    .13, .11, .22, .5, .3, .5, .5, .065, .5, .36, .45, .32, 1, .36, 2.7, 15, .32, .35
  };
  private final short[][][] tracks = new short[COUNTS.length][][];
  private final short[][] props = new short[Passage.PLUME + 1][];
  private final Voice[] propVoices = new Voice[props.length];
  private static final float[] PROP_GAIN = {
    1.55f, 1.55f, .91f, .55f, .42f, .79f, .68f, .68f, .83f, .69f
  };
  private static final float[] PROP_PAN = {
    .08f, -.164f, .08f, -.66f, -.14f, .67f, .51f, -.46f, .37f, -.16f
  };
  private final short[][] scores = new short[Opening.LENGTH.length][];
  private int scoreIndex = -1, scoreSample, scoreClock;
  private float scoreLevel;
  private boolean scorePlaying, freshScoreClock;
  private final Voice[] voices = new Voice[14];
  private final Voice[] beds = new Voice[8];
  private final float[] levels = new float[beds.length];
  private final int[] lastChoice = new int[FX_COUNT];
  private final long[] next = new long[FX_COUNT];
  private final Random variation;
  private final Random featureVariation = new Random(0);
  private final int[] featureChoices = new int[FX_COUNT];
  private Opening feature;
  private final float[] left = new float[BLOCK], right = new float[BLOCK];
  private long clock;
  private float master = 0, duck = 1, effectsGain = 1, wavesGain = 1, effects = 1, waves = 1;
  private int recess;
  private boolean enabled = true;
  private double oldTime, woodTime = 2.3, birdTime = 5.2;
  private Game.Page page;
  private volatile boolean active = true, running = true;
  volatile Thread thread;
  volatile Exception failure;
  volatile Device device;
  Battle.Audio touch;

  Soundscape(Assets source, long seed) throws IOException {
    variation = new Random(seed);
    Arrays.fill(lastChoice, -1);
    for (int id = 0; id < COUNTS.length; id++) {
      tracks[id] = new short[COUNTS[id]][];
      for (int k = 0; k < tracks[id].length; k++) {
        String name = "fx" + id + (k == 0 ? "" : String.valueOf((char) ('a' + k))) + ".wav";
        try (InputStream stream = source.open(name)) {
          if (stream == null) throw new FileNotFoundException(name);
          tracks[id][k] = decode(stream, 1);
        }
      }
    }
    for (int i = 0; i < scores.length; i++) {
      try (InputStream in = source.open("score" + i + ".wav")) {
        scores[i] = decode(in, 2);
        if (scores[i].length != Opening.LENGTH[i] * RATE)
          throw new IOException("Mismatched score length");
      }
    }
    for (int i = 0; i < props.length; i++) {
      propVoices[i] = new Voice();
      String stem =
          i < Passage.WINGS
              ? "desk" + i
              : i < Passage.GUNS ? "passage" + (i - Passage.WINGS) : "guns" + (i - Passage.GUNS);
      try (InputStream in = source.open(stem + ".wav")) {
        props[i] = decode(in, 1);
      }
    }
    for (int i = 0; i < voices.length; i++) voices[i] = new Voice();
    for (int i = 0; i < beds.length; i++) {
      int sourceId = FX_COUNT + i / 2;
      boolean leftSide = i % 2 == 0;
      Voice v = beds[i] = new Voice();
      v.set(tracks[sourceId][0], 1, leftSide ? -.84f : .84f, 1, leftSide ? 1 : 1.014f);
      v.loop = true;
      v.position = variation.nextInt(v.samples.length - 1);
    }
  }

  // Signed PCM16 at 24 kHz. Effects are mono and opening scores are stereo.
  private static short[] decode(InputStream in, int channels) throws IOException {
    DataInputStream d = new DataInputStream(in);
    byte[] header = new byte[44];
    d.readFully(header);
    if (header[0] != 'R'
        || header[20] != 1
        || header[22] != channels
        || header[34] != 16
        || header[36] != 'd'
        || (header[24] & 255) + ((header[25] & 255) << 8) != RATE / 2)
      throw new IOException("Invalid PCM header");
    int n = 0;
    for (int i = 43; i >= 40; i--) n = n * 256 + (header[i] & 255);
    if (n < 8 || n > channels * 3_000_000) throw new IOException("Invalid sample size");
    byte[] raw = new byte[n];
    d.readFully(raw);
    short[] samples = new short[n / 2];
    for (int i = 0; i < samples.length; i++)
      samples[i] = (short) ((raw[2 * i] & 255) | (raw[2 * i + 1] << 8));
    return samples;
  }

  private static final class Voice {
    short[] samples;
    double position;
    float increment, l, r, filter, last, panStep;
    boolean loop;

    void set(short[] wave, float gain, float pan, float clarity, float speed) {
      samples = wave;
      position = 0;
      last = 0;
      increment = .5f * speed;
      filter = clarity;
      panStep = 0;
      l = gain * (float) sqrt(1 - max(0, pan));
      r = gain * (float) sqrt(1 + min(0, pan));
    }

    void add(float[] left, float[] right, float gain) {
      if (samples == null) return;
      if (gain < .00001f) {
        if (!loop) samples = null;
        return;
      }
      for (int frame = 0; frame < BLOCK; frame++) {
        int j = (int) position;
        float value = samples[j] + (float) (position - j) * (samples[j + 1] - samples[j]);
        last += (value - last) * filter;
        if (panStep != 0) {
          // Sweep flying sounds across the listener, with the strongest transient in the centre.
          float pan =
              (float) Battle.clamp((position * abs(panStep) - .74) * signum(panStep), -.74, .74);
          left[frame] += last * l * gain * (1 - max(0, pan));
          right[frame] += last * r * gain * (1 + min(0, pan));
        } else {
          left[frame] += last * l * gain;
          right[frame] += last * r * gain;
        }
        position += increment;
        if (position >= samples.length - 1) {
          if (!loop) {
            samples = null;
            break;
          }
          position -= samples.length - 1;
        }
      }
    }
  }

  public synchronized void foley(int index) {
    if (page != Game.Page.INTRO || !enabled || !active) return;
    // Independent tails for muzzle report, projectile, splintering timbers and rolling echo.
    Voice prop = propVoices[index < Passage.WINGS ? 0 : index];
    boolean shot = index == Passage.SHOT;
    boolean bird = index == Passage.WINGS;
    boolean outbound =
        shot
            && feature != null
            && feature.frame > (feature.style == Opening.SHOWCASE ? Showcase.DECK : Passage.DECK);
    prop.set(
        props[index],
        index == Passage.CANVAS
                && feature != null
                && feature.frame
                    > (feature.style == Opening.SHOWCASE ? Showcase.STORM : Passage.OVERHEAD)
            ? .83f
            : PROP_GAIN[index],
        shot || bird ? 0 : PROP_PAN[index],
        1,
        outbound ? 1.12f : 1);
    if (shot) prop.panStep = (outbound ? 1 : -1) * .74f / (24000f * .215f);
    if (bird) prop.panStep = .74f / (24000f * .38f);
  }

  public void play(int id) {
    at(id, 0, 0);
  }

  public synchronized void at(int id, double dx, double dy) {
    // The live sea can vary from run to run. The film has a fixed take and a 60 Hz cue clock,
    // so it is independent of previous battles, gallery clicks and audio buffer boundaries.
    long now = feature == null ? clock : (long) feature.frame * RATE / Opening.FPS;
    if (!enabled || !active || now < next[id]) return;
    Random take = feature == null ? variation : featureVariation;
    int[] previous = feature == null ? lastChoice : featureChoices;
    double distance = hypot(dx, dy);
    if (distance > 790 || (id == SPLASH && distance > 565)) return;
    int choice = 0, count = COUNTS[id];
    if (count > 1) {
      choice = take.nextInt(count - (previous[id] >= 0 ? 1 : 0));
      if (choice >= previous[id] && previous[id] >= 0) choice++;
    }
    Voice v = null;
    double oldest = -1;
    for (Voice candidate : voices) {
      if (candidate.samples == null) {
        v = candidate;
        break;
      }
      double f = candidate.position / candidate.samples.length;
      if (f > oldest) {
        oldest = f;
        v = candidate;
      }
    }
    if (v == null) return;
    next[id] = now + round(RATE * INTERVAL[id]);
    previous[id] = choice;
    double pan = Battle.clamp(dx / 342, -.85, .85);
    double gain = LEVELS[id] * (.89 + take.nextDouble() * .17) / (1 + pow(distance / 438, 1.65));
    if (feature != null && feature.style == Opening.SHOWCASE) {
      // Keep short status chimes behind the sustained woodwinds.
      if (id == WIN) gain *= .58;
      if (id == WINCH || id == ABOARD) gain *= .82;
    }
    double pitch = .944 + .104 * take.nextDouble();
    double clarity = 1 / (1 + distance / 208);
    v.set(tracks[id][choice], (float) gain, (float) pan, (float) clarity, (float) pitch);
    if (effectsGain > 0 && (id == BROADSIDE || id == SINK || id == THUNDER)) recess = 26;
    if (page == Game.Page.PLAY && touch != null && (id == READY || id == BREAKER)) touch.play(id);
  }

  public synchronized void scene(Game g) {
    boolean inGame = g.page == Game.Page.PLAY && g.battle != null;
    boolean film = g.page == Game.Page.INTRO;
    if (enabled != g.sound
        || g.page != page && (g.page == Game.Page.PAUSED || film || page == Game.Page.INTRO)) {
      for (Voice prop : propVoices) prop.samples = null;
      for (Voice v : voices) v.samples = null;
      Arrays.fill(next, 0);
    }
    feature = film && g.opening.feature() ? g.opening : null;
    if (film && page != Game.Page.INTRO) {
      if (feature != null) {
        featureVariation.setSeed(35897);
        // Cold start uses the scored positions. If a sea is already running, preserve its phase.
        for (Voice bed : beds) {
          int offset = featureVariation.nextInt(bed.samples.length - 1);
          if (clock == 0) bed.position = offset;
        }
        Arrays.fill(featureChoices, -1);
        duck = 1;
        recess = 0;
      }
      scoreIndex = g.opening.style;
      scoreSample = 0;
      scoreLevel = 0;
    }
    scorePlaying = film && g.opening.music;
    if (film) {
      scoreClock = (int) (g.opening.time * RATE);
      freshScoreClock = true;
    }
    enabled = g.sound;
    effectsGain = g.fxVolume / 5f;
    if (film)
      effectsGain *=
          g.opening.style == Opening.STORM
              ? .77f
              : g.opening.style == Opening.LOG
                  ? .36f
                  : g.opening.style == Opening.SHOWCASE
                      ? .68f
                      : g.opening.style == Opening.GALE ? .72f : .59f;
    wavesGain = g.seaVolume / 5f;
    page = g.page;
    Battle b = g.battle;
    boolean night = inGame && b.dive != null;
    double speed = inGame ? min(1, b.player.travelSpeed() / 105) : 0;
    double rain = inGame ? b.rainfall() : 0;
    double f = inGame ? 1 : g.page == Game.Page.HOME ? .53 : g.page == Game.Page.PAUSED ? 0 : .23;
    double wind = rain;
    boolean replay = film && g.opening.style == Opening.SHOWCASE;
    if (replay) {
      double t = g.opening.time;
      b = g.opening.voyage;
      wind = Showcase.wind(t);
      rain = Showcase.rain(t);
      night = b != null && b.dive != null;
      double underway = Cinema.ease(t, 1, 5) * (1 - Cinema.ease(t, 48, 52));
      speed = b == null ? underway * (.25 + .36 * wind) : min(.91, b.player.travelSpeed() / 136);
      f = .53 + .13 * underway + .14 * wind;
    } else if (film && g.opening.style == Opening.GALE) {
      double t = g.opening.time;
      wind = Passage.wind(t);
      rain = Passage.rain(t);
      speed = Passage.sail(t) * (.29 + .31 * wind);
      f = .53 + .13 * Passage.sail(t) + .14 * wind;
      rain *= .72;
    } else if (film) {
      Opening sequence = g.opening;
      int style = sequence.style;
      f = style == Opening.LOG ? .28 : style == Opening.DAWN ? .75 : 1;
      speed = sequence.voyage != null ? .75 : style == Opening.LOG ? 0 : .35;
      rain = style == Opening.STORM ? .93 : 0;
      double fade = Battle.clamp((Opening.LENGTH[style] - sequence.time) * 1.4, 0, 1);
      speed *= fade;
      rain *= fade;
      wind = rain;
      f *= fade;
    }
    levels[0] = levels[1] = (float) (f * (night ? .104 : .133));
    // Waves raise the wash on the approaching side, even before crossing the keel.
    if ((inGame || replay && b != null) && b.swell.active()) {
      double d = b.swell.distance(b.player.x, b.player.y);
      double side = Battle.clamp(-b.swell.nx * d / 120, -1, 1);
      double surf = .114 * exp(-d * d / 36400.);
      levels[0] += surf * (1 - .64 * side);
      levels[1] += surf * (1 + .64 * side);
    }
    levels[2] = levels[3] = (float) (speed * (night ? .079 : .103));
    levels[4] = levels[5] = (float) (f * (night ? .019 : .035 + .032 * wind));
    levels[6] = levels[7] = (float) (rain * .13);
    if (!inGame || !enabled) return;
    if (oldTime > b.time) {
      woodTime = 1.65;
      birdTime = 5.2;
    }
    oldTime = b.time;
    if (b.time > woodTime && (abs(b.turnRate) > 1.8 || b.player.lift > .3 || speed > .78)) {
      at(STRAIN, 0, 0);
      woodTime = b.time + 3.7 + variation.nextDouble() * 4.6;
    }
    if (b.time > birdTime && b.level < 2) {
      at(GULL, variation.nextBoolean() ? -178 : 178, 50);
      birdTime = b.time + 21 + variation.nextDouble() * 12;
    }
  }

  // Soft knee leaves ordinary transients unaltered when the mix is below -3 dBFS.
  private static short peak(float value) {
    float a = abs(value);
    if (a > 22500) a = 22500 + (a - 22500) / (1 + (a - 22500) / 8950);
    return (short) copySign(a, value);
  }

  // The stereo source runs at half the mix rate. Correct long frame stalls with a short
  // crossfade rather than pitching the music up and down with every rendered frame.
  private void music() {
    if (scoreIndex < 0 || scorePlaying && scoreClock == 0) return;
    float target = scorePlaying ? (scoreIndex == Opening.STORM ? .61f : .70f) : 0;
    if (scorePlaying && scoreIndex == Opening.GALE) {
      double t = scoreClock / (double) RATE;
      target =
          (float)
              (1.31
                  - .54 * Cinema.ease(t, 9.1, 11.7)
                  - .16 * Cinema.ease(t, 17.1, 21.4)
                  + .45 * Cinema.ease(t, 25.58, 27.6));
    }
    if (scorePlaying && scoreIndex == Opening.SHOWCASE)
      target = (float) Showcase.score(scoreClock / (double) RATE);
    if (target == 0 && scoreLevel < .0001f) {
      scoreIndex = -1;
      return;
    }
    short[] data = scores[scoreIndex];
    int old = scoreSample;
    // A slow render can leave several mixer blocks with the same timestamp. Never rewind
    // to a stale frame while the display is catching up.
    if (scorePlaying && freshScoreClock && abs(scoreClock - old) > RATE * .14)
      scoreSample = scoreClock;
    freshScoreClock = false;
    boolean seek = old != scoreSample;
    for (int i = 0; i < BLOCK; i++, scoreSample++, old++) {
      scoreLevel += (target - scoreLevel) * .004f;
      float f = seek ? i / (float) BLOCK : 1;
      float level = scoreLevel * (.79f + .21f * duck);
      left[i] +=
          level
              * (f * channel(data, scoreSample, 0) + (seek ? (1 - f) * channel(data, old, 0) : 0));
      right[i] +=
          level
              * (f * channel(data, scoreSample, 1) + (seek ? (1 - f) * channel(data, old, 1) : 0));
    }
  }

  private static float channel(short[] data, int frame, int side) {
    int i = (frame & ~1) + side;
    if (i + 2 >= data.length) return 0;
    return (frame & 1) == 0 ? data[i] : (data[i] + data[i + 2]) * .5f;
  }

  private final float[] smooth = new float[beds.length];

  synchronized void render(short[] out) {
    Arrays.fill(left, 0);
    Arrays.fill(right, 0);
    boolean audible = enabled && active;
    effects += (effectsGain - effects) * .26f;
    waves += (wavesGain - waves) * .18f;
    if (recess > 0) recess--;
    duck += ((recess > 0 ? .52f : 1f) - duck) * (recess > 0 ? .31f : .04f);
    for (int i = 0; i < beds.length; i++) {
      smooth[i] += (levels[i] - smooth[i]) * (i / 2 == 1 ? .061f : .027f);
      beds[i].add(left, right, smooth[i] * duck * waves);
    }
    for (Voice v : voices) v.add(left, right, effects);
    for (Voice prop : propVoices) prop.add(left, right, effects);
    music();
    for (int i = 0; i < BLOCK; i++) {
      master += ((audible ? 1 : 0) - master) * .006f;
      out[i * 2] = peak(left[i] * master);
      out[i * 2 + 1] = peak(right[i] * master);
    }
    clock += BLOCK;
  }

  void start(Device line) {
    device = line;
    thread =
        new Thread(
            () -> {
              short[] out = new short[BLOCK * 2];
              try {
                line.open();
                while (running) {
                  synchronized (this) {
                    while (!active && running) wait();
                  }
                  if (!running) break;
                  render(out);
                  device.write(out);
                }
              } catch (Exception e) {
                if (running) failure = e;
              } finally {
                line.close();
              }
            },
            "Tidebreak audio");
    thread.setDaemon(true);
    thread.start();
  }

  synchronized void foreground(boolean value) {
    active = value;
    if (!value) {
      for (Voice prop : propVoices) prop.samples = null;
      for (Voice v : voices) v.samples = null;
      master = 0;
      Arrays.fill(smooth, 0);
    }
    notifyAll();
  }

  synchronized void close() {
    running = false;
    notifyAll();
  }
}
