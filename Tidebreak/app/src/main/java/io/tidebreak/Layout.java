package io.tidebreak;

import static io.tidebreak.Layout.Action.*;
import static java.lang.Math.*;

/** Logical units. A control has exactly one rectangle for drawing, touch and keyboard focus. */
final class Layout {
  static final int GRID = 8,
      STEP = 28,
      HALF = GRID / 2,
      EDGE = GRID * 3,
      GUTTER = GRID * 2,
      PAD = GRID * 3,
      ROW = GRID * 8,
      BUTTON = GRID * 7;

  enum Action {
    SAIL,
    NIGHT,
    GUIDE,
    SETTINGS,
    LANGUAGE,
    FILMS,
    DAWN,
    LOG,
    STORM,
    GALE,
    SHOWCASE,
    PREVIEW,
    AUTOPLAY,
    SCORE,
    SKIP,
    BACK,
    CLOSE,
    PREVIOUS,
    NEXT,
    AREA1,
    AREA2,
    AREA3,
    LAUNCH,
    RESUME,
    RESTART,
    LEAVE,
    PRIMARY,
    SECONDARY,
    ZH,
    EN,
    MASTER,
    SEA_LESS,
    SEA_LEVEL,
    SEA_MORE,
    FX_LESS,
    FX_LEVEL,
    FX_MORE,
    MOTION,
    TIPS,
    CONTRAST,
    PAUSE
  }

  static boolean level(Action action) {
    return action == FX_LEVEL || action == SEA_LEVEL;
  }

  static final Action[] FILM_OPTIONS = {DAWN, LOG, STORM, GALE, SHOWCASE};
  static final Action[] FILM_ORDER = {SHOWCASE, GALE, DAWN, LOG, STORM};
  static final Action[] SEAS = {AREA1, AREA2, AREA3};
  static final double[][] PORTS = {{.196, .60}, {.486, .264}, {.805, .555}};

  static final class Slot {
    final Action id;
    double x, y, w, h;
    boolean visible, enabled;

    Slot(Action id) {
      this.id = id;
    }

    boolean contains(double a, double b) {
      return visible && enabled && abs(a - x) <= w * .5 && abs(b - y) <= h * .5;
    }

    double left() {
      return x - w * .5;
    }

    double top() {
      return y - h * .5;
    }
  }

  private final Game g;
  private final Slot[] slots = new Slot[Action.values().length];
  private final Slot[] order = new Slot[slots.length];
  int count;
  double cx, cy, chartWidth, chartLeft, chartTop, chartHeight, sideX, homeX;

  Layout(Game game) {
    g = game;
    for (Action key : Action.values()) slots[key.ordinal()] = new Slot(key);
  }

  private Slot put(Action id, double x, double y, double width, double height) {
    Slot s = get(id);
    s.x = x;
    s.y = y;
    s.w = width;
    s.h = height;
    s.visible = s.enabled = true;
    order[count++] = s;
    return s;
  }

  Slot get(Action action) {
    return action == null ? null : slots[action.ordinal()];
  }

  Slot item(int i) {
    return order[i];
  }

  Action hit(double x, double y) {
    for (int i = 0; i < count; i++) if (order[i].contains(x, y)) return order[i].id;
    return null;
  }

  Action advance(Action id, int delta) {
    int i = 0;
    while (i < count && order[i].id != id) i++;
    if (i == count) i = delta > 0 ? -1 : 0;
    for (int j = 0; j < count; j++) {
      i = (i + delta + count) % count;
      if (order[i].enabled) return order[i].id;
    }
    return null;
  }

  Action towards(Action id, int dx, int dy) {
    Slot p = get(id), best = null;
    if (p == null || !p.visible) return advance(null, 1);
    double score = Double.MAX_VALUE;
    for (int j = 0; j < count; j++) {
      Slot q = order[j];
      if (!q.enabled) continue;
      double u = q.x - p.x, v = q.y - p.y, d = u * dx + v * dy;
      if (d < 1) continue;
      // A wide button should move to the row immediately below it, even when the next
      // centered button is two rows away. Use the gap between edges for side deviation.
      double reach = (abs(dx) * (p.h + q.h) + abs(dy) * (p.w + q.w)) * .5;
      double deviation = max(0, abs(v * dx - u * dy) - reach);
      double f = d + deviation * 2 + deviation * deviation / d;
      if (f < score) {
        score = f;
        best = q;
      }
    }
    return best != null ? best.id : id;
  }

  void arrange() {
    for (int j = 0; j < count; j++) order[j].visible = false;
    count = 0;
    int w = g.w, h = g.h;
    cx = w * .5;
    cy = h * .5;
    homeX = round(max(232, min(.275 * w, 388)) / HALF) * HALF;
    switch (g.page) {
      case HOME:
        int primary = 45 * GRID, secondary = (primary - GUTTER) / 2;
        put(SAIL, homeX, cy + 36, primary, ROW);
        put(NIGHT, homeX - (secondary + GUTTER) / 2, cy + 112, secondary, BUTTON);
        put(GUIDE, homeX + (secondary + GUTTER) / 2, cy + 112, secondary, BUTTON);
        put(FILMS, homeX, cy + 186, 252, BUTTON);
        put(LANGUAGE, w - 216, 48, 96, BUTTON);
        put(SETTINGS, w - 88, 48, 128, BUTTON);
        break;
      case GALLERY:
        double half = min(560, HALF * floor((w - 2 * EDGE) / (2. * HALF)));
        double cards =
            HALF * floor((2 * half - 2 * GUTTER - max(296, .34 * 2 * half)) / (2 * HALF));
        double shorts = 2 * half - 2 * (cards + GUTTER);
        for (int i = 0; i < 2; i++)
          put(FILM_ORDER[i], cx - half + cards * .5 + i * (cards + GUTTER), cy - 42, cards, 272);
        for (int i = 2; i < FILM_ORDER.length; i++)
          put(FILM_ORDER[i], cx + half - shorts * .5, cy - 42 + (i - 3) * 96, shorts, 80);
        put(PREVIEW, cx + half - 128, cy + 146, 256, BUTTON);
        put(AUTOPLAY, cx - half + 136, cy + 146, 272, BUTTON).enabled = !g.calm;
        put(SCORE, cx - half + 400, cy + 146, 224, BUTTON);
        put(BACK, 84, 48, 120, BUTTON);
        put(LANGUAGE, w - 80, 48, 112, BUTTON);
        break;
      case INTRO:
        if (g.opening.style == Opening.SHOWCASE && g.opening.voyage != null)
          put(SKIP, 86, 114, 124, BUTTON);
        else put(SKIP, w - 86, h - 48, 124, BUTTON);
        break;
      case CHART:
        double total = min(w - 2 * EDGE, 1104);
        chartWidth = total - 304 - GUTTER;
        chartHeight = min(h - 160, 480);
        chartTop = cy - chartHeight / 2 + 8;
        chartLeft = cx - total / 2;
        sideX = chartLeft + chartWidth + GUTTER + 152;
        for (int i = 0; i < 3; i++)
          put(
              SEAS[i],
              chartLeft + PORTS[i][0] * chartWidth,
              chartTop + PORTS[i][1] * chartHeight + 13,
              144,
              112);
        put(LAUNCH, sideX, chartTop + chartHeight - 48, 256, 56).enabled = g.region <= g.unlocked;
        put(GUIDE, w - 100, 48, 152, BUTTON);
        put(BACK, 84, 48, 120, BUTTON);
        break;
      case GUIDE:
        put(NEXT, cx + 254, cy + 166, 212, BUTTON);
        put(PREVIOUS, cx - 266, cy + 166, 188, BUTTON);
        put(CLOSE, cx + 340, cy - 176, BUTTON, BUTTON);
        break;
      case PLAY:
        put(PAUSE, w - 48, 48, BUTTON, BUTTON);
        break;
      case PAUSED:
        put(RESUME, cx + 160, cy - 112, 264, BUTTON);
        put(GUIDE, cx + 160, cy - 44, 264, BUTTON);
        put(SETTINGS, cx + 160, cy + 24, 264, BUTTON);
        put(RESTART, cx + 160, cy + 92, 264, BUTTON);
        put(LEAVE, cx + 160, cy + 160, 264, BUTTON);
        break;
      case SETTINGS:
        put(ZH, cx + 92, cy - 116, 128, BUTTON);
        put(EN, cx + 228, cy - 116, 128, BUTTON);
        put(MASTER, cx - 176, cy - 116, 232, BUTTON);
        put(FX_LESS, cx - 264, cy - 8, BUTTON, BUTTON);
        put(FX_LEVEL, cx - 154, cy - 8, 5 * STEP + 12, BUTTON);
        put(FX_MORE, cx - 44, cy - 8, BUTTON, BUTTON);
        put(SEA_LESS, cx - 264, cy + 104, BUTTON, BUTTON);
        put(SEA_LEVEL, cx - 154, cy + 104, 5 * STEP + 12, BUTTON);
        put(SEA_MORE, cx - 44, cy + 104, BUTTON, BUTTON);
        put(MOTION, cx + 160, cy - 42, 264, BUTTON);
        put(TIPS, cx + 160, cy + 32, 264, BUTTON);
        put(CONTRAST, cx + 160, cy + 106, 264, BUTTON);
        put(FILMS, cx + 215, cy + 194, 188, 48);
        put(CLOSE, cx + 300, cy - 189, BUTTON, BUTTON);
        break;
      default:
        put(PRIMARY, cx + 142, cy + 160, 256, 56);
        put(SECONDARY, cx - 142, cy + 160, 256, 56);
    }
  }
}
