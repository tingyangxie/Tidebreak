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
  final int[] stars = new int[Mission.CAMPAIGN_SIZE], best = new int[Mission.CAMPAIGN_SIZE];
  Page page = Page.HOME, backPage = Page.HOME;
  Battle battle;
  int w = 960, h = 540, chapter, unlocked, lesson, stick = -1, trigger = -1;
  boolean sound, autoStart, desktop, calm;
  int dives, previousLayout;
  static final int NIGHT = Mission.SALVAGE.ordinal();
  static final int LESSONS = 4, NIGHT_LESSON = LESSONS;

  // The optional unscored voyage is kept independent from campaign progression.
  boolean night() {
    return chapter == NIGHT;
  }

  double boostX() {
    return desktop ? 73 : night() ? w - 100 : w - 243;
  }

  double aimX, aimY, mouseX, mouseY, enteredAt, stickStart, lastTap = -1;
  boolean movedStick;
  double centerTime = -1;
  static final int MOUSE = 99;
  int keys;
  double dx, dy, clock, accumulator, finishDelay;

  Game(Store store, Battle.Audio audio) {
    this.store = store;
    this.audio = audio;
    sound = store.read("sound", 1) == 1;
    calm = store.read("v4-calm", 0) == 1;
    // Keep access to visited seas on upgrade. A longer rescue course needs its own records.
    unlocked = 0;
    dives = store.read("v4-dives", 0);
    for (int i = 0; i < stars.length; i++) {
      stars[i] = store.read("v4-stars" + i, 0);
      best[i] = store.read("v4-best" + i, 0);
      if (stars[i] > 0 || store.read("v3-stars" + i, 0) > 0)
        unlocked = min(stars.length - 1, i + 1);
    }
  }

  final Battle.Audio events =
      new Battle.Audio() {
        public void play(int id) {
          Game.this.play(id);
        }

        public void at(int id, double dx, double dy) {
          if (sound) audio.at(id, dx, dy);
        }
      };

  void play(int id) {
    if (sound) audio.play(id);
  }

  void resetInput() {
    keys = 0;
    dx = dy = aimX = aimY = 0;
    lastTap = -1;
    trigger = stick = -1;
    centerTime = -1;
    if (battle != null) battle.cancelAim();
  }

  void show(Page next) {
    resetInput();
    page = next;
    enteredAt = clock;
    audio.scene(this);
    accumulator = 0;
  }

  void guide(boolean start) {
    autoStart = start;
    backPage = page;
    lesson = page == Page.PAUSED && night() ? NIGHT_LESSON : 0;
    show(Page.GUIDE);
  }

  void start(int index) {
    chapter = index;
    battle = new Battle(index, events);
    if (night()) {
      battle.dive.avoidRepeat(previousLayout, battle.dispersion);
      previousLayout = battle.dive.layout;
    }
    mouseX = w * .5 + 200;
    mouseY = h * .5;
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
        show(night() ? Page.HOME : Page.CHART);
        break;
      default:
        show(Page.HOME);
    }
  }

  void tick(double seconds) {
    seconds = min(.1, max(0, seconds));
    clock += seconds;
    audio.scene(this);
    if (page != Page.PLAY) return;
    if (battle.ended) {
      battle.fade(seconds);
      finishDelay += seconds;
      if (finishDelay >= .76)
        show(
            battle.player.hp <= 0
                ? Page.LOST
                : chapter == stars.length - 1 ? Page.COMPLETE : Page.WON);
      return;
    }
    accumulator += seconds;
    while (accumulator >= Battle.STEP && !battle.ended) {
      if (centerTime >= 0) {
        centerTime += Battle.STEP;
        if (centerTime >= .1) battle.cancelAim();
      }
      if (desktop && trigger == MOUSE) pointer(mouseX, mouseY);
      if (!desktop && trigger != -1 && battle.aiming && centerTime < 0) {
        // Limit abrupt thumb reversals to a third of a second. Fine corrections track directly.
        double goal = atan2(aimY, aimX);
        battle.aim(Battle.turn(battle.direction, goal, 3 * PI * Battle.STEP));
      }
      battle.step(dx, dy);
      accumulator -= Battle.STEP;
      if (battle.ended && battle.player.hp > 0) {
        if (night()) {
          store.write("v4-dives", ++dives);
          return;
        }
        int t = (int) ceil(battle.time);
        stars[chapter] = max(battle.stars(), stars[chapter]);
        if (best[chapter] == 0 || best[chapter] > t) best[chapter] = t;
        store.write("v4-stars" + chapter, stars[chapter]);
        store.write("v4-best" + chapter, best[chapter]);
        unlocked = max(unlocked, min(stars.length - 1, chapter + 1));
      }
    }
  }

  boolean hit(double x, double y, double cx, double cy, double width, double height) {
    return abs(x - cx) <= width * .5 && abs(y - cy) <= height * .5;
  }

  void down(int id, double x, double y) {
    double cx = w * .5, cy = h * .5;
    if ((page == Page.HOME || page == Page.PAUSED) && hit(x, y, w - 51, 43, 80, 70)) {
      sound = !sound;
      store.write("sound", sound ? 1 : 0);
      audio.scene(this);
      play(Battle.CLICK);
      return;
    }
    if ((page == Page.HOME || page == Page.PAUSED) && hit(x, y, w - 165, 43, 136, 56)) {
      calm = !calm;
      store.write("v4-calm", calm ? 1 : 0);
      play(Battle.CLICK);
      return;
    }
    if (page == Page.PLAY) {
      if (battle.ended) return;
      if (hit(x, y, w - 50, 42, 84, 76)) {
        pause();
        play(Battle.CLICK);
      } else if (hypot(x - boostX(), y - (h - 72)) <= 46) battle.boost();
      else if (desktop) {
        if (!night() && trigger == -1) {
          trigger = MOUSE;
          pointer(x, y);
        }
      } else if (!night() && hypot(x - (w - 110), y - (h - 105)) <= 108 && trigger == -1) {
        trigger = id;
        move(id, x, y);
      } else if (x < cx && stick == -1) {
        stick = id;
        stickStart = clock;
        movedStick = false;
        move(id, x, y);
      }
      return;
    }
    Page old = page;
    switch (page) {
      case HOME:
        if (hit(x, y, w * .27, cy + 46, 320, 60)) {
          if (store.read("learnedV4", 0) == 0) guide(true);
          else show(Page.CHART);
        } else if (hit(x, y, w * .27 - 84, cy + 118, 152, 54)) {
          guide(true);
          lesson = NIGHT_LESSON;
        } else if (hit(x, y, w * .27 + 84, cy + 118, 152, 54)) guide(false);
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
          if (lesson == 0 || lesson == NIGHT_LESSON) back();
          else lesson--;
          play(Battle.CLICK);
        } else if (hit(x, y, cx + 216, cy + 149, 180, 54)) {
          if (lesson == NIGHT_LESSON) {
            if (autoStart) start(NIGHT);
            else back();
          } else if (lesson + 1 < LESSONS) {
            lesson++;
            play(Battle.CLICK);
          } else {
            store.write("learnedV4", 1);
            if (autoStart && unlocked > 0) show(Page.CHART);
            else if (autoStart) start(0);
            else back();
          }
        }
        break;
      case PAUSED:
        if (hit(x, y, cx, cy - 40, 258, 52)) show(Page.PLAY);
        else if (hit(x, y, cx, cy + 24, 258, 52)) guide(false);
        else if (hit(x, y, cx, cy + 88, 258, 52)) start(chapter);
        else if (hit(x, y, cx, cy + 152, 258, 52)) show(night() ? Page.HOME : Page.CHART);
        break;
      case LOST:
      case WON:
      case COMPLETE:
        if (hit(x, y, cx - 126, cy + 142, 222, 54)) show(night() ? Page.HOME : Page.CHART);
        else if (hit(x, y, cx + 126, cy + 142, 222, 54)) {
          if (page == Page.COMPLETE) show(Page.HOME);
          else start(page == Page.LOST || night() ? chapter : chapter + 1);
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
    if ((bit == 16 || bit == 32) && down) battle.boost();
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

  void pointer(double x, double y) {
    mouseX = x;
    mouseY = y;
    if (trigger != MOUSE || page != Page.PLAY) return;
    aimVector(
        x - w * .5 + battle.camera.x - battle.player.x,
        y - h * .5 + battle.camera.y - battle.player.y);
  }

  void aimVector(double a, double b) {
    double length = hypot(a, b);
    // Hysteresis prevents finger jitter from repeatedly cancelling focus.
    if (length < (battle.aiming ? 10 : 16)) {
      aimX = aimY = 0;
      // Passing across the hub during a fast reversal should not lose an entire charge.
      if (centerTime < 0) centerTime = 0;
      return;
    }
    centerTime = -1;
    aimX = a / max(59, length);
    aimY = b / max(59, length);
    double target = atan2(b, a);
    if (desktop || !battle.aiming || abs(Battle.wrap(target - battle.direction)) < .07)
      battle.aim(target);
  }

  void cancelShot() {
    trigger = -1;
    centerTime = -1;
    aimX = aimY = 0;
    if (battle != null) battle.cancelAim();
  }

  void move(int id, double x, double y) {
    if (id == trigger) {
      if (desktop) pointer(x, y);
      else aimVector(x - (w - 110), y - (h - 105));
    }
    if (id != stick) return;
    double a = x - 110, b = y - (h - 105), len = hypot(a, b);
    if (len > 20) movedStick = true;
    double power = Battle.clamp((len - 8) / 50, 0, 1);
    dx = power * a / max(1, len);
    dy = power * b / max(1, len);
  }

  void up(int id) {
    if (id == stick) {
      if (clock - stickStart < .22 && !movedStick) {
        if (clock - lastTap < .32) {
          battle.boost();
          lastTap = -1;
        } else lastTap = clock;
      } else lastTap = -1;
      stick = -1;
      keyDirection();
    }
    if (id == trigger) {
      if (centerTime < 0) battle.release();
      cancelShot();
    }
  }
}
