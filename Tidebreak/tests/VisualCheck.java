package io.tidebreak;

import static java.lang.Math.*;

import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashSet;

/** Runs the real renderer, measuring the embedded fonts independently of the host UI. */
final class VisualCheck implements Surface {
  final Desktop fonts;
  final Game g;
  final Renderer renderer;
  final FontRenderContext context = new FontRenderContext(null, true, true);
  final ArrayList<Rectangle2D> boxes = new ArrayList<>();
  final ArrayList<String> labels = new ArrayList<>();
  int pages = 0, strings = 0, depth = 0;

  VisualCheck(Desktop d) {
    fonts = d;
    g = d.game;
    renderer = d.renderer;
  }

  public double measure(String text, double size, boolean bold) {
    return fonts.font(size, bold).getStringBounds(text, context).getWidth();
  }

  void verify(boolean ok, String what) {
    if (!ok) throw new AssertionError(g.page + " " + g.w + "x" + g.h + " " + what);
  }

  public void text(String text, double x, double y, double size, int color, boolean bold) {
    verify(!text.isBlank() && size >= 14, "Small or empty label " + text);
    verify(fonts.font(size, bold).canDisplayUpTo(text) < 0, "Missing glyph " + text);
    strings++;
    double w = measure(text, size, bold);
    verify(
        Double.isFinite(x + y + w)
            && x >= w / 2 - 1
            && x <= g.w - w / 2 + 1
            && y >= size / 2
            && y <= g.h - size / 2,
        "Clipped " + text);
    Rectangle2D box = new Rectangle2D.Double(x - w * .5, y - size * .51, w, size * 1.02);
    for (int i = 0; i < boxes.size(); i++)
      verify(!box.intersects(boxes.get(i)), "Overlapping " + text + " and " + labels.get(i));
    boxes.add(box);
    labels.add(text);
  }

  public void alpha(double f) {
    verify(f >= 0 && f <= 1, "Opacity");
  }

  public void push(double x, double y, double angle) {
    depth++;
  }

  public void pop() {
    verify(--depth >= 0, "Unbalanced pop");
  }

  public void line(double x, double y, double u, double v, double d, int c) {}

  public void circle(double x, double y, double r, double d, int c) {}

  public void sector(double x, double y, double r, double a, double h, int c) {}

  public void box(double x, double y, double w, double h, int c) {}

  public void shade(double x, double y, double w, double h, int a, int b, boolean v) {}

  public void image(int id, int x, int y, int w, int h, double u, double v, double a, double b) {
    verify(
        x >= 0
            && y >= 0
            && w > 0
            && h > 0
            && x + w <= fonts.art[id].getWidth()
            && y + h <= fonts.art[id].getHeight(),
        "Sprite extent " + IMAGES[id]);
  }

  void page(Game.Page page) {
    g.page = page;
    labels.clear();
    boxes.clear();
    pages++;
    renderer.draw(this);
    verify(depth == 0, "Unbalanced transforms");
    Layout l = g.layout;
    int n = 0;
    for (int i = 0; i < l.count; i++) {
      Layout.Slot a = l.item(i);
      verify(
          a.left() >= 0 && a.top() >= 0 && a.left() + a.w <= g.w && a.top() + a.h <= g.h,
          "Control extent " + a.id);
      if (!a.enabled) continue;
      verify(a.w >= 48 && a.h >= 48 && l.hit(a.x, a.y) == a.id, "Unreachable " + a.id);
      n++;
      for (int j = i + 1; j < l.count; j++) {
        Layout.Slot b = l.item(j);
        verify(
            abs(b.x - a.x) * 2 >= a.w + b.w || abs(b.y - a.y) * 2 >= a.h + b.h,
            "Overlapping " + a.id + " and " + b.id);
      }
    }
    HashSet<Layout.Action> seen = new HashSet<>();
    Layout.Action current = null;
    for (int i = 0; i < n; i++) {
      current = l.advance(current, 1);
      verify(current != null && seen.add(current), "Incomplete Tab traversal");
    }
  }

  void run() {
    for (Words word : Words.values())
      for (String copy : new String[] {word.en, word.zh})
        for (boolean bold : new boolean[] {true, false})
          verify(fonts.font(18, bold).canDisplayUpTo(copy) < 0, "Missing codepoint " + copy);
    for (int[] size : new int[][] {{864, 540}, {864, 648}, {960, 540}, {1170, 540}, {1260, 540}}) {
      g.w = size[0];
      g.h = size[1];
      for (int mask = 0; mask < 4; mask++) {
        g.desktop = mask >= 2;
        g.english = (mask & 1) != 0;
        g.calm = mask == 1;
        g.contrast = mask == 2;
        g.tips = true;
        g.unlocked = 1;
        g.stars[0] = 3;
        g.best[0] = 15;
        page(Game.Page.HOME);
        page(Game.Page.SETTINGS);
        for (int i = 0; i < 3; i++) {
          g.region = i;
          page(Game.Page.CHART);
        }
        for (int i = 0; i <= Game.NIGHT_LESSON; i++) {
          g.lesson = i;
          g.autoStart = true;
          page(Game.Page.GUIDE);
        }
        for (int i = 0; i < Mission.ALL.length; i++) {
          g.start(i);
          g.battle = new Battle(i, g.events, new java.util.Random(231));
          page(Game.Page.PLAY);
          if (!g.night()) {
            g.battle.aim(1);
            g.battle.waveNotice = 1;
            page(Game.Page.PLAY);
            g.battle.time = 601;
            g.battle.player.cd = .95;
            page(Game.Page.PLAY);
          }
          page(Game.Page.PAUSED);
          page(i == 2 ? Game.Page.COMPLETE : Game.Page.WON);
          if (!g.night()) page(Game.Page.LOST);
        }
      }
    }
    System.out.println("Checked " + pages + " bilingual layouts and " + strings + " labels.");
  }
}
