package io.tidebreak;

import static java.lang.Math.*;

/** Shared menu state machine and pointer capture. All coordinates use logical pixels. */
final class Game {
  interface Store {
    int read(String key, int fallback);

    void write(String key, int value);
  }

  enum Page {
    HOME,
    CHART,
    GUIDE,
    PLAY,
    PAUSED,
    WON,
    LOST,
    COMPLETE
  }

  final Store store;
  Battle.Audio audio;
  final int[] stars = new int[3], best = new int[3];
  Page page = Page.HOME, backPage = Page.HOME;
  Battle battle;
  int w = 960, h = 540, chapter, unlocked, lesson, stick = -1, trigger = -1;
  boolean sound, autoStart, fireKey;
  int keys;
  double dx, dy, clock, accumulator, finishDelay, tapBuffer;

  Game(Store store, Battle.Audio audio) {
    this.store = store;
    this.audio = audio;
    sound = store.read("sound", 1) == 1;
    unlocked = 0;
    for (int i = 0; i < 3; i++) {
      stars[i] = store.read("stars" + i, 0);
      best[i] = store.read("best" + i, 0);
      if (stars[i] > 0) unlocked = min(2, i + 1);
    }
  }

  void play(int id) {
    if (sound) audio.play(id);
  }

  void resetInput() {
    keys = 0;
    dx = dy = tapBuffer = 0;
    trigger = stick = -1;
    fireKey = false;
  }

  void show(Page next) {
    resetInput();
    page = next;
    accumulator = 0;
  }

  void guide(boolean start) {
    autoStart = start;
    backPage = page;
    lesson = 0;
    show(Page.GUIDE);
  }

  void start(int index) {
    chapter = index;
    battle = new Battle(index, this::play);
    finishDelay = 0;
    show(Page.PLAY);
  }

  void pause() {
    resetInput();
    if (page == Page.PLAY && !battle.ended) show(Page.PAUSED);
  }

  void back() {
    switch (page) {
      case PLAY:
        pause();
        break;
      case PAUSED:
        show(Page.PLAY);
        break;
      case GUIDE:
        show(backPage);
        break;
      case LOST:
      case WON:
      case COMPLETE:
        show(Page.CHART);
        break;
      default:
        show(Page.HOME);
    }
  }

  void tick(double seconds) {
    seconds = min(.1, max(0, seconds));
    clock += seconds;
    if (page != Page.PLAY) return;
    if (battle.ended) {
      battle.fade(seconds);
      finishDelay += seconds;
      if (finishDelay >= .58)
        show(battle.player.hp <= 0 ? Page.LOST : chapter == 2 ? Page.COMPLETE : Page.WON);
      return;
    }
    accumulator += seconds;
    while (accumulator >= Battle.STEP && !battle.ended) {
      battle.step(dx, dy, trigger != -1 || fireKey || tapBuffer > 0);
      tapBuffer = max(0, tapBuffer - Battle.STEP);
      accumulator -= Battle.STEP;
      if (battle.ended && battle.player.hp > 0) {
        int t = (int) ceil(battle.time);
        stars[chapter] = max(battle.stars(), stars[chapter]);
        if (best[chapter] == 0 || best[chapter] > t) best[chapter] = t;
        store.write("stars" + chapter, stars[chapter]);
        store.write("best" + chapter, best[chapter]);
        unlocked = max(unlocked, min(2, chapter + 1));
      }
    }
  }

  boolean hit(double x, double y, double cx, double cy, double width, double height) {
    return abs(x - cx) <= width * .5 && abs(y - cy) <= height * .5;
  }

  void down(int id, double x, double y) {
    double cx = w * .5, cy = h * .5;
    if (page == Page.PLAY) {
      if (battle.ended) return;
      if (hit(x, y, w - 50, 42, 84, 76)) {
        pause();
        play(Battle.CLICK);
      } else if (hypot(x - (w - 98), y - (h - 99)) <= 78 && trigger == -1) {
        trigger = id;
        tapBuffer = .16;
      } else if (hypot(x - (w - 224), y - (h - 77)) <= 55) battle.boost();
      else if (x < cx && stick == -1) {
        stick = id;
        move(id, x, y);
      }
      return;
    }
    Page old = page;
    switch (page) {
      case HOME:
        if (hit(x, y, w - 51, 43, 80, 70)) {
          sound = !sound;
          store.write("sound", sound ? 1 : 0);
          play(Battle.CLICK);
        } else if (hit(x, y, w * .27, cy + 46, 282, 60)) {
          if (store.read("learned", 0) == 0) guide(true);
          else show(Page.CHART);
        } else if (hit(x, y, w * .27, cy + 118, 282, 54)) guide(false);
        break;
      case CHART:
        if (hit(x, y, 64, 45, 100, 62)) back();
        else if (hit(x, y, w - 74, 45, 124, 62)) guide(false);
        else
          for (int i = 0; i <= unlocked; i++)
            if (hit(x, y, cx + (i - 1) * 258, cy + 17, 234, 300)) start(i);
        break;
      case GUIDE:
        if (hit(x, y, cx + 324, cy - 174, 66, 62)) back();
        else if (hit(x, y, cx - 220, cy + 149, 166, 54)) {
          if (lesson == 0) back();
          else lesson--;
          play(Battle.CLICK);
        } else if (hit(x, y, cx + 216, cy + 149, 180, 54)) {
          if (lesson < 2) {
            lesson++;
            play(Battle.CLICK);
          } else {
            store.write("learned", 1);
            if (autoStart) start(0);
            else back();
          }
        }
        break;
      case PAUSED:
        if (hit(x, y, cx, cy - 40, 258, 52)) show(Page.PLAY);
        else if (hit(x, y, cx, cy + 24, 258, 52)) guide(false);
        else if (hit(x, y, cx, cy + 88, 258, 52)) start(chapter);
        else if (hit(x, y, cx, cy + 152, 258, 52)) show(Page.CHART);
        break;
      case LOST:
      case WON:
      case COMPLETE:
        if (hit(x, y, cx - 126, cy + 142, 222, 54)) show(Page.CHART);
        else if (hit(x, y, cx + 126, cy + 142, 222, 54)) {
          if (page == Page.COMPLETE) show(Page.HOME);
          else start(page == Page.LOST ? chapter : chapter + 1);
        }
        break;
    }
    if (old != page) play(Battle.CLICK);
  }

  // Desktop and emulator share keyboard controls. Pointer input takes priority.
  void key(int bit, boolean down) {
    if (page != Page.PLAY) return;
    if (down) keys |= bit;
    else keys &= ~bit;
    if (bit == 16) {
      fireKey = down;
      if (down) tapBuffer = .16;
    }
    if (bit == 32 && down) battle.boost();
    if (stick == -1) keyDirection();
  }

  void keyDirection() {
    dx = ((keys & 2) != 0 ? 1 : 0) - ((keys & 1) != 0 ? 1 : 0);
    dy = ((keys & 8) != 0 ? 1 : 0) - ((keys & 4) != 0 ? 1 : 0);
    if (dx != 0 && dy != 0) {
      dx /= sqrt(2);
      dy /= sqrt(2);
    }
  }

  void move(int id, double x, double y) {
    if (id != stick) return;
    double a = x - 110, b = y - (h - 105), scale = max(58, hypot(a, b));
    dx = a / scale;
    dy = b / scale;
  }

  void up(int id) {
    if (id == stick) {
      stick = -1;
      keyDirection();
    }
    if (id == trigger) trigger = -1;
  }
}
