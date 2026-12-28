package io.tidebreak;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.*;
import javax.imageio.ImageIO;

/**
 * Export only. Renders the same timeline and assets as the game without a skip button, sound card
 * or save.
 */
public final class FilmReel {
  static final Game.Store EMPTY =
      new Game.Store() {
        public int read(String key, int fallback) {
          return fallback;
        }

        public void write(String key, int value) {
          throw new AssertionError("Unexpected save during film");
        }
      };

  public static void main(String[] args) throws Exception {
    int index = Integer.parseInt(args[0]);
    int w = Integer.parseInt(args[1]), h = Integer.parseInt(args[2]);
    int stride = Integer.parseInt(args[3]);
    boolean stills = stride != 0;
    int fps = args.length > 7 ? Integer.parseInt(args[7]) : 30;
    if (fps != 30 && fps != 60) throw new IllegalArgumentException("Use 30 or 60 fps");
    int steps = Opening.FPS / fps;
    boolean feature = Opening.feature(index);
    int duration = Opening.LENGTH[index] + (feature ? 2 : 0);
    if (!java.awt.GraphicsEnvironment.isHeadless())
      throw new IllegalArgumentException("Use headless mode");
    Desktop d = new Desktop(EMPTY, 35894 + index);
    d.setSize(w, h);
    Game g = d.game;
    g.english = args.length >= 6 && args[5].equals("en");
    g.calm = args.length >= 7 && args[6].equals("calm");
    g.opening.style = index;
    g.opening.start(false);
    BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_3BYTE_BGR);
    Graphics2D canvas = image.createGraphics();
    byte[] bgr = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
    short[] pcm = new short[Soundscape.BLOCK * 2];
    byte[] bytes = new byte[pcm.length * 2];
    int blocks = 0;
    try (OutputStream audio =
        stills
            ? OutputStream.nullOutputStream()
            : new BufferedOutputStream(new FileOutputStream(args[4] + ".pcm"))) {
      for (int k = 0; k < duration * fps; k++) {
        if (!stills || k % stride == stride / 2) {
          d.bind(canvas);
          d.renderer.draw(d, true);
          d.g.dispose();
          if (stills)
            ImageIO.write(image, "png", new File(args[4] + String.format("%04d", k) + ".png"));
          else System.out.write(bgr);
        }
        for (int frame = 0; frame < steps; frame++) {
          g.tick(Battle.STEP);
          int target = (k * steps + frame + 1) * Soundscape.RATE / (Soundscape.BLOCK * Opening.FPS);
          while (blocks < target) {
            d.mixer.render(pcm);
            for (int i = 0; i < pcm.length; i++) {
              bytes[i * 2] = (byte) pcm[i];
              bytes[i * 2 + 1] = (byte) (pcm[i] >> 8);
            }
            audio.write(bytes);
            blocks++;
          }
        }
      }
    }
    canvas.dispose();
    System.out.flush();
    if (g.page != (feature ? Game.Page.HOME : Game.Page.GALLERY))
      throw new AssertionError("Did not end on time");
  }
}
