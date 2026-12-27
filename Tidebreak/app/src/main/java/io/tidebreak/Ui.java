package io.tidebreak;

import static io.tidebreak.Layout.*;
import static io.tidebreak.Renderer.*;
import static java.lang.Math.*;

/** Shared brass frames, type scale and input states. All dimensions are in logical pixels. */
final class Ui {
  static final int INK_BLUE = 0xff061728,
      CARD = 0xff0b2639,
      MID = 0xff12374b,
      WELL = 0xff081e30,
      RAIL = 0xff436778,
      RULE = 0xff285062,
      BRASS = 0xffcb964c,
      SUN = 0xffffc85e,
      CREAM = 0xffffefd1,
      DIM = 0xffafc9cd,
      MINT = 0xff72ebd6,
      COPPER = 0xff8e552f;
  static final int META = 16, BODY = 18, ACTION = 20, SUB = 24, TITLE = 32, DISPLAY = 40;
  static final int LINE = 2, CUT = 8, LIP = 4, SHADE = 4;
  static final int MEDAL = 0,
      WHEEL = 1,
      GEAR = 2,
      GLOBE = 3,
      BOOK = 4,
      LANTERN = 5,
      FILM = 6,
      CLOCK = 7,
      SHIELD = 8,
      ANCHOR = 9,
      LOCK = 10,
      FLAG = 11,
      CHECK = 12,
      ON = 13,
      OFF = 14,
      COMPASS = 15,
      ARROW = 16,
      RETRY = 17,
      SHIP = 18,
      TARGET = 19,
      PAUSE = 20,
      CLOSE = 21,
      PLAY = 22,
      WAVES = 23;
  final Renderer r;
  final Game g;
  final Layout map;
  private final java.util.HashMap<String, Integer> breaks = new java.util.HashMap<>();

  Ui(Renderer r) {
    this.r = r;
    g = r.game;
    map = g.layout;
  }

  String t(Words key) {
    return g.t(key);
  }

  static String time(int v) {
    return (v / 60) + ":" + (v % 60 < 10 ? "0" : "") + (v % 60);
  }

  static String no(int i) {
    return "0" + (i + 1);
  }

  void glyph(int k, double x, double y, double size, int bank) {
    if (k < 0) return;
    r.s.image(
        Surface.SIGILS,
        k % 8 * 32,
        k / 8 * 32 + 96 * bank,
        32,
        32,
        round(x - size / 2),
        round(y - size / 2),
        size,
        size);
  }

  void glyph(int k, double x, double y, double size) {
    glyph(k, x, y, size, 0);
  }

  void slab(double x, double y, double w, double h, double cut, int color) {
    r.s.slab(x, y, w, h, cut, color);
  }

  void frame(double x, double y, double w, double h, int color, int border) {
    slab(x, y + SHADE, w + 4, h + 4, CUT, 0x99101a29);
    slab(x, y, w + 2 * LINE, h + 2 * LINE, CUT, INK_BLUE);
    slab(x, y, w, h, CUT, border);
    slab(x, y, w - LINE * 2, h - LINE * 2, CUT, color);
    r.box(x - w / 2 + CUT, y - h / 2 + LINE, w - 2 * CUT, LINE, 0x2276dded);
  }

  void window(double x, double y, double w, double h) {
    frame(x, y, w, h, CARD, RAIL);
    for (int j = -1; j <= 1; j += 2) {
      r.box(x + j * (w * .5 - 24) - 14, y - h * .5, 28, 2, BRASS);
      r.box(x + j * (w * .5 - 24) - 14, y + h * .5 - 2, 28, 2, BRASS);
      for (int k = -1; k <= 1; k += 2) {
        double u = x + j * (w * .5 - 10), v = y + k * (h * .5 - 10);
        r.box(u - 2, v - 2, 4, 4, BRASS);
        r.box(u - 2, v - 2, 2, 2, CREAM);
      }
    }
  }

  void seam(double x, double y, double length) {
    r.box(x - length / 2, y - 1, length, 2, RULE);
  }

  void ornament(double x, double y, double length) {
    for (int side : new int[] {-1, 1}) {
      double u = x + side * 12, v = x + side * length / 2;
      r.line(u, y, v, y, 1.5, BRASS);
      r.box(v - 1.5, y - 1.5, 3, 3, GOLD);
    }
    r.diamond(x, y, 5, GOLD);
  }

  void dim() {
    r.box(0, 0, r.w, r.h, 0xa6031221);
  }

  boolean lit(Action id) {
    return g.hover == id || g.focus == id;
  }

  boolean down(Action id) {
    return g.pressed == id && g.hover == id;
  }

  double width(String text, int size, boolean bold) {
    return r.s.measure(text, size, bold);
  }

  int fit(String str, int size, boolean bold, double max) {
    if (width(str, size, bold) <= max) return size;
    return max(14, (int) floor(size * max / width(str, size, bold)));
  }

  void txt(String text, double x, double y, int size, int color, boolean bold, double max) {
    r.s.text(text, x, y, fit(text, size, bold, max), color, bold);
  }

  void left(String text, double x, double y, int size, int color, boolean bold, double max) {
    int n = fit(text, size, bold, max);
    r.s.text(text, x + width(text, n, bold) * .5, y, n, color, bold);
  }

  void right(String text, double x, double y, int size, int color, boolean bold, double max) {
    int n = fit(text, size, bold, max);
    r.s.text(text, x - width(text, n, bold) * .5, y, n, color, bold);
  }

  // The guide uses actual glyph metrics. Avoid dangling punctuation on the second line.
  void paragraph(String text, double x, double y, double length) {
    int size = BODY;
    if (width(text, size, false) <= length) {
      left(text, x, y, size, ICE, false, length);
      return;
    }
    // Guide copy and its logical column width are constant across window sizes.
    Integer wrap = breaks.get(text);
    if (wrap == null) {
      wrap = splitLine(text, size, length);
      breaks.put(text, wrap);
    }
    left(text.substring(0, wrap).trim(), x, y - 12, size, ICE, false, length);
    left(text.substring(wrap).trim(), x, y + 12, size, ICE, false, length);
  }

  private int splitLine(String text, int size, double length) {
    // Prefer a sentence break and keep the two lines close in length.
    int split = 1;
    double best = Double.MAX_VALUE;
    for (int j = 1; j < text.length(); j++) {
      if (g.english ? text.charAt(j) != ' ' : "，。？！、：）".indexOf(text.charAt(j)) >= 0) continue;
      double first = width(text.substring(0, j), size, false);
      if (first > length) break;
      double second = width(text.substring(j).trim(), size, false);
      if (second > length) continue;
      double score = abs(first - second);
      if (".?!。？！".indexOf(text.charAt(j - 1)) >= 0) score -= length / 2;
      if (score < best) {
        split = j;
        best = score;
      }
    }
    return split;
  }

  void button(Action id, Words text, int ico, boolean primary) {
    button(id, t(text), ico, primary);
  }

  void button(Action id, String text, int ico, boolean primary) {
    Slot s = map.get(id);
    double w = s.w, h = s.h - LIP, x = s.x, y = s.y - LIP / 2;
    boolean lit = lit(id) && s.enabled, press = down(id);
    int fill = primary ? lit ? 0xffffdc8c : SUN : lit ? 0xff1c5161 : MID;
    int rim = primary ? 0xffffecb8 : lit ? MINT : RAIL;
    int lip = primary ? COPPER : 0xff071c2d;
    int fg = primary ? INK_BLUE : ICE;
    if (!s.enabled) {
      fill = WELL;
      lip = INK_BLUE;
      rim = RULE;
      fg = DIM;
    }
    if (press) y += LIP;
    if (lit) slab(x, y, w + 4 * LINE, h + 4 * LINE, CUT + LINE, MINT);
    slab(x, y, w + 2 * LINE, h + 2 * LINE, CUT, INK_BLUE);
    slab(x, y, w, h, CUT, rim);
    slab(x, y, w - 2 * LINE, h - 2 * LINE, CUT, fill);
    if (!press) {
      r.box(x - w / 2 + CUT, y + h / 2 - LIP, w - CUT * 2, LIP, lip);
      r.box(
          x - w / 2 + CUT, y - h / 2 + LINE, w - CUT * 2, LINE, primary ? 0xffffe9a6 : 0x20a6e7e3);
    }
    double gap = ico >= 0 ? 28 + Layout.GRID : 0;
    if (text == null || text.isEmpty()) {
      glyph(ico, x, y, 28, primary ? 1 : 0);
      return;
    }
    int n = fit(text, primary ? 22 : w < 144 ? BODY : ACTION, true, w - Layout.PAD - gap);
    double len = width(text, n, true);
    if (ico >= 0) glyph(ico, x - (len + gap) / 2 + 14, y, 28, !s.enabled ? 2 : primary ? 1 : 0);
    r.label(text, x + gap / 2, y - 1, n, fg);
    if (primary && w > 300) {
      r.arrow(x + w / 2 - 24, y, 0, INK_BLUE);
      r.arrow(x + w / 2 - 34, y, 0, INK_BLUE);
    }
  }

  void toggle(Action id, Words label, boolean on) {
    Slot a = map.get(id);
    boolean lit = lit(id);
    double x = a.x, y = a.y;
    slab(x, y, a.w, a.h, CUT, lit ? MINT : RULE);
    slab(x, y, a.w - 4, a.h - 4, CUT, lit ? MID : WELL);
    left(t(label), a.left() + 12, y, BODY, a.enabled ? ICE : DIM, true, a.w - 108);
    double u = x + a.w / 2 - 42;
    slab(u, y, 60, 30, 6, on ? MINT : RAIL);
    slab(u + (on ? 14 : -14), y, 22, 22, 4, on ? INK_BLUE : ICE);
    r.label(t(on ? Words.ON : Words.OFF), u + (on ? -12 : 12), y - 1, 14, on ? INK_BLUE : ICE);
  }
}
