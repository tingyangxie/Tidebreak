package io.tidebreak;

import static io.tidebreak.Battle.*;
import static io.tidebreak.Cinema.ease;

/** Under Sail shares the 36-second score and the water-level shots with Through the Gale. */
final class Showcase {
  static final int REEF = 300, RESCUE = 480, SQUALL = 690;
  static final int STORM = Passage.OVERHEAD, DECK = Passage.DECK, NIGHT = 1587, PORT = 1830;

  // Enter each run in motion. Pre-roll in small silent batches, even when two runs overlap.
  private static final class Take {
    final int level, seed, at, lead, end;

    Take(Mission mission, int seed, int at, int lead, int end) {
      level = mission.ordinal();
      this.seed = seed;
      this.at = at;
      this.lead = lead;
      this.end = end;
    }
  }

  private static final Take[] TAKES = {
    new Take(Mission.REEF, 7, REEF, 222, RESCUE),
    new Take(Mission.RESCUE, 60, RESCUE, 1018, SQUALL),
    new Take(Mission.FLAGSHIP, 33, STORM, 307, DECK),
    new Take(Mission.SALVAGE, 38, NIGHT, 771, PORT)
  };
  SeaReplay live;
  private final SeaReplay[] preparing = new SeaReplay[TAKES.length];

  void step(Opening o) {
    int frame = o.frame;
    for (int i = 0; i < TAKES.length; i++) {
      Take shot = TAKES[i];
      if (frame == shot.end) live = null;
      int start = shot.at - (shot.lead + 2) / 3;
      if (frame == start)
        preparing[i] = new SeaReplay(shot.level, shot.seed, shot.lead, o.g.events);
      if (frame >= start && frame < shot.at) {
        SeaReplay run = preparing[i];
        for (int j = 0; j < 3 && run.cursor < 0; j++) run.advance();
      }
      if (frame == shot.at) {
        live = preparing[i];
        preparing[i] = null;
      }
    }
    if (live != null) live.advance();
    o.voyage = live == null ? null : live.sea;
    if (frame < REEF || frame >= SQUALL && frame < NIGHT) Passage.cue(o, frame);
    switch (frame) {
      case REEF - 26:
        o.foley(Passage.CANVAS);
        break;
      case RESCUE - 14:
        o.cue(SPLASH, 106, 78);
        break;
      case RESCUE + 85:
        o.cue(STRAIN, -88, 66);
        break;
      case SQUALL - 60:
        o.cue(THUNDER, 210, 314);
        break;
      case NIGHT + 135:
        o.cue(SPLASH, -92, 234);
        break;
      case PORT + 26:
        o.cue(GULL, 136, 141);
        break;
      case PORT + 108:
        o.cue(STRAIN, 82, 136);
        break;
    }
  }

  static double wind(double t) {
    return (.22 * ease(t, 1.7, 5) + .78 * ease(t, 8, 13.6)) * (1 - ease(t, 25, 29));
  }

  static double rain(double t) {
    return .72 * ease(t, 9.3, 13.6) * (1 - ease(t, 25, 27.7));
  }
}
