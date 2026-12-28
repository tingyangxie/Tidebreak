package io.tidebreak;

import java.awt.event.*;
import java.awt.image.BufferedImage;
import javax.swing.SwingUtilities;

public final class DesktopInput {
  static void pointer(Desktop panel, int action, int x, int y, int button) {
    panel.dispatchEvent(
        new MouseEvent(panel, action, System.currentTimeMillis(), 0, x, y, 1, false, button));
  }

  static void key(Desktop panel, int code, boolean down) {
    KeyEvent event =
        new KeyEvent(
            panel,
            down ? KeyEvent.KEY_PRESSED : KeyEvent.KEY_RELEASED,
            System.currentTimeMillis(),
            0,
            code,
            KeyEvent.CHAR_UNDEFINED);
    for (KeyListener listener : panel.getKeyListeners()) {
      if (down) listener.keyPressed(event);
      else listener.keyReleased(event);
    }
  }

  static BufferedImage draw(Desktop panel, int w, int h) {
    panel.setSize(w, h);
    BufferedImage pixels = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
    java.awt.Graphics2D canvas = pixels.createGraphics();
    panel.last = 0;
    try {
      panel.paint(canvas);
    } finally {
      canvas.dispose();
    }
    return pixels;
  }

  // A render has no authority to advance the camera. Simulated travel does.
  static void stableCamera(Desktop panel) {
    Game g = panel.game;
    for (int[] bounds : new int[][] {{864, 648}, {960, 540}, {1170, 540}}) {
      int w = bounds[0], h = bounds[1];
      for (int level = 0; level < Mission.ALL.length; level++) {
        g.start(level);
        for (int i = 0; i < 16; i++) g.tick(.1);
        BufferedImage first = draw(panel, w, h);
        g.battle.player.x = 130;
        g.battle.player.y = -45;
        BufferedImage second = draw(panel, w, h);
        for (int y = 80; y < 190; y += 3)
          for (int x = 12; x < 130; x += 3)
            if (first.getRGB(x, y) != second.getRGB(x, y))
              throw new AssertionError("Moving horizon " + level);
        int changed = 0;
        for (int y = h / 2 - 44; y < h / 2 + 28; y++)
          for (int x = w / 2 - 28; x < w / 2 + 28; x++)
            if (first.getRGB(x, y) != second.getRGB(x, y)) changed++;
        if (changed < 275) throw new AssertionError("Unresponsive ship " + level);
        for (int i = 0; i < 210; i++) g.battle.camera.step(g.battle.player);
        BufferedImage panned = draw(panel, w, h);
        int shifted = 0;
        for (int y = 80; y < 190; y += 3)
          for (int x = 12; x < 130; x += 3)
            if (second.getRGB(x, y) != panned.getRGB(x, y)) shifted++;
        if (shifted < 700 || Math.abs(g.battle.camera.x - 71) > .01)
          throw new AssertionError("No tracking " + level);
        double anchor = g.battle.camera.x;
        g.battle.aim(.2);
        g.battle.player.motion.height = 22;
        draw(panel, w, h);
        if (g.battle.camera.x != anchor)
          throw new AssertionError("Aiming or heave moved the horizon");
        g.pause();
        draw(panel, w, h);
        g.guide(false);
        draw(panel, w, h);
      }
    }
    System.out.println("Four scenes verified at 4:3, 16:9 and 19.5:9 with damped camera tracking.");
  }

  // Freeze the water and rigging at the boundary. Even a one-frame tint or a changed crop
  // should fail, including when only the artwork extends under a cutout.
  static void landfall(Desktop d) {
    Game g = d.game;
    int checked = 0;
    for (int[] shape :
        new int[][] {{864, 648, 0, 0}, {960, 540, 0, 0}, {1102, 540, 68, 0}, {1120, 540, 0, 82}}) {
      for (boolean english : new boolean[] {true, false}) {
        int w = shape[0], h = shape[1];
        d.renderer.insets(shape[2], 0, shape[3], 0);
        g.english = english;
        g.calm = false;
        g.opening.from = Game.Page.HOME;
        for (int style : new int[] {Opening.GALE, Opening.SHOWCASE}) {
          g.opening.style = style;
          g.opening.start(false);
          for (int i = 1; i < Opening.LENGTH[style] * Opening.FPS; i++) g.tick(Battle.STEP);
          BufferedImage last = draw(d, w, h);
          g.opening.advance(Battle.STEP);
          if (g.page != Game.Page.HOME) throw new AssertionError("Menu is not active");
          BufferedImage live = draw(d, w, h);
          for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
              if (last.getRGB(x, y) != live.getRGB(x, y))
                throw new AssertionError(
                    "Handoff changed at " + x + "," + y + " for " + w + "x" + h);
              checked++;
            }
          for (int i = 0; i < 7; i++) g.tick(.1);
          BufferedImage after = draw(d, w, h);
          g.layout.arrange();
          Layout.Slot sail = g.layout.get(Layout.Action.SAIL);
          int bx = (int) sail.x, by = (int) sail.y;
          int changes = 0;
          for (int x = bx - 135; x <= bx + 135; x++) {
            if (live.getRGB(x, by + 15) != after.getRGB(x, by + 15)) changes++;
          }
          if (changes < 220) throw new AssertionError("No live controls");
          pointer(d, MouseEvent.MOUSE_PRESSED, bx, by, MouseEvent.BUTTON1);
          pointer(d, MouseEvent.MOUSE_RELEASED, bx, by, MouseEvent.BUTTON1);
          if (g.page != Game.Page.CHART && g.page != Game.Page.GUIDE)
            throw new AssertionError("Start was not clickable after the credits");
          g.show(Game.Page.HOME);
        }
      }
    }
    d.renderer.insets(0, 0, 0, 0);
    // Exercise Swing's translated thumbnail clips, which a text-only layout check cannot see.
    g.show(Game.Page.GALLERY);
    for (int j = 0; j < 10; j++) g.tick(.04);
    BufferedImage gallery = draw(d, 864, 540);
    for (Layout.Action id : Layout.FILM_OPTIONS) {
      Layout.Slot card = g.layout.get(id);
      int count = 0;
      int row = (int) card.y + (card.h > 100 ? 72 : -14);
      int col = (int) card.x + (card.h > 100 ? 0 : 56);
      for (int y = row - 16; y < row + 16; y++) {
        for (int x = col - 77; x < col + 77; x++) {
          if ((gallery.getRGB(x, y) >> 16 & 255) > 176) count++;
        }
      }
      if (count < 84) throw new AssertionError("Cropped film card " + id);
    }
    System.out.println(
        checked + " identical pixels over 16 landings, all live buttons and film cards visible.");
  }

  static void run() throws Exception {
    Game.Store memory =
        new Game.Store() {
          final java.util.Map<String, Integer> values = new java.util.HashMap<>();

          public int read(String name, int fallback) {
            return values.getOrDefault(name, fallback);
          }

          public void write(String name, int value) {
            values.put(name, value);
          }
        };
    Desktop panel = new Desktop(memory, 3788);
    panel.setSize(1440, 810);
    Game game = panel.game;
    game.sound = false;
    draw(panel, 1440, 810);
    key(panel, KeyEvent.VK_TAB, true);
    key(panel, KeyEvent.VK_TAB, false);
    if (game.focus != Layout.Action.SAIL) throw new AssertionError("Initial keyboard selection");
    key(panel, KeyEvent.VK_DOWN, true);
    key(panel, KeyEvent.VK_DOWN, false);
    if (game.focus != Layout.Action.NIGHT) throw new AssertionError("Directional focus");
    key(panel, KeyEvent.VK_ENTER, true);
    key(panel, KeyEvent.VK_ENTER, false);
    if (game.lesson != Game.NIGHT_LESSON || game.page != Game.Page.GUIDE)
      throw new AssertionError("Keyboard activation");
    key(panel, KeyEvent.VK_ESCAPE, true);
    key(panel, KeyEvent.VK_ESCAPE, false);
    if (game.page != Game.Page.HOME) throw new AssertionError("Back from guide");
    pointer(panel, MouseEvent.MOUSE_PRESSED, 1308, 72, MouseEvent.BUTTON1);
    pointer(panel, MouseEvent.MOUSE_RELEASED, 1200, 350, MouseEvent.BUTTON1);
    if (game.page != Game.Page.HOME) throw new AssertionError("Release elsewhere");
    pointer(panel, MouseEvent.MOUSE_PRESSED, 1308, 72, MouseEvent.BUTTON1);
    pointer(panel, MouseEvent.MOUSE_RELEASED, 1308, 72, MouseEvent.BUTTON1);
    if (game.page != Game.Page.SETTINGS) throw new AssertionError("Scaled pointer");
    draw(panel, 1440, 810);
    pointer(panel, MouseEvent.MOUSE_PRESSED, 489, 393, MouseEvent.BUTTON1);
    pointer(panel, MouseEvent.MOUSE_DRAGGED, 405, 393, MouseEvent.NOBUTTON);
    if (game.fxVolume != 1 || memory.read("effectsVolume", -1) != -1)
      throw new AssertionError("Slider preview");
    pointer(panel, MouseEvent.MOUSE_RELEASED, 573, 393, MouseEvent.BUTTON1);
    if (game.fxVolume != 5 || memory.read("effectsVolume", -1) != 5)
      throw new AssertionError("Slider commit");
    key(panel, KeyEvent.VK_ESCAPE, true);
    key(panel, KeyEvent.VK_ESCAPE, false);
    game.start(0);
    draw(panel, 1440, 810);
    key(panel, KeyEvent.VK_UP, true);
    pointer(panel, MouseEvent.MOUSE_PRESSED, 1060, 405, MouseEvent.BUTTON1);
    for (int i = 0; i < 22; i++) game.tick(.1);
    if (game.battle.focus != Battle.FOCUS_TIME
        || game.battle.player.y >= -40
        || game.battle.salvos != 0) throw new AssertionError("Hold and steer");
    pointer(panel, MouseEvent.MOUSE_DRAGGED, 720, 102, MouseEvent.NOBUTTON);
    pointer(panel, MouseEvent.MOUSE_RELEASED, 720, 102, MouseEvent.BUTTON1);
    if (game.battle.salvos != 1 || game.battle.shots.get(0).vy >= -350)
      throw new AssertionError("Release");
    key(panel, KeyEvent.VK_UP, false);
    key(panel, KeyEvent.VK_SPACE, true);
    key(panel, KeyEvent.VK_SPACE, false);
    if (game.battle.dash <= 0) throw new AssertionError("Boost");
    for (int i = 0; i < 10; i++) game.tick(.1);
    pointer(panel, MouseEvent.MOUSE_PRESSED, 980, 420, MouseEvent.BUTTON1);
    pointer(panel, MouseEvent.MOUSE_PRESSED, 980, 420, MouseEvent.BUTTON3);
    pointer(panel, MouseEvent.MOUSE_RELEASED, 980, 420, MouseEvent.BUTTON1);
    if (game.battle.aiming || game.battle.salvos != 1) throw new AssertionError("Right click");
    pointer(panel, MouseEvent.MOUSE_PRESSED, 960, 420, MouseEvent.BUTTON1);
    for (FocusListener listener : panel.getFocusListeners())
      listener.focusLost(new FocusEvent(panel, FocusEvent.FOCUS_LOST));
    if (game.page != Game.Page.PAUSED || game.battle.aiming) throw new AssertionError("Focus loss");
    System.out.println("Swing input and focus checks passed.");
    stableCamera(panel);
    landfall(panel);
    new VisualCheck(panel).run();
  }

  public static void main(String[] args) {
    try {
      SwingUtilities.invokeAndWait(
          () -> {
            try {
              run();
            } catch (Exception e) {
              throw new RuntimeException(e);
            }
          });
    } catch (Throwable t) {
      t.printStackTrace();
      System.exit(1);
    }
    System.exit(0);
  }
}
