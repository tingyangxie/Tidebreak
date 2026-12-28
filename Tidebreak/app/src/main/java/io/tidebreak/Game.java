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
    INTRO,
    GALLERY,
    CHART,
    GUIDE,
    PLAY,
    PAUSED,
    SETTINGS,
    WON,
    LOST,
    COMPLETE
  }

  final Store store;
  final Opening opening;
  final Layout layout = new Layout(this);
  Layout.Action focus, hover, pressed, recentSetting;
  double helpUntil, lastSample = -1;
  Page settingsFrom = Page.HOME;
  int menuPointer = -1, region, fxVolume, seaVolume, levelBeforeDrag;
  boolean english, contrast, tips;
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

  double landfall = -1;
  double aimX, aimY, mouseX, mouseY, enteredAt, stickStart, lastTap = -1;
  boolean movedStick;
  double centerTime = -1;
  static final int MOUSE = 99;
  int keys;
  double dx, dy, clock, accumulator, finishDelay;

  Game(Store store, Battle.Audio audio) {
    this.store = store;
    this.audio = audio;
    opening = new Opening(this);
    english = store.read("english", 0) == 1;
    contrast = store.read("highContrast", 0) == 1;
    tips = store.read("tips", 1) == 1;
    fxVolume = max(0, min(5, store.read("effectsVolume", 5)));
    seaVolume = max(0, min(5, store.read("wavesVolume", 5)));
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
    if (Layout.level(pressed)) adjustLevel(pressed, levelBeforeDrag, false);
    hover = focus = pressed = null;
    menuPointer = -1;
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
    recentSetting = null;
    enteredAt = clock;
    landfall = -1;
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
    start(index, new java.util.Random());
  }

  void start(int index, java.util.Random seed) {
    chapter = index;
    battle = new Battle(index, events, seed);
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
      case INTRO:
        opening.exit();
        break;
      case GALLERY:
        show(opening.from);
        break;
      case PLAY:
        pause();
        break;
      case SETTINGS:
        show(settingsFrom);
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
        if (night()) show(Page.HOME);
        else openChart(chapter);
        break;
      default:
        show(Page.HOME);
    }
  }

  void tick(double seconds) {
    // Briefly late draws should catch up to the soundtrack. In interactive play, keep the
    // shorter limit so a delayed touch cannot cost the player a shot or an evasive turn.
    seconds = min(page == Page.INTRO ? .5 : .1, max(0, seconds));
    clock += seconds;
    if (page == Page.INTRO) opening.advance(seconds);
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

  String t(Words word) {
    return word == null ? "" : english ? word.en : word.zh;
  }

  int medals() {
    return stars[0] + stars[1] + stars[2];
  }

  boolean chartReady() {
    return store.read("learnedV4", 0) != 0;
  }

  void openChart(int selection) {
    region = max(0, min(unlocked, selection));
    show(Page.CHART);
  }

  void saveOption(String name, boolean value) {
    store.write(name, value ? 1 : 0);
  }

  void language(boolean value) {
    english = value;
    saveOption("english", value);
  }

  private int volume(Layout.Action bar) {
    return bar == Layout.Action.FX_LEVEL ? fxVolume : seaVolume;
  }

  private void adjustLevel(Layout.Action bar, int value, boolean save) {
    boolean fx = bar == Layout.Action.FX_LEVEL;
    int n = max(0, min(5, value));
    if (fx) fxVolume = n;
    else seaVolume = n;
    if (save) store.write(fx ? "effectsVolume" : "wavesVolume", n);
    audio.scene(this);
  }

  private void previewLevel(double x) {
    // Five whole segments. The left edge and dragging beyond it both mean silence.
    int n = max(0, min(5, (int) floor((x - layout.get(pressed).x) / Layout.STEP + 3.5)));
    if (volume(pressed) == n) return;
    adjustLevel(pressed, n, false);
    // The sea is always audible in settings. Give effects a short, rate-limited sample.
    if (pressed == Layout.Action.FX_LEVEL && n > 0 && clock - lastSample >= .29) {
      lastSample = clock;
      play(Battle.CLICK);
    }
  }

  void onMenu(Layout.Action id) {
    if (page == Page.SETTINGS) {
      recentSetting = id;
      helpUntil = clock + 3.2;
    }
    switch (id) {
      case FILMS:
        opening.from = page;
        show(Page.GALLERY);
        break;
      case DAWN:
      case LOG:
      case STORM:
      case GALE:
      case SHOWCASE:
        opening.choose(id.ordinal() - Layout.Action.DAWN.ordinal());
        break;
      case SCORE:
        opening.music = !opening.music;
        saveOption("filmMusic", opening.music);
        break;
      case AUTOPLAY:
        opening.toggle();
        break;
      case PREVIEW:
        opening.start(false);
        return;
      case SKIP:
        opening.exit();
        return;
      case SAIL:
        if (!chartReady()) guide(true);
        else openChart(unlocked);
        break;
      case NIGHT:
        guide(true);
        lesson = NIGHT_LESSON;
        break;
      case LANGUAGE:
        language(!english);
        break;
      case GUIDE:
        guide(false);
        break;
      case SETTINGS:
        settingsFrom = page;
        show(Page.SETTINGS);
        break;
      case CLOSE:
      case BACK:
        back();
        break;
      case PREVIOUS:
        if (lesson == 0 || lesson == NIGHT_LESSON) back();
        else lesson--;
        break;
      case NEXT:
        if (lesson == NIGHT_LESSON) {
          if (autoStart) start(NIGHT);
          else back();
        } else if (lesson + 1 < LESSONS) lesson++;
        else {
          store.write("learnedV4", 1);
          if (autoStart && unlocked > 0) openChart(unlocked);
          else if (autoStart) start(0);
          else back();
        }
        break;
      case AREA1:
      case AREA2:
      case AREA3:
        region = id.ordinal() - Layout.Action.AREA1.ordinal();
        break;
      case LAUNCH:
        if (region <= unlocked) start(region);
        break;
      case PAUSE:
        pause();
        break;
      case RESUME:
        show(Page.PLAY);
        break;
      case RESTART:
        start(chapter);
        break;
      case SECONDARY:
      case LEAVE:
        if (night()) show(Page.HOME);
        else openChart(chapter);
        break;
      case PRIMARY:
        if (page == Page.COMPLETE) show(Page.HOME);
        else start(page == Page.LOST || night() ? chapter : chapter + 1);
        break;
      case ZH:
      case EN:
        language(id == Layout.Action.EN);
        break;
      case MASTER:
        sound = !sound;
        saveOption("sound", sound);
        break;
      case MOTION:
        calm = !calm;
        saveOption("v4-calm", calm);
        break;
      case CONTRAST:
        contrast = !contrast;
        saveOption("highContrast", contrast);
        break;
      case TIPS:
        tips = !tips;
        saveOption("tips", tips);
        break;
      case FX_LESS:
      case FX_MORE:
        adjustLevel(
            Layout.Action.FX_LEVEL, fxVolume + (id == Layout.Action.FX_MORE ? 1 : -1), true);
        break;
      case SEA_LESS:
      case SEA_MORE:
        adjustLevel(
            Layout.Action.SEA_LEVEL, seaVolume + (id == Layout.Action.SEA_MORE ? 1 : -1), true);
        break;
      case FX_LEVEL:
      case SEA_LEVEL:
        adjustLevel(id, volume(id), true);
        break;
      default:
        break;
    }
    audio.scene(this);
    if (id != Layout.Action.FX_LEVEL || clock - lastSample >= .29) play(Battle.CLICK);
  }

  /** Keyboard selection and touch release use the same action as a mouse click. */
  void menuKey(int dx, int dy, int tab, boolean enter) {
    if (page == Page.PLAY || menuPointer != -1) return;
    layout.arrange();
    Layout.Slot s = layout.get(focus);
    boolean unset = s == null || !s.visible || !s.enabled;
    if (!unset && dx != 0 && Layout.level(focus)) {
      adjustLevel(focus, volume(focus) + dx, true);
      hover = null;
      play(Battle.CLICK);
      return;
    }
    if (unset) focus = layout.advance(null, 1);
    if (unset && page == Page.SETTINGS && enter)
      focus = english ? Layout.Action.EN : Layout.Action.ZH;
    if (enter) {
      // Enter acts on the visible primary button, even when the mouse cleared focus.
      if (unset && page == Page.CHART)
        focus = region <= unlocked ? Layout.Action.LAUNCH : Layout.SEAS[region];
      if (unset && page == Page.GALLERY) focus = Layout.Action.PREVIEW;
      Layout.Action selection = focus;
      if (selection != null) onMenu(selection);
      if (page == Page.CHART && region <= unlocked && selection == Layout.SEAS[region])
        focus = Layout.Action.LAUNCH;
      if (page == Page.GALLERY && selection == Layout.FILM_OPTIONS[opening.style])
        focus = Layout.Action.PREVIEW;
      return;
    }
    if (tab != 0) {
      if (!unset || tab < 0) focus = layout.advance(unset ? null : focus, tab);
    } else if (!unset) focus = layout.towards(focus, dx, dy);
    hover = null;
  }

  void pointerMenu(double x, double y) {
    if (page == Page.INTRO) opening.revealControls();
    layout.arrange();
    if (Layout.level(pressed)) {
      hover = pressed;
      previewLevel(x);
    } else hover = page == Page.INTRO ? Layout.Action.SKIP : layout.hit(x, y);
    focus = null;
  }

  void down(int id, double x, double y) {
    layout.arrange();
    Layout.Action choice = page == Page.INTRO ? Layout.Action.SKIP : layout.hit(x, y);
    if (page != Page.PLAY) {
      if (menuPointer != -1 || choice == null) return;
      if (page == Page.INTRO) opening.revealControls();
      pressed = hover = choice;
      menuPointer = id;
      if (Layout.level(choice)) {
        levelBeforeDrag = volume(choice);
        previewLevel(x);
      }
      focus = null;
      return;
    }
    if (battle.ended) return;
    if (choice == Layout.Action.PAUSE) {
      onMenu(choice);
      return;
    }
    if (hypot(x - boostX(), y - (h - 72)) <= 46) battle.boost();
    else if (desktop) {
      if (!night() && trigger == -1) {
        trigger = MOUSE;
        pointer(x, y);
      }
    } else if (!night() && hypot(x - (w - 110), y - (h - 105)) <= 108 && trigger == -1) {
      trigger = id;
      move(id, x, y);
    } else if (x < w * .5 && stick == -1) {
      stick = id;
      stickStart = clock;
      movedStick = false;
      move(id, x, y);
    }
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
    if (page != Page.PLAY) {
      pointerMenu(x, y);
      return;
    }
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
    if (id == menuPointer) {
      pointerMenu(x, y);
      return;
    }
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
    if (id == menuPointer) {
      Layout.Action picked = pressed;
      pressed = null;
      menuPointer = -1;
      if (picked != null && hover == picked) onMenu(picked);
      if (!desktop) hover = null;
      return;
    }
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
