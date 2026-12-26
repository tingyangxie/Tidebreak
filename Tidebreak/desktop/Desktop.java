package io.tidebreak;

import static java.lang.Math.*;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Properties;
import javax.imageio.ImageIO;
import javax.sound.sampled.*;
import javax.swing.*;

public final class Desktop extends JPanel implements Surface {
  final BufferedImage[] art = new BufferedImage[5];
  final Clip[] clips = new Clip[8];
  final Game game;
  final Renderer renderer;
  final boolean[] pressed = new boolean[512];
  Graphics2D g;
  double scale = 1;
  long last;

  static int px(double v) {
    return (int) round(v);
  }

  Desktop() throws Exception {
    String[] names = {"fleet", "ocean0", "ocean1", "ocean2", "coast"};
    for (int i = 0; i < 5; i++)
      art[i] = ImageIO.read(getClass().getResource("/" + names[i] + ".png"));
    for (int i = 0; i < 8; i++) {
      try (AudioInputStream in =
          AudioSystem.getAudioInputStream(getClass().getResource("/fx" + i + ".wav"))) {
        Clip c = AudioSystem.getClip();
        c.open(in);
        clips[i] = c;
      } catch (Exception ignored) {
        break;
      }
    }
    game =
        new Game(
            new Save(),
            i -> {
              Clip c = clips[i];
              if (c != null) {
                c.stop();
                c.setFramePosition(0);
                c.start();
              }
            });
    renderer = new Renderer(game);
    MouseAdapter mouse =
        new MouseAdapter() {
          public void mousePressed(MouseEvent e) {
            game.down(0, e.getX() / scale, e.getY() / scale);
          }

          public void mouseReleased(MouseEvent e) {
            game.up(0);
          }

          public void mouseDragged(MouseEvent e) {
            game.move(0, e.getX() / scale, e.getY() / scale);
          }
        };
    addMouseListener(mouse);
    addMouseMotionListener(mouse);
    addKeyListener(
        new KeyAdapter() {
          public void keyPressed(KeyEvent e) {
            key(e.getKeyCode(), true);
          }

          public void keyReleased(KeyEvent e) {
            key(e.getKeyCode(), false);
          }
        });
    addFocusListener(
        new FocusAdapter() {
          public void focusLost(FocusEvent e) {
            java.util.Arrays.fill(pressed, false);
            game.pause();
          }
        });
    setFocusable(true);
    setPreferredSize(new Dimension(1152, 648));
    new Timer(16, e -> repaint()).start();
  }

  static final class Save implements Game.Store {
    final Properties data = new Properties();
    final File save = new File("captain.properties");

    Save() {
      if (save.isFile())
        try (InputStream in = new FileInputStream(save)) {
          data.load(in);
        } catch (IOException ignored) {
        }
    }

    public int read(String key, int fallback) {
      return Integer.parseInt(data.getProperty(key, "" + fallback));
    }

    public void write(String key, int value) {
      data.setProperty(key, "" + value);
      try (OutputStream out = new FileOutputStream(save)) {
        data.store(out, "Tidebreak progress");
      } catch (IOException ignored) {
      }
    }
  }

  void key(int k, boolean down) {
    if (k < 0 || k >= pressed.length || pressed[k] == down) return;
    pressed[k] = down;
    if (k == KeyEvent.VK_ESCAPE && down) {
      game.back();
      return;
    }
    int bit =
        switch (k) {
          case KeyEvent.VK_A, KeyEvent.VK_LEFT -> 1;
          case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> 2;
          case KeyEvent.VK_W, KeyEvent.VK_UP -> 4;
          case KeyEvent.VK_S, KeyEvent.VK_DOWN -> 8;
          case KeyEvent.VK_SPACE -> 16;
          case KeyEvent.VK_SHIFT -> 32;
          default -> 0;
        };
    if (bit != 0) game.key(bit, down);
  }

  protected void paintComponent(Graphics graphics) {
    super.paintComponent(graphics);
    long now = System.nanoTime();
    if (last != 0) game.tick((now - last) / 1e9);
    last = now;
    g = (Graphics2D) graphics.create();
    scale = min(getWidth() / 864., getHeight() / 540.);
    game.w = px(getWidth() / scale);
    game.h = px(getHeight() / scale);
    g.scale(scale, scale);
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    renderer.draw(this);
    g.dispose();
  }

  public void box(double x, double y, double w, double h, int color) {
    g.setColor(new Color(color, true));
    g.fill(new Rectangle2D.Double(x, y, w, h));
  }

  public void circle(double x, double y, double r, double stroke, int color) {
    g.setColor(new Color(color, true));
    Ellipse2D shape = new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
    if (stroke > 0) {
      g.setStroke(new BasicStroke((float) stroke));
      g.draw(shape);
    } else g.fill(shape);
  }

  public void line(double x, double y, double u, double v, double d, int color) {
    g.setColor(new Color(color, true));
    g.setStroke(new BasicStroke((float) d));
    g.draw(new Line2D.Double(x, y, u, v));
  }

  public void text(String text, double x, double y, double z, int color, boolean bold) {
    g.setColor(new Color(color, true));
    g.setFont(new Font("Dialog", bold ? Font.BOLD : Font.PLAIN, px(z)));
    FontMetrics m = g.getFontMetrics();
    g.drawString(
        text, px(x - m.stringWidth(text) / 2.), px(y + (m.getAscent() - m.getDescent()) * .5));
  }

  public void image(int i, int sx, int sy, int sw, int sh, double x, double y, double w, double h) {
    g.drawImage(art[i], px(x), px(y), px(x + w), px(y + h), sx, sy, sx + sw, sy + sh, null);
  }

  public void shade(double x, double y, double w, double h, int from, int to, boolean vertical) {
    g.setPaint(
        new GradientPaint(
            px(x),
            px(y),
            new Color(from, true),
            px(x + (vertical ? 0 : w)),
            px(y + (vertical ? h : 0)),
            new Color(to, true)));
    g.fill(new Rectangle2D.Double(x, y, w, h));
  }

  public static void main(String[] args) {
    SwingUtilities.invokeLater(
        () -> {
          try {
            JFrame f =
                new JFrame("Tidebreak    |    WASD / 方向键 掌舵     空格 开炮     Shift 冲刺     Esc 暂停或返回");
            Desktop panel = new Desktop();
            f.setContentPane(panel);
            f.pack();
            f.setMinimumSize(new Dimension(864, 540));
            f.setLocationRelativeTo(null);
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setVisible(true);
            panel.requestFocusInWindow();
          } catch (Exception e) {
            throw new IllegalStateException(e);
          }
        });
  }
}
