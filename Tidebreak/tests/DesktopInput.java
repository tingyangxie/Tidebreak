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

  static void run() throws Exception {
    Desktop panel = new Desktop();
    panel.setSize(1440, 810);
    Game game = panel.game;
    game.sound = false;
    game.start(0);
    BufferedImage image = new BufferedImage(1440, 810, BufferedImage.TYPE_INT_RGB);
    panel.paint(image.getGraphics());
    key(panel, KeyEvent.VK_UP, true);
    pointer(panel, MouseEvent.MOUSE_PRESSED, 1060, 405, MouseEvent.BUTTON1);
    for (int i = 0; i < 11; i++) game.tick(.1);
    if (game.battle.focus != Battle.FOCUS_TIME
        || game.battle.player.y >= -40
        || game.battle.salvos != 0) throw new AssertionError("Hold and steer");
    pointer(panel, MouseEvent.MOUSE_DRAGGED, 720, 210, MouseEvent.NOBUTTON);
    pointer(panel, MouseEvent.MOUSE_RELEASED, 720, 210, MouseEvent.BUTTON1);
    if (game.battle.salvos != 1 || game.battle.shots.get(0).vy >= -500)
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
