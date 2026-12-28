package io.tidebreak;

import static io.tidebreak.Battle.*;
import static io.tidebreak.Cinema.ease;
import static io.tidebreak.Opening.FPS;

/** Edit decisions for Under Sail, in 60 Hz simulation steps. No video or profile is loaded. */
final class Showcase {
  static final int REEF = 300,
      RESCUE = 800,
      SQUALL = 1254,
      STORM = 1536,
      DECK = 2122,
      NIGHT = 2466,
      PORT = 2964;
  static final int HOME_SHIFT =
      (Opening.LENGTH[Opening.SHOWCASE] - Opening.LENGTH[Opening.GALE]) * FPS;
  static final int STORM_SHIFT = STORM - Passage.OVERHEAD, DECK_SHIFT = DECK - Passage.DECK;

  // Each take starts at the actual spawn. Pre-roll the off-screen sailing at two steps per
  // frame, so joining the rescue and salvage late doesn't stall the displayed simulation.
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
    new Take(Mission.REEF, 7, REEF, 95, RESCUE),
    new Take(Mission.RESCUE, 60, RESCUE, 868, SQUALL),
    new Take(Mission.FLAGSHIP, 33, STORM, 68, DECK),
    new Take(Mission.SALVAGE, 38, NIGHT, 616, PORT)
  };
  SeaReplay live;
  private SeaReplay next;

  void step(Opening o) {
    int frame = o.frame;
    for (Take shot : TAKES) {
      if (frame == shot.end) live = null;
      int start = shot.at - (shot.lead + 1) / 2;
      if (frame == start) next = new SeaReplay(shot.level, shot.seed, shot.lead, o.g.events);
      if (frame >= start && frame < shot.at) {
        next.advance();
        if (next.cursor < 0) next.advance();
      }
      if (frame == shot.at) {
        live = next;
        next = null;
      }
    }
    if (live != null) live.advance();
    o.voyage = live == null ? null : live.sea;
    if (frame < REEF) Passage.cue(o, frame);
    else if (frame >= SQUALL && frame < STORM) Passage.cue(o, frame - STORM_SHIFT);
    else if (frame >= DECK - 109 && frame < NIGHT) Passage.cue(o, frame - DECK_SHIFT);
    else if (frame >= PORT) Passage.cue(o, frame - HOME_SHIFT);
    switch (frame) {
      case REEF - 26:
        o.foley(Passage.CANVAS);
        break;
      case REEF + 45:
        o.cue(GULL, 177, 154);
        break;
      case RESCUE - 14:
        o.cue(SPLASH, 106, 78);
        break;
      case RESCUE + 218:
        o.cue(STRAIN, -88, 66);
        break;
      case SQUALL - 60:
        o.cue(THUNDER, 210, 314);
        break;
      case NIGHT + 58:
        o.cue(SPLASH, -92, 234);
        break;
      case NIGHT + 299:
        o.cue(STRAIN, 82, 165);
        break;
    }
  }

  static double wind(double t) {
    return (.22 * ease(t, 1.7, 5) + .29 * ease(t, 12, 18) + .49 * ease(t, 18.6, 23.2))
        * (1 - ease(t, 38.9, 43.8));
  }

  static double rain(double t) {
    return .72 * ease(t, 18.5, 23.6) * (1 - ease(t, 39.1, 42.7));
  }

  static double score(double t) {
    return 1.76
        - .26 * ease(t, 4.2, 5.6)
        - .27 * ease(t, 15.2, 17)
        - .57 * ease(t, 21.2, 24.1)
        + .35 * ease(t, 25.49, 26.6)
        - .28 * ease(t, 27.7, 29.2)
        - .09 * ease(t, 33.8, 36)
        + 1.16 * ease(t, 39.4, 42.6)
        + .18 * ease(t, 45.1, 48.1)
        - .26 * ease(t, 49.2, 50.3);
  }
}
