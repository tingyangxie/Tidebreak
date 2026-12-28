package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

/** Immediate mode presentation. Uses a 540 unit tall playfield on widescreen phones. */
final class Renderer {
  static final int INK = 0xff071829,
      NAVY = 0xff0c2940,
      EDGE = 0xff27536a,
      ICE = 0xffeffff9,
      GOLD = 0xffffcf66,
      FOAM = 0xff66f5da,
      GREY = 0xffadcfda,
      RED = 0xffff6759;
  final Game game;
  final Ui ui;
  final Menus menus;
  final Hud hud;
  final Cinema cinema;
  Surface s;
  double w, h, cx, cy, t, ox, oy;
  double safeX, safeY, extraWidth, extraHeight;

  void insets(double left, double top, double right, double bottom) {
    safeX = left;
    safeY = top;
    extraWidth = left + right;
    extraHeight = top + bottom;
  }

  final Navigation navigation = new Navigation(this);

  Renderer(Game game) {
    this.game = game;
    ui = new Ui(this);
    menus = new Menus(this);
    hud = new Hud(this);
    cinema = new Cinema(this);
  }

  void prepare(Surface surface) {
    s = surface;
    w = game.w;
    h = game.h;
    cx = w / 2;
    cy = h / 2;
    t = game.clock;
  }

  void draw(Surface surface) {
    draw(surface, false);
  }

  void draw(Surface surface, boolean hideSkip) {
    prepare(surface);
    game.layout.arrange();
    // Continue the sky under the cutout. Text, touch and focus remain in safe coordinates.
    if (game.page == Game.Page.INTRO || game.page == Game.Page.HOME) {
      s.push(-safeX, -safeY, 0);
      w += extraWidth;
      h += extraHeight;
      cx = w * .5;
      cy = h * .5;
      if (game.page == Game.Page.INTRO) cinema.content();
      else Port.home(this);
      s.pop();
      prepare(surface);
    }
    switch (game.page) {
      case GALLERY:
        menus.gallery();
        break;
      case INTRO:
        if (!hideSkip) cinema.skip();
        return;
      case HOME:
        menus.home();
        break;
      case CHART:
        menus.chart();
        break;
      case GUIDE:
        menus.guide();
        break;
      case PLAY:
        sea(true);
        break;
      case PAUSED:
        sea(false);
        menus.pause();
        break;
      case SETTINGS:
        menus.settings();
        break;
      default:
        sea(false);
        menus.results();
    }
    double f = 1 - (game.clock - game.enteredAt) / .21;
    if (f > 0)
      box(-safeX, -safeY, w + extraWidth, h + extraHeight, ((int) (f * f * 145) << 24) | 0x021a32);
  }

  void box(double x, double y, double a, double b, int c) {
    s.box(x, y, a, b, c);
  }

  void line(double x, double y, double u, double v, double d, int c) {
    s.line(x, y, u, v, d, c);
  }

  void label(String a, double x, double y, double z, int c) {
    s.text(a, x, y, z, c, true);
  }

  void note(String a, double x, double y, double z, int c) {
    s.text(a, x, y, z, c, false);
  }

  void dot(double x, double y, double r, int c) {
    s.circle(x, y, r, 0, c);
  }

  void ring(double x, double y, double r, double d, int c) {
    s.circle(x, y, r, d, c);
  }

  void diamond(double x, double y, double r, int c) {
    for (int i = 0; i < 4; i++) {
      double a = i * PI / 2, b = a + PI / 2;
      line(x + r * cos(a), y + r * sin(a), x + r * cos(b), y + r * sin(b), 2, c);
    }
  }

  void ship(int kind, double x, double y, double a, double scale) {
    ship(kind, x, y, a, scale, t);
  }

  private void ship(int kind, double x, double y, double a, double scale, double wind) {
    int k = ((int) round(a * 32 / PI) & 63) + 64 * kind;
    double residual = a - round(a * 32 / PI) * PI / 32;
    s.push(x, y, residual);
    s.image(0, k % 8 * 96, k / 8 * 96, 96, 96, -48 * scale, -55 * scale, 96 * scale, 96 * scale);
    int phase = (int) (wind * (game.calm ? 6 : 9) + kind * 2) & 7;
    int flag = k * 8 + phase;
    s.image(
        Surface.PENNANTS,
        (flag % 32) * 52,
        (flag / 32) * 36,
        52,
        36,
        -26 * scale,
        -49 * scale,
        52 * scale,
        36 * scale);
    s.pop();
  }

  void icon(int k, double x, double y, double size) {
    s.image(Surface.RELICS, k % 4 * 48, k / 4 * 48, 48, 48, x - size / 2, y - size / 2, size, size);
  }

  void background(int level, double x, double y) {
    double size = 1560;
    for (double i = -(x % size + size) % size; i < w; i += size)
      for (double j = -(y % size + size) % size; j < h; j += size)
        s.image(Surface.MAPS[level], 0, 0, 1024, 1024, i, j, size + .4, size + .4);
  }

  void logo(double x, double y, double size) {
    double height = size * 46 / 214;
    s.image(Surface.WORDMARK, 0, 0, 214, 46, x - size / 2, y - height / 2, size, height);
  }

  void callsign(double x, double y, double width, int style, double visible) {
    if (visible <= 0) return;
    s.alpha(visible);
    s.image(
        Surface.CALLSIGN,
        0,
        style * 26,
        100,
        26,
        x - width / 2,
        y - width * .13,
        width,
        width * .26);
    s.alpha(1);
  }

  void arrow(double x, double y, double a, int color) {
    for (int j = -1; j <= 1; j += 2)
      line(x, y, x - 14 * cos(a + j * .59), y - 14 * sin(a + j * .59), 4, color);
  }

  void kit(double x, double y) {
    ui.frame(x, y, 32, 32, 0xff117956, FOAM);
    box(x - 3, y - 10, 6, 20, ICE);
    box(x - 10, y - 3, 20, 6, ICE);
  }

  void wake(Body b, double ox, double oy, boolean night, double time) {
    double size = b.kind == 0 ? 1.43 : b.kind == 2 ? 1.67 : 1.14;
    for (int side = -1; side <= 1; side += 2) {
      double lastX = 0, lastY = 0;
      for (int j = 0; j < min(b.samples, Body.TRAIL); j++) {
        int k = (b.samples - 1 - j) % Body.TRAIL;
        double f = j / (double) Body.TRAIL, c = cos(b.trailA[k]), sn = sin(b.trailA[k]);
        double power = b.trailPower[k] * (1 - f);
        double offset = side * (size * 10 + f * 23 + sin(k * 32.8) * 1.4);
        double x = ox + b.trailX[k] - sn * offset - c * 7;
        double y = oy + b.trailY[k] + c * offset - sn * 7;
        if (j > 0 && power > .03) {
          line(lastX, lastY, x, y, 13 + f * 6, ((int) (power * 66) << 24) | 0x97eaff);
          line(lastX, lastY, x, y, 3 + power * 4, ((int) (power * 186) << 24) | 0xeaffff);
        }
        lastX = x;
        lastY = y;
      }
    }
    if (night) {
      double x = ox + b.x - 17 * cos(b.angle), y = oy + b.y - 17 * sin(b.angle);
      for (int j = 0; j < 12; j++) {
        double dx = sin(time * 5 + j * 54) * 7;
        box(x + dx - 11, y + 9 + j * 3, 23 - j, 2, ((118 - j * 9) << 24) | 0xffb547);
      }
      dot(x, y, 18, 0x23ffb533);
      dot(x, y, 10, 0x50ffa344);
      dot(x, y, 4, GOLD);
    }
  }

  void cone(double x, double y, double a, double half, double range, boolean enemy, boolean full) {
    int edge = enemy ? 0xffff5353 : full ? GOLD : ICE;
    s.sector(x, y, range, a, half, enemy ? 0x14ff3036 : full ? 0x54ffce52 : 0x22aafaff);
    for (int i = -1; i <= 1; i += 2) {
      double c = cos(a + i * half), sn = sin(a + i * half);
      line(x + 23 * c, y + 23 * sn, x + range * c, y + range * sn, 3.6, 0x4400192a);
      line(x + 23 * c, y + 23 * sn, x + range * c, y + range * sn, enemy ? 1.65 : 1.85, edge);
    }
    if (!enemy) {
      for (int i = 54; i < range; i += 23)
        line(
            x + i * cos(a),
            y + i * sin(a),
            x + (i + 9) * cos(a),
            y + (i + 9) * sin(a),
            2,
            0xcdf6fff6);
      for (int i = 0; i < 16; i++) {
        double f = a - half + 2 * half * i / 16, g = f + half / 8;
        line(
            x + range * cos(f),
            y + range * sin(f),
            x + range * cos(g),
            y + range * sin(g),
            2,
            edge);
      }
    }
  }

  void aimOverlay(Battle b, double ox, double oy, double u, double v) {

    boolean ready = b.focus >= FOCUS_TIME && b.player.cd <= 0;

    double best = .48;
    Body selected = null;
    for (Body e : b.enemies) {
      if (b.player.range(e) > RANGE + 20) continue;
      double d = abs(wrap(b.player.bearing(e) - b.direction));
      if (d < best) {
        best = d;
        selected = e;
      }
    }
    if (selected != null && b.level == 0) {
      Body e = selected;
      double lead = b.leadTime(e);
      double x = ox + e.x + cos(e.angle) * lead * e.speed;
      double y = oy + e.y + sin(e.angle) * lead * e.speed;
      boolean aligned = abs(wrap(atan2(y - v, x - u) - b.direction)) < .08;
      line(ox + e.x, oy + e.y, x, y, 1.4, 0xb8ddfff0);
      diamond(x, y, 11, INK);
      diamond(x, y, 9, aligned ? GOLD : ICE);
      dot(x, y, 2, aligned ? GOLD : ICE);
    }
    progress(u, v, 49, b.focus / FOCUS_TIME, ready ? GOLD : ICE);
  }

  void tide(Battle b, double ox, double oy) {
    Swell z = b.swell;
    if (!z.active()) return;
    double px = ox + z.originX, py = oy + z.originY;
    double normal = (cx - px) * z.nx + (cy - py) * z.ny;
    double tangent = -(cx - px) * z.ny + (cy - py) * z.nx;
    double extent = hypot(cx, cy);
    if (abs(normal - z.travel) > extent + 210) return;
    s.push(px + z.nx * z.travel, py + z.ny * z.travel, atan2(z.ny, z.nx));
    // A crest can be born near the edge of a wide screen. Blend its first foam in.
    double fadeIn = min(1, z.age / .55);
    s.alpha(fadeIn * (game.calm ? .62 : b.level == 2 ? .74 : .93));
    int frame = (int) (z.age * 11) % 8;
    for (int k = (int) floor((tangent - extent) / 10); k * 10 < tangent + extent; k++) {
      double along = k * 10, shift = z.curve(along + 5);
      s.image(5, frame * 128, Math.floorMod(k * 5, 510), 128, 5, shift - 162, along, 256, 10);
    }
    s.alpha(1);
    for (int i = 0; i < 72; i++) {
      double along = (floor(tangent / 1472) * 1472 + i * 20.44);
      if (along < tangent - 736) along += 1472;
      if (along > tangent + 736) along -= 1472;
      double f = (i * .361 + z.age * 1.7) % 1;
      double x = z.curve(along) + f * 32;
      box(
          x,
          along + sin(i * 13) * 7,
          2 + 3 * (1 - f),
          3,
          ((int) (fadeIn * 235 * (1 - f)) << 24) | 0xeeffff);
    }
    s.pop();
  }

  void depths(Battle b, double ox, double oy) {
    double time = b.time * (game.calm ? .56 : .82);
    for (int i = 0; i < 3; i++) {
      double x =
          ((ox * .88 + time * (28 + i * 6) + i * 610 + 220) % (w + 280) + w + 280) % (w + 280)
              - 140;
      double y =
          ((oy * .88 + sin(time * .58 + i) * 47 + 105 + i * 260) % (h + 230) + h + 230) % (h + 230)
              - 115;
      double a = cos(time * .58 + i) * .37;
      s.push(x, y, a);
      s.alpha(b.level == 2 ? .23 : .53);
      double size = i == 1 ? 81 : 122;
      s.image(6, 80 * ((int) (time * 4 + i * 3) % 8), 0, 80, 80, -size / 2, -size / 2, size, size);
      if (i == 0) s.image(6, 80 * ((int) (time * 4 + 2) % 8), 0, 80, 80, -95, 22, 68, 68);
      s.alpha(1);
      s.pop();
    }
    if (b.level != 2) {
      s.alpha((game.calm ? .18 : .28) + .068 * sin(time * .8));
      for (double x = -(((-ox + time * 12) % 730 + 730) % 730); x < w; x += 730)
        for (double y = -(((-oy - time * 8) % 730 + 730) % 730); y < h; y += 730)
          s.image(7, 0, 0, 512, 512, x, y, 731, 731);
      s.alpha(1);
    }
  }

  // The visible perimeter follows chart coordinates, never the camera.
  void buoys(Battle b) {
    for (int side = -1; side <= 1; side += 2) {
      int n = (int) round(b.player.y / 66);
      for (int i = n - 5; i <= n + 5; i++)
        if (abs(i * 66) <= SOUTH) buoy(b, side * (WEST_EAST + 38), i * 66);
      n = (int) round(b.player.x / 66);
      for (int i = n - 5; i <= n + 5; i++)
        if (abs(i * 66) <= WEST_EAST + 18) buoy(b, i * 66, side * (SOUTH + 38));
    }
  }

  void buoy(Battle b, double x, double y) {
    double distance = hypot(b.player.x - x, b.player.y - y);
    if (distance >= 308) return;
    double intensity = .94 * Battle.clamp((308 - distance) / 150, 0, 1);
    s.alpha(intensity);
    icon(4, ox + x, oy + y + sin(b.time * 1.8 + x * .04 + y * .06) * 1.65, 29);
    s.alpha(1);
    box(ox + x - 8, oy + y + 13, 16, 1.5, ((int) (intensity * 120) << 24) | 0xbcfff9);
  }

  void weather(Battle b) {
    double time = b.time * (game.calm ? .56 : .82);
    double rain = b.rainfall() * (game.calm ? .60 : .91);
    if (rain > 0) {
      box(0, 0, w, h, ((int) (64 * rain) << 24) | 0x020b2a);
      for (int i = 0; i < (game.calm ? 77 : 139); i++) {
        double y = (i * 173.73 + i * i * 3.89 + time * (482 + i % 7 * 13)) % h;
        double x = (i * 375.3 + i * i * 7.23 + time * (175 + i % 7 * 5) + sin(time * .73) * 74) % w;
        line(
            x,
            y,
            x + 4 + cos(time * .73) * 1.6,
            y + 12 + i % 9,
            1.28,
            ((int) (112 * rain) << 24) | 0xb8e4fa);
        if (i % 5 == 0) {
          double f = (time * 2.1 + i * .37) % 1;
          double rx = ((i * 83.47) % w), ry = (i * 221.37) % h;
          ring(rx, ry, 1 + 6 * f, 1, ((int) (104 * (1 - f) * rain) << 24) | 0xafffff);
        }
      }
    }
    if (game.calm) return;
    for (int i = 0; i < 3; i++) {
      double f = (time * .23 + i * .36) % 1;
      if (f > .52) continue;
      double x = f * 2.5 * w - 65, y = h * (.22 + i * .28) + sin(time * 2 + i) * 23;
      for (int j = 0; j < 22; j++) {
        double a = (f - j * .002) * 2 * PI * 5;
        double x2 = x - 6 + cos(a) * 6, y2 = y + sin(a) * 6;
        line(x, y, x2, y2, 1.4, ((int) (116 * (1 - j / 22.) * sin(f * PI / .52)) << 24) | 0xd5ffff);
        x = x2;
        y = y2;
      }
    }
  }

  void washFoam(double x, double y, double phase, double size, boolean front) {
    int k = max(0, min(15, (int) (16 * phase))) + (front ? 16 : 0);
    s.image(
        Surface.SURF,
        k % 8 * 128,
        k / 8 * 96,
        128,
        96,
        x - 64 * size,
        y - 52 * size,
        128 * size,
        96 * size);
  }

  void vessel(Body b, double x, double y, double size, double time) {
    HullMotion motion = b.motion;
    double weight = game.calm ? .59 : 1;
    double bob = 1.75 * sin(time * 2.57 + b.x * .013) + .8 * sin(time * 3.53 + b.y * .011);
    double z = weight * (motion.height + bob * (game.calm ? .36 : 1));
    double lean = weight * (motion.bank + .018 * sin(2.25 * time + b.y * .032));
    double swell = 1 - b.lift / HullMotion.SPRAY;
    double scale = size * .765 * (.74 + motion.strength * .26);
    double baseX = x + motion.driftX * .08, baseY = y + 3;
    dot(x + 4, y + 7, size * 19, 0x45102644);
    if (b.lift > 0) washFoam(baseX, baseY, swell, scale, false);
    if (b.muzzle > 0) {
      double fx = x + cos(b.shotAngle) * 31, fy = y + sin(b.shotAngle) * 31;
      s.alpha(b.muzzle / .21);
      s.image(8, 0, 0, 96, 96, fx - 82, fy - 82, 164, 164);
      s.alpha(1);
      for (int j = 0; j < 9; j++)
        box(
            fx + sin(54 * j) * 15 - 22,
            fy + j * 4,
            46 - j * 3,
            2,
            ((int) (b.muzzle * 810) << 24) | 0xffb956);
    }
    double kick = b.muzzle * 19;
    double heel = weight * motion.roll * 9;
    double hullX = x - kick * cos(b.shotAngle) - heel * sin(b.angle);
    double hullY = y - z - kick * sin(b.shotAngle) + heel * cos(b.angle) * .68;
    s.push(hullX, hullY, lean);
    ship(b.kind, 0, 0, b.angle, size, time);
    s.pop();
    if (b.lift > 0) washFoam(baseX, baseY, swell, scale, true);
    if (b.flash > 0) {
      dot(x, y - z, 16, 0x8affcf75);
      impact(x, y - z, Battle.clamp(1 - b.flash / .22, 0, 1), false, 47);
    }
    if (b.muzzle > 0 && b.kind == 0) {
      for (int i = -1; i <= 1; i++) {
        double j = abs(.21 - b.muzzle - (i + 1) * .042);
        if (j > .083) continue;
        double angle = b.shotAngle;
        double px = x + cos(angle) * 29 - sin(angle) * i * 8,
            py = y + sin(angle) * 29 + cos(angle) * i * 8;
        line(px, py, px + cos(angle) * 14, py + sin(angle) * 14, 5, 0xffff9e3a);
        dot(px, py, 7 * (1 - j / .083), ICE);
      }
    }
  }

  void hitCaption(Body b) {
    double remaining = b.feedback - b.sinkAge;
    if (remaining > 0) {
      double x = ox + b.x;
      double y2 = min(h - 61, oy + b.y + 52 - (.72 - remaining) * 24);
      String caption =
          (b.volleyHits >= SHELLS ? game.t(Words.HIT_ALL) + "  " : "") + "−" + b.volleyDamage;
      label(caption, x + 2, y2 + 2, 17, INK);
      label(caption, x, y2, 17, b.volleyHits >= SHELLS ? GOLD : ICE);
    }
  }

  void impact(double x, double y, double f, boolean water, double size) {
    int k = min(15, (int) (16 * f));
    s.image(
        10,
        k % 8 * 96,
        k / 8 * 96 + (water ? 192 : 0),
        96,
        96,
        x - size * .5,
        y - size * .6,
        size,
        size);
  }

  void sea(boolean active) {
    Battle b = game.battle;
    scene(b, active, false, b.camera.x, b.camera.y);
  }

  void scene(Battle b, boolean active, boolean film, double lookX, double lookY) {
    Body p = b.player;
    ox = cx - lookX;
    oy = cy - lookY;
    double u = ox + p.x, v = oy + p.y;
    background(b.level, -ox, -oy);
    depths(b, ox, oy);
    b.lagoon.draw(this, ox, oy, b);
    for (int i = 0; i < (game.calm ? 26 : 58); i++) {
      double x = ((i * 329.1 + ox) % w + w) % w, y = ((i * 97.18 + oy) % h + h) % h;
      double r = sin(i * 348. + b.time * 1.3) * 3;
      if (r > 0) {
        line(x - r * 2, y, x + r * 2, y, 1.5, 0x9fe6ffff);
        line(x, y - r, x, y + r, 1, 0x93ffffff);
      }
    }
    if (b.dive == null) weather(b);
    else NightView.moonlight(this, b);
    buoys(b);
    tide(b, ox, oy);
    if (b.mission == Mission.RESCUE || b.dive != null) rescue(b, film);
    if (!film && b.dive != null) NightView.buoys(this, b);
    wake(p, ox, oy, b.level > 0 && b.dive == null, b.time);
    for (Body e : b.enemies) wake(e, ox, oy, b.level > 0, b.time);
    for (Body wreck : b.wrecks) {
      double x = ox + wreck.x, y = oy + wreck.y, f = wreck.sinkAge / .72;
      ring(x, y, 21 + 49 * f, 2, ((int) (185 * (1 - f)) << 24) | 0xc5ffff);
      s.alpha(1 - f * f);
      ship(
          wreck.kind,
          x,
          y + 14 * f,
          wreck.angle + .87 * f,
          (wreck.kind == 2 ? 1.67 : 1.26) * (1 - .53 * f),
          b.time);
      impact(x, y, f, false, wreck.kind == 2 ? 154 : 117);
      s.alpha(1 - f);
      s.image(8, 0, 0, 96, 96, x - 93, y - 93, 186, 186);
      s.alpha(1);
    }
    for (Splash splash : b.splashes) {
      ring(
          ox + splash.x,
          oy + splash.y,
          6 + 33 * splash.age,
          1.4,
          ((int) (160 * (1 - splash.age / .6)) << 24) | 0xbaf7fe);
      impact(ox + splash.x, oy + splash.y, splash.age / .6, true, 57);
    }
    if (!film || game.opening.style != Opening.SHOWCASE)
      for (Body k : b.kits)
        if (!b.wrecks.contains(k) || k.sinkAge > .41) kit(ox + k.x, oy + k.y + sin(b.time * 4) * 3);
    if (b.level == 2) {
      double x = ox + b.stormX, y = oy + b.stormY;
      if (!film && b.stormTimer < 1.6) {
        dot(x, y, 67, 0x55ee343d);
        ring(x, y, 67, 3, RED);
        ring(x, y, b.stormTimer * 41, 2, ICE);
        ui.slab(x, y - 84, 106, 28, 4, 0xd606192c);
        label(game.t(Words.BOLT), x, y - 85, 16, ICE);
      }
      if (b.lightning > 0) {
        if (!game.calm) {
          double f = b.lightning / .29;
          if (film && game.opening.feature()) f *= Cinema.ease(f, 1, .74);
          box(0, 0, w, h, ((int) (32 * f * f) << 24) | 0x96ecff);
        }
        for (int j = 0; j < 22; j++) {
          double x2 = x + sin(j * 222 + floor(b.time * 5)) * 21;
          line(x, y, x2, y - 32, 12, 0x8842baff);
          line(x, y, x2, y - 32, 4, ICE);
          x = x2;
          y -= 32;
        }
        if (!film) ring(ox + b.stormX, oy + b.stormY, 67, 4, ICE);
      }
    }
    for (Speck q : b.spray)
      if (q.life > 0) {
        double f = q.life / q.total;
        box(ox + q.x, oy + q.y, q.size * f + 1, q.size * f + 1, ((int) (f * 230) << 24) | q.color);
      }
    for (Body e : b.enemies)
      if (!film && e.warning > 0) {
        double x = ox + e.x, y = oy + e.y;
        cone(x, y, e.aim, b.enemySpread(e), 515, true, false);
      }
    if (!film && b.aiming && game.centerTime < 0)
      cone(
          u,
          v,
          b.direction,
          spread(b.focus),
          RANGE,
          false,
          b.focus >= FOCUS_TIME && b.player.cd <= 0);
    for (Body e : b.enemies) {
      double x = ox + e.x, y = oy + e.y;
      double size = e.kind == 2 ? 1.67 : 1.14;
      vessel(e, x, y, size, b.time);
      if (film || y < 2 || y > h + 12 || x < 0 || x > w) continue;
      // Avoid snapping the health bar from one side of a moving ship to the other.
      double a = 51 * size, yy = y - 43 * size - max(0, e.motion.height) * (game.calm ? .59 : 1);
      // When the mast passes under the instruments, move the warning to the water
      // below the hull. Keep the same baseline for the health and warning bars.
      if (yy < 88) yy = max(90, y + 40 * size);
      int color = e.kind == 2 ? 0xffda9aff : RED;
      box(x - a / 2 - 2, yy - 2, a + 4, 10, INK);
      box(x - a / 2, yy, a * e.hp / e.maxHp, 6, color);
      if (e.warning > 0) {
        double f = 1 - e.warning / warningTime(b.level);
        box(x - a / 2 - 2, yy + 7, a + 4, 5, INK);
        box(x - a / 2, yy + 8, a * f, 2.5, GOLD);
      }
      if (e.kind == 2 || e.warning > 0) {
        double badge = game.english ? 86 : 52;
        boolean nearBoost =
            !game.desktop
                && abs(yy - (h - 72)) < 60
                && abs(x + a / 2 + badge / 2 - game.boostX()) < 50 + badge / 2;
        boolean underChart = x + a / 2 + badge + 10 > w - 198 && yy > 78 && yy < 209;
        double side = x > w - a / 2 - badge - 12 || underChart || nearBoost ? -1 : 1;
        double tx = x + side * (a / 2 + badge / 2 + 6);
        ui.slab(tx, yy + 3, badge, 24, 4, INK);
        ui.txt(
            game.t(e.warning > 0 ? Words.ADVISORY : Words.BOSS),
            tx,
            yy + 2,
            14,
            e.warning > 0 ? RED : color,
            true,
            badge - 8);
      }
    }

    if (!film && b.dash > 0) {
      dot(u, v, 48, 0x567afffa);
      ring(u, v, 48, 3, FOAM);
    }
    if (p.hp > 0) vessel(p, u, v, 1.43, b.time);
    if (b.dive != null) NightView.winch(this, b, film);
    if (!film && b.aiming && game.centerTime < 0) aimOverlay(b, ox, oy, u, v);
    if (!film && !b.ended) arrow(u + cos(p.angle) * 60, v + sin(p.angle) * 60, p.angle, FOAM);

    for (Shot q : b.shots) {
      if (q.delay > 0) continue;
      double x = ox + q.x, y = oy + q.y;
      if (film && game.opening.style == Opening.SHOWCASE) {
        cinema.showcase.tracer(q, x, y);
        continue;
      }
      double trail = q.hostile ? .047 : .023;
      line(
          x,
          y,
          x - q.vx * trail,
          y - q.vy * trail,
          4,
          q.hostile ? 0xccff7758 : q.precise ? 0xeeffe08a : 0xbaefffff);
      dot(x, y, q.hostile ? 8 : 5, q.hostile ? RED : INK);
      dot(x, y, q.hostile ? 5 : 3, q.hostile ? INK : GOLD);
    }
    if (!film) for (Body e : b.enemies) hitCaption(e);
    if (!film) for (Body e : b.wrecks) hitCaption(e);
    if (!film && p.flash > 0 && !game.calm) {
      s.shade(0, 0, w, h * .25, 0x4aff462c, 0x00ff4826, true);
      s.shade(0, h * .75, w, h * .25, 0x00ff4826, 0x4aff462c, true);
    }
    if (active) {
      navigation.draw(b);
      hud.draw(b);
    }
  }

  void rescue(Battle b, boolean film) {
    double x = ox + b.harbor.x, y = oy + b.harbor.y;
    boolean home = b.dive != null ? b.dive.complete() : b.boats.isEmpty();
    if (!film) dot(x, y, 53, home ? 0x3525ffc0 : 0x210a1832);
    if (!film) ring(x, y, 53, 2, home ? FOAM : 0x8297b5ba);
    s.image(9, 0, 0, 96, 96, x - 55, y - 79, 110, 110);
    s.alpha(home ? .93 : .36);
    s.image(8, 0, 0, 96, 96, x - 49, y - 88, 79, 79);
    s.alpha(1);
    Body lead = b.player;
    for (Body raft : b.towed) {
      double u = ox + raft.x, v = oy + raft.y;
      if (raft.range(lead) > 24) {
        line(ox + lead.x, oy + lead.y, u, v, 2.6, 0x8a082940);
        line(ox + lead.x, oy + lead.y, u, v, 1.1, 0xe7ffc565);
      }
      double side = sin(raft.angle) * 8, front = cos(raft.angle) * 8;
      if (raft.speed > 8) {
        for (int sign = -1; sign <= 1; sign += 2)
          line(
              u - sign * side,
              v + sign * front,
              u - 3 * front - 1.6 * sign * side,
              v - 3 * side + 1.6 * sign * front,
              2,
              0x858cf5f6);
      }
      s.image(9, 96, 0, 48, 48, u - 22, v - 27 + sin(b.time * 2) * 1.5, 44, 44);
      lead = raft;
    }
    for (Body raft : b.boats) {
      double u = ox + raft.x, v = oy + raft.y;
      if (!film) dot(u, v, 47, 0x22ffc044);
      if (!film) ring(u, v, 47, 1.7, GOLD);
      s.image(9, 96, 0, 48, 48, u - 30, v - 39 + sin(b.time * 2) * 2, 60, 60);
      if (!film) diamond(u, v - 40, 6, GOLD);
    }
  }

  void wheel(double x, double y, double dx, double dy, int color, boolean aim) {
    dot(x, y, 77, 0x92072139);
    ring(x, y, 76, 2, color);
    ring(x, y, 54, 1, 0x73ccffff);
    for (int i = 0; i < 4; i++) {
      double a = i * PI / 2;
      arrow(x + cos(a) * 64, y + sin(a) * 64, a, 0xb3e1ffff);
    }
    x += dx * 52;
    y += dy * 52;
    dot(x, y, 29, aim ? 0xe093392d : 0xdd1b7189);
    ring(x, y, 28, 2.5, color);
    if (aim) {
      ring(x, y, 12, 2, color);
      dot(x, y, 3, color);
      for (int i = 0; i < 4; i++) {
        double a = i * PI / 2;
        line(x + 9 * cos(a), y + 9 * sin(a), x + 18 * cos(a), y + 18 * sin(a), 2, color);
      }
    } else {
      ring(x, y, 12, 2, color);
      for (int i = 0; i < 6; i++) {
        double a = i * PI / 3;
        line(x, y, x + 17 * cos(a), y + 17 * sin(a), 2, color);
      }
    }
  }

  void progress(double x, double y, double r, double f, int c) {
    for (int i = 0; i < 48 * f; i++) {
      double a = i * PI / 24 - PI / 2;
      line(x + r * cos(a), y + r * sin(a), x + r * cos(a + .132), y + r * sin(a + .132), 4, c);
    }
  }
}
