package io.tidebreak;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Bundle;
import android.view.*;
import java.io.IOException;
import java.io.InputStream;

public final class MainActivity extends Activity {
  private Board board;

  @Override
  public void onCreate(Bundle saved) {
    super.onCreate(saved);
    board = new Board();
    setContentView(board);
  }

  @Override
  protected void onResume() {
    super.onResume();
    board.mixer.foreground(true);
    board.running = true;
    board.last = 0;
    board.invalidate();
  }

  @Override
  protected void onPause() {
    board.running = false;
    board.game.pause();
    board.mixer.foreground(false);
    super.onPause();
  }

  @Override
  protected void onDestroy() {
    board.mixer.close();
    super.onDestroy();
  }

  @Override
  public void onWindowFocusChanged(boolean focus) {
    super.onWindowFocusChanged(focus);
    if (focus) {
      getWindow()
          .getDecorView()
          .setSystemUiVisibility(
              View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                  | View.SYSTEM_UI_FLAG_FULLSCREEN
                  | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                  | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                  | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                  | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    } else if (board != null) board.game.pause();
  }

  @Override
  public void onBackPressed() {
    if (board.game.page == Game.Page.HOME) super.onBackPressed();
    else board.game.back();
  }

  @Override
  public boolean dispatchKeyEvent(KeyEvent e) {
    if (e.getKeyCode() == KeyEvent.KEYCODE_ESCAPE) {
      if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) board.game.back();
      return true;
    }
    if (board.game.page != Game.Page.PLAY) {
      int key = e.getKeyCode();
      boolean accept =
          key == KeyEvent.KEYCODE_ENTER
              || key == KeyEvent.KEYCODE_SPACE
              || key == KeyEvent.KEYCODE_DPAD_CENTER;
      int x = key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : 0;
      int y = key == KeyEvent.KEYCODE_DPAD_UP ? -1 : key == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : 0;
      int tab = key == KeyEvent.KEYCODE_TAB ? (e.isShiftPressed() ? -1 : 1) : 0;
      if (accept || x != 0 || y != 0 || tab != 0) {
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
          board.game.menuKey(x, y, tab, accept);
        }
        return true;
      }
    }
    int bit =
        switch (e.getKeyCode()) {
          case KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> 1;
          case KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> 2;
          case KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> 4;
          case KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> 8;
          case KeyEvent.KEYCODE_SPACE -> 16;
          case KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> 32;
          default -> 0;
        };
    if (bit == 0 || board.game.page != Game.Page.PLAY) return super.dispatchKeyEvent(e);
    if (e.getRepeatCount() == 0) board.game.key(bit, e.getAction() == KeyEvent.ACTION_DOWN);
    return true;
  }

  // Only the audio worker writes the track. Drawing and multi-touch never wait for the device.
  static final class Speaker implements Soundscape.Device {
    AudioTrack track;

    public void open() {
      android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO);
      AudioFormat format =
          new AudioFormat.Builder()
              .setSampleRate(Soundscape.RATE)
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
              .build();
      int minimum =
          AudioTrack.getMinBufferSize(
              Soundscape.RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
      track =
          new AudioTrack.Builder()
              .setAudioAttributes(
                  new AudioAttributes.Builder()
                      .setUsage(AudioAttributes.USAGE_GAME)
                      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                      .build())
              .setAudioFormat(format)
              .setBufferSizeInBytes(Math.max(minimum, 4 * Soundscape.BLOCK * 4))
              .setTransferMode(AudioTrack.MODE_STREAM)
              .build();
      track.play();
    }

    public void write(short[] s) throws IOException {
      int i = 0;
      while (i < s.length) {
        int n = track.write(s, i, s.length - i, AudioTrack.WRITE_BLOCKING);
        if (n <= 0) throw new IOException("AudioTrack write failed " + n);
        i += n;
      }
    }

    public void close() {
      if (track != null) track.release();
    }
  }

  final class Board extends View implements Surface {
    final Typeface regular = Typeface.createFromAsset(getAssets(), "fonts/Medium.ttf");
    final Typeface strong = Typeface.createFromAsset(getAssets(), "fonts/Bold.ttf");
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint pixels = new Paint();
    final Rect source = new Rect();
    final RectF dest = new RectF();
    final Bitmap[] art = new Bitmap[IMAGES.length];
    final Soundscape mixer;
    final Game game;
    final Renderer renderer;
    Canvas canvas;
    boolean running;
    long last;
    float scale = 1;
    // Raw pixels. Controls, camera, finger input and device tests share this origin.
    final Rect safe = new Rect();

    Board() {
      super(MainActivity.this);
      setKeepScreenOn(true);
      // Preserve the square corners of the shared font without platform grid fitting.
      paint.setHinting(Paint.HINTING_OFF);
      paint.setSubpixelText(true);
      String[] names = IMAGES;
      try {
        for (int i = 0; i < names.length; i++) {
          try (InputStream in = getAssets().open(names[i] + ".png")) {
            art[i] = BitmapFactory.decodeStream(in);
          }
        }
        mixer = new Soundscape(name -> getAssets().open(name), System.nanoTime());
      } catch (IOException e) {
        throw new IllegalStateException(e);
      }
      SharedPreferences prefs = getSharedPreferences("captain", MODE_PRIVATE);
      game =
          new Game(
              new Game.Store() {
                public int read(String k, int fallback) {
                  return prefs.getInt(k, fallback);
                }

                public void write(String k, int v) {
                  prefs.edit().putInt(k, v).apply();
                }
              },
              mixer);
      mixer.touch =
          id ->
              performHapticFeedback(
                  id == Battle.READY
                      ? HapticFeedbackConstants.CLOCK_TICK
                      : HapticFeedbackConstants.LONG_PRESS);
      game.opening.boot();
      mixer.scene(game);
      mixer.start(new Speaker());
      renderer = new Renderer(game);
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
      if (android.os.Build.VERSION.SDK_INT >= 28) {
        DisplayCutout cut = insets.getDisplayCutout();
        int left = cut == null ? 0 : cut.getSafeInsetLeft(),
            top = cut == null ? 0 : cut.getSafeInsetTop();
        int right = cut == null ? 0 : cut.getSafeInsetRight(),
            bottom = cut == null ? 0 : cut.getSafeInsetBottom();
        if (safe.left != left || safe.right != right || safe.top != top || safe.bottom != bottom) {
          safe.set(left, top, right, bottom);
          if (last != 0) game.pause();
          last = 0;
          invalidate();
        }
      }
      return super.onApplyWindowInsets(insets);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
      super.onSizeChanged(width, height, oldWidth, oldHeight);
      // The canvas recomputes its logical dimensions every draw. Discard stale touches
      // after a window change, but keep the active mission, timers, HP and collected items.
      if (oldWidth > 0 && oldHeight > 0) {
        game.pause();
        last = 0;
      }
    }

    @Override
    protected void onDraw(Canvas c) {
      long now = System.nanoTime();
      int width = getWidth() - safe.left - safe.right,
          height = getHeight() - safe.top - safe.bottom;
      scale = Math.min(width / 864f, height / 540f);
      if (scale <= 0) return;
      game.w = Math.round(width / scale);
      game.h = Math.round(height / scale);
      if (running && last != 0) game.tick((now - last) / 1e9);
      last = now;
      canvas = c;
      c.save();
      renderer.insets(safe.left / scale, safe.top / scale, safe.right / scale, safe.bottom / scale);
      if (width != getWidth() || height != getHeight()) {
        c.drawColor(Ui.INK_BLUE);
        c.translate(safe.left, safe.top);
        if (game.page != Game.Page.INTRO && game.page != Game.Page.HOME)
          c.clipRect(0, 0, width, height);
      }
      c.scale(scale, scale);
      renderer.draw(this);
      c.restore();
      canvas = null;
      if (running) postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
      int i = e.getActionIndex(), id = e.getPointerId(i);
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
        case MotionEvent.ACTION_POINTER_DOWN:
          if (e.getX(i) >= safe.left
              && e.getX(i) < getWidth() - safe.right
              && e.getY(i) >= safe.top
              && e.getY(i) < getHeight() - safe.bottom) {
            game.down(id, (e.getX(i) - safe.left) / scale, (e.getY(i) - safe.top) / scale);
          }
          break;
        case MotionEvent.ACTION_MOVE:
          for (int j = 0; j < e.getPointerCount(); j++)
            game.move(
                e.getPointerId(j), (e.getX(j) - safe.left) / scale, (e.getY(j) - safe.top) / scale);
          break;
        case MotionEvent.ACTION_UP:
          game.move(id, (e.getX(i) - safe.left) / scale, (e.getY(i) - safe.top) / scale);
          game.up(id);
          performClick();
          break;
        case MotionEvent.ACTION_POINTER_UP:
          game.move(id, (e.getX(i) - safe.left) / scale, (e.getY(i) - safe.top) / scale);
          game.up(id);
          break;
        case MotionEvent.ACTION_CANCEL:
          game.resetInput();
          break;
      }
      return true;
    }

    @Override
    public boolean performClick() {
      super.performClick();
      return true;
    }

    int alpha = 255;
    private float layer = 1;

    public void mirror() {
      canvas.scale(-1, 1);
    }

    public void opacity(double amount) {
      layer = (float) amount;
    }

    private int fade(int color) {
      return layer == 1 ? color : color & 0xffffff | (int) ((color >>> 24) * layer) << 24;
    }

    public void alpha(double f) {
      alpha = (int) (255 * f);
    }

    public void push(double x, double y, double a) {
      canvas.save();
      canvas.translate((float) x, (float) y);
      canvas.rotate((float) Math.toDegrees(a));
    }

    public void scale(double factor) {
      canvas.scale((float) factor, (float) factor);
    }

    public void clip(double x, double y, double width, double height) {
      canvas.clipRect((float) x, (float) y, (float) (x + width), (float) (y + height));
    }

    public void pop() {
      canvas.restore();
    }

    public void sector(double x, double y, double r, double a, double half, int color) {
      dest.set((float) (x - r), (float) (y - r), (float) (x + r), (float) (y + r));
      paint.setColor(fade(color));
      canvas.drawArc(
          dest, (float) Math.toDegrees(a - half), (float) Math.toDegrees(2 * half), true, paint);
    }

    public void box(double x, double y, double w, double h, int color) {
      pixels.setColor(fade(color));
      canvas.drawRect((float) x, (float) y, (float) (x + w), (float) (y + h), pixels);
    }

    public void line(double x, double y, double x2, double y2, double d, int color) {
      paint.setColor(fade(color));
      paint.setStrokeWidth((float) d);
      canvas.drawLine((float) x, (float) y, (float) x2, (float) y2, paint);
    }

    public void circle(double x, double y, double r, double d, int color) {
      paint.setColor(fade(color));
      paint.setStyle(d > 0 ? Paint.Style.STROKE : Paint.Style.FILL);
      paint.setStrokeWidth((float) d);
      canvas.drawCircle((float) x, (float) y, (float) r, paint);
      paint.setStyle(Paint.Style.FILL);
    }

    public double measure(String text, double size, boolean bold) {
      paint.setTextSize((float) size);
      paint.setTypeface(bold ? strong : regular);
      return paint.measureText(text);
    }

    public void text(String str, double x, double y, double z, int color, boolean bold) {
      paint.setColor(fade(color));
      paint.setTypeface(bold ? strong : regular);
      paint.setTextSize((float) z);
      paint.setTextAlign(Paint.Align.CENTER);
      canvas.drawText(str, (float) x, (float) y - (paint.ascent() + paint.descent()) * .5f, paint);
    }

    public void image(
        int i, int sx, int sy, int sw, int sh, double x, double y, double w, double h) {
      source.set(sx, sy, sx + sw, sy + sh);
      dest.set((float) x, (float) y, (float) (x + w), (float) (y + h));
      pixels.setColor(Color.WHITE);
      pixels.setAlpha((int) (alpha * layer));
      pixels.setFilterBitmap(false);
      canvas.drawBitmap(art[i], source, dest, pixels);
    }

    public void shade(double x, double y, double w, double h, int from, int to, boolean vertical) {
      paint.setColor(fade(Color.WHITE));
      paint.setShader(
          new LinearGradient(
              (float) x,
              (float) y,
              (float) (x + (vertical ? 0 : w)),
              (float) (y + (vertical ? h : 0)),
              from,
              to,
              Shader.TileMode.CLAMP));
      canvas.drawRect((float) x, (float) y, (float) (x + w), (float) (y + h), paint);
      paint.setShader(null);
    }
  }
}
