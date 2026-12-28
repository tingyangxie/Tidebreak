package io.tidebreak;

import static java.lang.Math.*;

import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.ArrayDeque;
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
  int pages, strings, shots;
  boolean hero, rival, callsign, captain, flagship, crown;
  double currentAlpha = 1, layer = 1;
  final ArrayDeque<AffineTransform> stack = new ArrayDeque<>();
  AffineTransform view = new AffineTransform();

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
    Rectangle2D box =
        view.createTransformedShape(
                new Rectangle2D.Double(x - w * .5, y - size * .51, w, size * 1.02))
            .getBounds2D();
    verify(
        Double.isFinite(box.getWidth() + box.getHeight())
            && box.getMinX() >= -1
            && box.getMaxX() <= g.w + 1
            && box.getMinY() >= -1
            && box.getMaxY() <= g.h + 1,
        "Clipped " + text + " at " + g.opening.frame + " " + box);
    for (int i = 0; i < boxes.size(); i++) {
      Rectangle2D other = boxes.get(i);
      // Damage is lettered twice, with a two-unit navy drop shadow in world coordinates.
      boolean shadow =
          size == 17
              && text.contains("−")
              && labels.get(i).equals(text)
              && abs(other.getX() - box.getX() - 2 * view.getScaleX()) < .01
              && abs(other.getY() - box.getY() - 2 * view.getScaleY()) < .01;
      verify(
          shadow || !box.intersects(other),
          "Overlapping " + text + " and " + labels.get(i) + " at " + g.opening.frame);
    }
    boxes.add(box);
    labels.add(text);
  }

  public void alpha(double f) {
    verify(f >= 0 && f <= 1, "Opacity");
    currentAlpha = f;
  }

  public void push(double x, double y, double angle) {
    verify(Double.isFinite(x + y + angle), "Invalid transform");
    stack.push(new AffineTransform(view));
    view.translate(x, y);
    view.rotate(angle);
  }

  public void mirror() {
    view.scale(-1, 1);
  }

  public void opacity(double amount) {
    verify(amount >= 0 && amount <= 1, "Layer opacity");
    layer = amount;
  }

  public void scale(double k) {
    verify(k > 0 && Double.isFinite(k), "Invalid scale");
    view.scale(k, k);
  }

  public void clip(double x, double y, double w, double h) {
    verify(w >= 0 && h >= 0, "Invalid clip");
  }

  public void pop() {
    verify(!stack.isEmpty(), "Unbalanced pop");
    view = stack.pop();
  }

  public void line(double x, double y, double u, double v, double d, int c) {}

  public void circle(double x, double y, double r, double d, int c) {}

  public void sector(double x, double y, double r, double a, double h, int c) {}

  public void box(double x, double y, double w, double h, int c) {}

  public void shade(double x, double y, double w, double h, int a, int b, boolean v) {}

  public void image(int id, int x, int y, int w, int h, double u, double v, double a, double b) {
    if (currentAlpha * layer > .05) {
      if (id == CLIPPER || id == GUNSHIPS && y < 384) hero = true;
      if (id == GUNSHIPS && y >= 384 || id == CROSSING && (y < 384 || x == 768)) rival = true;
      if (id == CALLSIGN) callsign = true;
      if (g.page == Game.Page.INTRO
          && g.opening.style == Opening.SHOWCASE
          && g.opening.voyage != null) {
        if (id == 0) {
          // The fleet atlas has 64 bearings per ship. Measure after the camera transform.
          double cx = view.getTranslateX(), cy = view.getTranslateY();
          boolean visible = cx > 36 && cx < g.w - 36 && cy > g.h * .15 && cy < g.h * .85;
          if (y < 768) captain |= visible;
          if (y >= 1536) flagship |= visible;
        }
        if (id == RELICS && x == 96 && y == 0) {
          Rectangle2D relic =
              view.createTransformedShape(new Rectangle2D.Double(u, v, a, b)).getBounds2D();
          double bars = min(g.h * .098, max(22, (g.h - g.w / 2.08) / 2));
          verify(
              relic.getMinY() >= bars && relic.getMaxY() <= g.h - bars,
              "Crown clipped by letterbox at " + g.opening.frame);
          crown = true;
        }
      }
    }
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
    if (page == Game.Page.INTRO) shots++;
    else pages++;
    hero = rival = callsign = captain = flagship = crown = false;
    renderer.draw(this);
    verify(currentAlpha == 1 && layer == 1, "Unrestored opacity");
    if (page == Game.Page.INTRO && g.opening.style == Opening.GALE) {
      double t = g.opening.time;
      if (t > 4.8 && t < 15.3) verify(hero, "Missing blue ship on departure");
      if ((t > 12.1 && t < 15.3) || (t > 22.3 && t < 24.8))
        verify(hero && rival, "Missing duel participant");
    }
    if (page == Game.Page.HOME
        || page == Game.Page.INTRO
            && g.opening.feature()
            && g.opening.time > Opening.LENGTH[g.opening.style] - 1) {
      verify(callsign != g.english, "Localized Chinese pixel title");
    }
    if (page == Game.Page.INTRO && g.opening.style == Opening.SHOWCASE) {
      double t = g.opening.time;
      if (g.opening.voyage != null) {
        if (t < 29.85) verify(captain, "Blue ship off screen at " + t);
        if (t > 16.6 && t < 21.1) verify(flagship, "Flagship off screen at " + t);
        if (t > 27.6 && t < 28.2) verify(crown, "No crown above the wreck");
        for (String label : labels)
          verify(label.equals(g.t(Words.SKIP)), "Unexpected film HUD " + label);
      }
      if (t > 12.1 && t < 15.3 || t > 22.3 && t < 24.8)
        verify(hero && rival, "Both flagships in frame");
    }
    verify(stack.isEmpty() && view.isIdentity(), "Unbalanced transforms");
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
    for (boolean bold : new boolean[] {true, false})
      for (char digit = '0'; digit <= '9'; digit++)
        verify(
            Math.abs(measure("" + digit, 20, bold) - measure("0", 20, bold)) < .01,
            "Drifting counter");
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
        page(Game.Page.GALLERY);
        // Sample every cut, including both localized titles and the letterboxed skip button.
        for (int style = 0; style < Opening.LENGTH.length; style++) {
          g.opening.style = style;
          g.opening.start(false);
          int frame = 0;
          while (g.page == Game.Page.INTRO && frame < Opening.LENGTH[style] * Opening.FPS + 1) {
            if (style == Opening.SHOWCASE && g.calm) g.opening.revealControls();
            if (frame % (style == Opening.SHOWCASE ? 4 : 17) == 0
                || frame + 1 == Opening.LENGTH[style] * Opening.FPS) page(Game.Page.INTRO);
            frame++;
            g.tick(Battle.STEP);
          }
          verify(
              g.page == (Opening.feature(style) ? Game.Page.HOME : Game.Page.GALLERY), "Film end");
        }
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
    System.out.println(
        "Checked "
            + pages
            + " bilingual layouts, "
            + shots
            + " cinema frames and "
            + strings
            + " labels.");
  }
}
