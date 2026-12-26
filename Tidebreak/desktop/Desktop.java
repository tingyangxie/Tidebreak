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
  final BufferedImage[] art = new BufferedImage[IMAGES.length];
  final Soundscape mixer;
  final Game game;
  final Renderer renderer;
  final boolean[] pressed = new boolean[512];
  Graphics2D g;
  double scale = 1;
  long last;

  static int px(double v) {
    return (int) round(v);
  }

  static final class Speaker implements Soundscape.Device {
    SourceDataLine line;
    final byte[] bytes = new byte[Soundscape.BLOCK * 4];

    public void open() throws LineUnavailableException {
      AudioFormat format = new AudioFormat(Soundscape.RATE, 16, 2, true, false);
      line = AudioSystem.getSourceDataLine(format);
      line.open(format, Soundscape.BLOCK * 4 * 5);
      line.start();
    }

    public void write(short[] s) {
      for (int i = 0; i < s.length; i++) {
        bytes[2 * i] = (byte) s[i];
        bytes[2 * i + 1] = (byte) (s[i] >> 8);
      }
      line.write(bytes, 0, bytes.length);
    }

    public void close() {
      if (line != null) line.close();
    }
  }

  Desktop() throws Exception {
    String[] names = IMAGES;
    for (int i = 0; i < art.length; i++)
      art[i] = ImageIO.read(getClass().getResource("/" + names[i] + ".png"));
    mixer = new Soundscape(name -> getClass().getResourceAsStream("/" + name), System.nanoTime());
    game = new Game(new Save(), mixer);
    mixer.scene(game);
    if (!GraphicsEnvironment.isHeadless()) mixer.start(new Speaker());
    game.desktop = true;
    renderer = new Renderer(game);
    MouseAdapter mouse =
        new MouseAdapter() {
          public void mousePressed(MouseEvent e) {
            if (SwingUtilities.isRightMouseButton(e)) {
              game.cancelShot();
              return;
            }
            if (SwingUtilities.isLeftMouseButton(e))
              game.down(Game.MOUSE, e.getX() / scale, e.getY() / scale);
          }

          public void mouseReleased(MouseEvent e) {
            if (SwingUtilities.isLeftMouseButton(e)) {
              game.pointer(e.getX() / scale, e.getY() / scale);
              game.up(Game.MOUSE);
            }
          }

          public void mouseDragged(MouseEvent e) {
            game.pointer(e.getX() / scale, e.getY() / scale);
          }

          public void mouseMoved(MouseEvent e) {
            game.pointer(e.getX() / scale, e.getY() / scale);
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
          public void focusGained(FocusEvent e) {
            mixer.foreground(true);
          }

          public void focusLost(FocusEvent e) {
            mixer.foreground(false);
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
    final File save = new File("captain-v4.properties");

    Save() {
      File prior = save.isFile() ? save : new File("captain-v3.properties");
      if (prior.isFile())
        try (InputStream in = new FileInputStream(prior)) {
          data.load(in);
        } catch (IOException ignored) {
        }
    }

    public int read(String key, int fallback) {
      try {
        return Integer.parseInt(data.getProperty(key, "" + fallback));
      } catch (NumberFormatException invalidRecord) {
        return fallback;
      }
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
    int cursor = game.page == Game.Page.PLAY ? Cursor.CROSSHAIR_CURSOR : Cursor.DEFAULT_CURSOR;
    if (getCursor().getType() != cursor) setCursor(Cursor.getPredefinedCursor(cursor));
    renderer.draw(this);
    g.dispose();
  }

  final java.util.ArrayDeque<AffineTransform> stack = new java.util.ArrayDeque<>();
  float opacity = 1;

  public void alpha(double f) {
    opacity = (float) f;
  }

  public void push(double x, double y, double a) {
    stack.push(g.getTransform());
    g.translate(x, y);
    g.rotate(a);
  }

  public void pop() {
    g.setTransform(stack.pop());
  }

  public void sector(double x, double y, double r, double a, double half, int color) {
    g.setColor(new Color(color, true));
    g.fill(
        new Arc2D.Double(
            x - r, y - r, 2 * r, 2 * r, -toDegrees(a + half), toDegrees(2 * half), Arc2D.PIE));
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
    if (opacity < 1) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
    g.drawImage(art[i], px(x), px(y), px(x + w), px(y + h), sx, sy, sx + sw, sy + sh, null);
    if (opacity < 1) g.setComposite(AlphaComposite.SrcOver);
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
                new JFrame(
                    "Tidebreak    |    WASD / 方向键 掌舵     左键蓄瞄，松开发射     右键取消     空格冲刺     Esc"
                        + " 暂停或返回");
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
