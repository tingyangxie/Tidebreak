package io.tidebreak;

import static io.tidebreak.Battle.*;
import static io.tidebreak.Cinema.ease;

/** Cue sheet for Through the Gale. One 60 Hz clock drives the camera, weather and mixer. */
final class Passage {
  static final int WINGS = 3, CANVAS = 4, SHOT = 5, TIMBER = 6, GUNS = 7, ECHO = 8, PLUME = 9;
  static final int SIGHT = 694, WARNING = 865, SPRAY = 924;
  static final int OVERHEAD = 960, DECK = 1293, SALVO = 1442, HIT = 1492, GAP = 9;
  static final int HOME = 1710;

  static double wind(double t) {
    return ease(t, 3.25, 10.75) * (1 - ease(t, 25.75, 32.5));
  }

  static double rain(double t) {
    return ease(t, 8.4, 13.5) * (1 - ease(t, 25.42, 30.23));
  }

  static double sail(double t) {
    return ease(t, .83, 5.9) * (1 - ease(t, 25.22, 30.6));
  }

  static void step(Opening o) {
    o.duel(o.frame - OVERHEAD, DECK - OVERHEAD);
    cue(o, o.frame);
  }

  static void cue(Opening o, int frame) {
    switch (frame) {
      case 22:
        o.cue(GULL, -127, 60);
        break;
      case 81:
        o.foley(WINGS);
        break;
      case 152:
        o.foley(CANVAS);
        break;
      case 244:
        o.cue(STRAIN, -72, 51);
        break;
      case 322:
        o.cue(SPLASH, 67, 96);
        break;
      case 474:
        o.cue(THUNDER, 239, 332);
        break;
      case 550:
        o.cue(BREAKER, -89, 284);
        break;
      case SIGHT + 19:
        o.cue(THUNDER, 153, 170);
        break;
      case 788:
        o.cue(STRAIN, -174, 51);
        break;
      case WARNING:
        o.cue(FIRE, 214, 88);
        break;
      case SPRAY - 22:
        o.foley(SHOT);
        break;
      case SPRAY - 3:
        o.foley(PLUME);
        break;
      case SPRAY:
        o.cue(SPLASH, -47, 31);
        break;
      case SPRAY + 16:
        o.cue(BREAKER, 7, 43);
        break;
      case DECK - 109:
        o.foley(CANVAS);
        break;
      case DECK - 19:
        o.cue(STRAIN, -61, 77);
        break;
      case DECK + 33:
        o.cue(BREAKER, -140, 100);
        break;
      case DECK + 68:
        o.cue(THUNDER, 71, 208);
        break;
      case SALVO - 42:
        o.cue(WINCH, -117, 50);
        break;
      case SALVO - 2:
        o.foley(GUNS);
        break;
      case SALVO:
        o.cue(BROADSIDE, -140, 43);
        break;
      case SALVO + 20:
        o.foley(SHOT);
        break;
      case HIT:
        o.cue(FIRE, 121, 36);
        o.cue(IMPACT, 147, 55);
        break;
      case HIT + GAP:
        o.cue(SINK, 122, 31);
        break;
      case HIT + 13:
        o.foley(ECHO);
        break;
      case HIT + 31:
        o.foley(TIMBER);
        break;
      case HIT + 101:
        o.cue(SPLASH, 164, 60);
        break;
      case HOME + 60:
        o.cue(GULL, 136, 141);
        break;
      case HOME + 180:
        o.cue(STRAIN, 82, 136);
        break;
    }
  }
}
