package io.tidebreak;

import org.teavm.jso.JSExport;
import org.teavm.jso.JSObject;

/**
 * Thin browser host. All input is sent to the original Game, and the same
 * Renderer draws every frame. No replay, forced win, or alternate physics.
 */
public final class Browser implements Surface, Game.Store, Battle.Audio {
  private static Browser host;
  private final Canvas canvas;
  private final Game game;
  private final Renderer renderer;

  // Keeping these as primitive arguments avoids wrapper objects per sprite.
  public interface Canvas extends JSObject {
    int read(String name, int fallback);
    void write(String name, int value);
    void setScene(String page, boolean enabled, int fx, int sea, int film,
                  double speed, double rain, boolean night, boolean en);
    void sample(int id, double x, double y);
    void foley(int id);
    void push(double x, double y, double radians);
    void pop();
    void scale(double factor);
    void mirror();
    void opacity(double value);
    void clip(double x, double y, double w, double h);
    void sector(double x, double y, double radius, double angle, double half, int color);
    void alpha(double value);
    void box(double x, double y, double w, double h, int color);
    void line(double x, double y, double x2, double y2, double width, int color);
    void circle(double x, double y, double radius, double stroke, int color);
    double measure(String text, double size, boolean bold);
    void text(String text, double x, double y, double size, int color, boolean bold);
    void image(int id, int sx, int sy, int sw, int sh, double x, double y, double w, double h);
    void shade(double x, double y, double w, double h, int from, int to, boolean vertical);
  }

  private Browser(Canvas canvas, boolean mouse, boolean en) {
    this.canvas = canvas;
    game = new Game(this, this);
    renderer = new Renderer(game);
    game.desktop = mouse;
    game.english = en;
    // Quick play starts a real first mission without editing the native save.
    game.start(0);
    game.enteredAt = -1; // The waiting first frame must already be fully visible.
  }

  public static void main(String[] args) {}

  @JSExport public static void tbLaunch(Canvas canvas, boolean mouse, boolean english) {
    host = new Browser(canvas, mouse, english);
  }

  @JSExport public static void tbLayout(int w, int h) {
    host.game.w = w;
    host.game.h = h;
  }

  @JSExport public static int tbFrame(double dt) {
    Game g = host.game;
    if (dt > 0) g.tick(dt);
    host.renderer.draw(host);
    return g.page == Game.Page.PLAY ? 2 : g.hover == null ? 0 : 1;
  }

  @JSExport public static void tbInput(int action, int pointer, double x, double y, boolean mouse) {
    Game g = host.game;
    if (action == 3) {
      g.resetInput();
      return;
    }
    if (g.desktop != mouse) {
      if (action != 0) return;
      g.resetInput();
      g.desktop = mouse;
    }
    int id = mouse ? Game.MOUSE : pointer;
    if (action == 0) g.down(id, x, y);
    if (action == 1 || action == 2) {
      if (mouse) g.pointer(x, y);
      else g.move(id, x, y);
    }
    if (action == 2) g.up(id);
  }

  @JSExport public static void tbKey(int bit, boolean pressed) {
    Game g = host.game;
    if (g.page != Game.Page.PLAY) return;
    if (!g.desktop && pressed) {
      g.resetInput();
      g.desktop = true;
    }
    g.key(bit, pressed);
  }

  @JSExport public static void tbMenu(int x, int y, int tab, boolean select) {
    host.game.menuKey(x, y, tab, select);
  }

  @JSExport public static void tbBack() { host.game.back(); }
  @JSExport public static void tbPause() { host.game.pause(); }
  @JSExport public static void tbCancel() { host.game.cancelShot(); }
  @JSExport public static void tbEnglish(boolean en) { host.game.english = en; }

  @JSExport public static void tbSound(boolean enabled) {
    Game g = host.game;
    g.sound = enabled;
    g.saveOption("sound", enabled);
    host.scene(g);
  }

  public int read(String key, int fallback) { return canvas.read(key, fallback); }
  public void write(String key, int value) { canvas.write(key, value); }
  public void play(int id) { canvas.sample(id, 0, 0); }
  public void at(int id, double x, double y) { canvas.sample(id, x, y); }
  public void foley(int id) { canvas.foley(id); }

  public void scene(Game g) {
    boolean active = g.page == Game.Page.PLAY && g.battle != null;
    int title = g.page == Game.Page.INTRO && g.opening.music
        ? (g.opening.feature() ? Opening.GALE : g.opening.style) : -1;
    canvas.setScene(g.page.name(), g.sound, g.fxVolume, g.seaVolume, title,
        active ? g.battle.player.travelSpeed() : 0, active ? g.battle.rainfall() : 0,
        active && g.night(), g.english);
  }

  public void push(double x, double y, double radians) {
    canvas.push(x, y, radians);
  }
  public void pop() {
    canvas.pop();
  }
  public void scale(double factor) {
    canvas.scale(factor);
  }
  public void mirror() {
    canvas.mirror();
  }
  public void opacity(double value) {
    canvas.opacity(value);
  }
  public void clip(double x, double y, double w, double h) {
    canvas.clip(x, y, w, h);
  }
  public void sector(double x, double y, double radius, double angle, double half, int color) {
    canvas.sector(x, y, radius, angle, half, color);
  }
  public void alpha(double value) {
    canvas.alpha(value);
  }
  public void box(double x, double y, double w, double h, int color) {
    canvas.box(x, y, w, h, color);
  }
  public void line(double x, double y, double x2, double y2, double width, int color) {
    canvas.line(x, y, x2, y2, width, color);
  }
  public void circle(double x, double y, double radius, double stroke, int color) {
    canvas.circle(x, y, radius, stroke, color);
  }
  public double measure(String text, double size, boolean bold) {
    return canvas.measure(text, size, bold);
  }
  public void text(String text, double x, double y, double size, int color, boolean bold) {
    canvas.text(text, x, y, size, color, bold);
  }
  public void image(int id, int sx, int sy, int sw, int sh, double x, double y, double w, double h) {
    canvas.image(id, sx, sy, sw, sh, x, y, w, h);
  }
  public void shade(double x, double y, double w, double h, int from, int to, boolean vertical) {
    canvas.shade(x, y, w, h, from, to, vertical);
  }
}
