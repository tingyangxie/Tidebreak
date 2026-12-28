package io.tidebreak;

import static io.tidebreak.Battle.clamp;
import static io.tidebreak.Opening.*;
import static io.tidebreak.Renderer.*;
import static io.tidebreak.Ui.*;
import static java.lang.Math.*;

/** Composites hand-drawn portrait shots and an independent live sea without moving the UI. */
final class Cinema {
  final Renderer r;
  final Game g;
  final Opening o;
  final FirstLight first;
  final Logbook chart;
  final Stormfront storm;
  final Gale gale;
  final ShowcaseCamera showcase;
  Surface s;
  double w, h, cx, cy;
  boolean calm;

  Cinema(Renderer renderer) {
    r = renderer;
    g = r.game;
    o = g.opening;
    first = new FirstLight(this);
    chart = new Logbook(this);
    storm = new Stormfront(this);
    gale = new Gale(this);
    showcase = new ShowcaseCamera(this);
  }

  static double ease(double t, double start, double end) {
    double v = clamp((t - start) / (end - start), 0, 1);
    return v * v * (3 - 2 * v);
  }

  static double mix(double a, double b, double v) {
    return a + (b - a) * v;
  }

  static int tint(int rgb, double opacity) {
    return ((int) (255 * clamp(opacity, 0, 1)) << 24) | (rgb & 0xffffff);
  }

  void dimensions(double width, double height) {
    s = r.s;
    w = width;
    h = height;
    cx = w / 2;
    cy = h / 2;
    calm = g.calm;
  }

  void poster(int style, double x, double y, double width, double height) {
    double scale = height / 540;
    dimensions(width / scale, 540);
    s.push(x, y, 0);
    s.clip(0, 0, width, height);
    s.scale(scale);
    double t = style == o.style && !calm ? g.clock : 0;
    if (style == DAWN) first.poster(t);
    else if (style == LOG) chart.poster(t);
    else if (style == STORM) storm.poster(t);
    else if (style == SHOWCASE) showcase.poster(t);
    else gale.poster(t);
    s.alpha(1);
    s.pop();
  }

  void skip() {
    boolean fade = o.feature() && !g.calm && g.focus != Layout.Action.SKIP;
    double opacity = fade ? 1 - ease(o.time, o.controlsUntil, o.controlsUntil + .61) : 1;
    if (o.feature() && o.returnsHome())
      opacity *= 1 - ease(o.time, LENGTH[o.style] - 3.83, LENGTH[o.style] - 2.98);
    if (opacity <= .001) return;
    s.opacity(opacity);
    Layout.Slot skip = g.layout.get(Layout.Action.SKIP);
    boolean on = r.ui.lit(skip.id);
    double x = skip.x, y = skip.y;
    r.ui.slab(x, y, 118, 44, 8, on ? MID : 0xbc031323);
    r.label(g.t(Words.SKIP), x - 12, y - 1, BODY, on ? SUN : ICE);
    r.arrow(x + 33, y, 0, on ? GOLD : DIM);
    r.arrow(x + 42, y, 0, on ? GOLD : DIM);
    s.opacity(1);
  }

  void content() {
    dimensions(r.w, r.h);
    double t = o.time;
    if (o.style == DAWN) first.draw(t);
    else if (o.style == LOG) chart.draw(t);
    else if (o.style == STORM) storm.draw(t);
    else if (o.style == SHOWCASE) showcase.draw(t);
    else gale.draw(t);
    s.alpha(1);
    double bars = min(h * .098, max(22, (h - w / 2.08) / 2));
    if (o.style == SHOWCASE) bars *= showcase.bars(t);
    if (o.style == GALE) bars *= 1 - ease(t, 30.3, 33.2);
    r.box(0, 0, w, bars, 0xff020912);
    r.box(0, h - bars, w, bars, 0xff020912);
    double fade = 1 - ease(t, 0, .51) * ease(t, LENGTH[o.style], LENGTH[o.style] - .61);
    if (o.feature() && o.returnsHome()) fade = 1 - ease(t, 0, .68);
    if (fade > 0) r.box(0, 0, w, h, tint(0x020912, fade));
  }

  void glow(double x, double y, double radius, double f) {
    if (f <= 0) return;
    s.alpha(min(1, f));
    s.image(8, 0, 0, 96, 96, x - radius, y - radius, radius * 2, radius * 2);
    s.alpha(1);
  }

  void star(double x, double y, double power, int color) {
    if (power <= .001) return;
    r.dot(x, y, 14 * power, tint(color, .17 * power));
    r.dot(x, y, 6 * power, tint(color, .36 * power));
    for (int i = 0; i < 2; i++) {
      double radius = (i == 0 ? 54 : 24) * power;
      r.box(x - radius, y - 1, 2 * radius, 2, tint(color, power * (i == 0 ? .42 : .87)));
      r.box(x - 1, y - radius * .53, 2, 1.06 * radius, tint(color, power * (i == 0 ? .26 : .8)));
    }
    r.dot(x, y, 4 * power, tint(0xfffee6, power));
  }

  void roller(double time, double top, double scale, boolean dark) {
    int k = (int) floor(time * 10) % 12;
    double len = 384 * scale, travel = (time * scale * 24) % len;
    for (double x = -len + travel; x < w; x += len) {
      s.image(
          Surface.SEALIGHT,
          (k % 3) * 384,
          64 + (k / 3) * 80 + (dark ? 320 : 0),
          384,
          80,
          x,
          top,
          len + .5,
          80 * scale);
    }
    double end = top + 79 * scale;
    if (end < h) r.box(0, end, w, h - end, dark ? 0xff06112c : 0xff073050);
  }

  void mist(double t, double y, double height, double opacity) {
    s.alpha(opacity);
    for (double x = -w + (t * 34) % w; x < w; x += w)
      s.image(Surface.SEALIGHT, 0, 704, 1152, 40, x, y, w + .4, height);
    s.alpha(1);
  }

  void bird(double t, double x, double y, double a, double size) {
    int k = (int) floor(t * 10) % 12;
    s.push(x, y, a);
    s.image(Surface.SEALIGHT, k * 96, 0, 96, 56, -48 * size, -28 * size, 96 * size, 56 * size);
    s.pop();
  }

  void live(double x, double y, double zoom, double angle) {
    if (o.voyage == null) return;
    s.push(cx, cy, calm ? 0 : angle);
    s.scale(calm ? 1.51 : zoom);
    s.push(-cx, -cy, 0);
    r.scene(o.voyage, false, true, x, y);
    s.pop();
    s.pop();
  }

  void letter(double t, double at, double x, double y, double width, Words line, int ink) {
    double visible = ease(t, at, at + .71);
    if (visible <= 0) return;
    double size = width * (calm ? 1 : 1.053 - .053 * ease(t, at, at + 1.47));
    double cut = size * visible;
    s.push(x, y, 0);
    s.clip(-size / 2, -size * .16, cut, size * .30);
    r.logo(0, 0, size);
    s.pop();
    double l = ease(t, at + .46, at + 1.03);
    if (g.english) r.label(g.t(line), x, y + size * .147, 20, tint(ink, l));
    else r.callsign(x, y + size * .165, 180, 1, l);
    if (!calm) star(x - size * .5 + cut, y - size * .04, .96 * sin(visible * PI), 0xffec96);
  }

  void veil(int color, double amount) {
    if (amount > .001) r.box(0, 0, w, h, tint(color, amount));
  }

  void edges(double opacity) {
    s.shade(0, 0, w, h * .33, tint(0x03142c, opacity), 0x0003142c, true);
    s.shade(0, h * .67, w, h * .33, 0x0003142c, tint(0x03142c, opacity), true);
  }
}
