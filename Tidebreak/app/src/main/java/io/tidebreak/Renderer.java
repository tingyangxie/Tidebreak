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
  Surface s;
  double w, h, cx, cy, t;

  Renderer(Game game) {
    this.game = game;
  }

  void draw(Surface surface) {
    s = surface;
    w = game.w;
    h = game.h;
    cx = w / 2;
    cy = h / 2;
    t = game.clock;
    switch (game.page) {
      case HOME:
        home();
        break;
      case CHART:
        chart();
        break;
      case GUIDE:
        guide();
        break;
      case PLAY:
        sea(true);
        break;
      case PAUSED:
        sea(false);
        pauseMenu();
        break;
      default:
        sea(false);
        results();
    }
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

  void panel(double x, double y, double a, double b, int c, int border) {
    x -= a / 2;
    y -= b / 2;
    box(x + 5, y + 5, a - 10, b, 0x66031120);
    box(x + 5, y, a - 10, b, border);
    box(x, y + 5, a, b - 10, border);
    box(x + 6, y + 2, a - 12, b - 4, c);
    box(x + 2, y + 6, a - 4, b - 12, c);
  }

  void button(double x, double y, double a, double b, String text, boolean primary) {
    panel(x, y, a, b, primary ? 0xffffc450 : 0xff11344a, primary ? 0xffffe9a0 : 0xff4b8393);
    box(x - a / 2 + 6, y + b / 2 - 5, a - 12, 4, primary ? 0xffd48230 : 0xff082134);
    label(text, x, y - 1, 21, primary ? INK : ICE);
  }

  void ship(int kind, double x, double y, double a, double scale) {
    int k = ((int) round(a * 32 / PI) & 63) + 64 * kind;
    s.image(
        0, k % 8 * 96, k / 8 * 96, 96, 96, x - 48 * scale, y - 55 * scale, 96 * scale, 96 * scale);
  }

  void background(int level, double x, double y) {
    double size = 880;
    for (double i = -(x % size + size) % size; i < w; i += size)
      for (double j = -(y % size + size) % size; j < h; j += size)
        s.image(1 + level, 0, 0, 512, 512, i, j, size + .4, size + .4);
  }

  void stars(double x, double y, int n, double size) {
    for (int i = 0; i < 3; i++) {
      double u = x + (i - 1) * size * 2.55;
      int color = i < n ? GOLD : 0xff477184;
      for (int k = 0; k < 5; k++) {
        double a = k * PI * .4 - PI / 2, b = a + PI * .8;
        line(
            u + cos(a) * size,
            y + sin(a) * size,
            u + cos(b) * size,
            y + sin(b) * size,
            size * .23,
            color);
      }
      dot(u, y, size * .39, color);
    }
  }

  static final String[] LOGO = {
    "11111 111 11110 11111 11110 11110 11111 01110 10001",
    "00100 010 10001 10000 10001 10001 10000 10001 10010",
    "00100 010 10001 10000 10001 10001 10000 10001 10100",
    "00100 010 10001 11110 11110 11110 11110 11111 11000",
    "00100 010 10001 10000 10001 10100 10000 10001 10100",
    "00100 010 10001 10000 10001 10010 10000 10001 10010",
    "00100 111 11110 11111 11110 10001 11111 10001 10001"
  };

  void logo(double x, double y, double size) {
    double unit = size / LOGO[0].length();
    for (int k = 0; k < 2; k++)
      for (int j = 0; j < 7; j++)
        for (int i = 0; i < LOGO[j].length(); i++) {
          if (LOGO[j].charAt(i) != '1') continue;
          double u = x - size / 2 + i * unit, v = y + (j - 3.5) * unit;
          if (k == 0) box(u - 2, v + 1, unit + 4, unit + 6, 0xff031629);
          else box(u, v, unit + .55, unit + .55, j < 4 ? 0xfffff5cf : j == 4 ? 0xffffdf87 : GOLD);
        }
  }

  void home() {
    s.image(4, 0, 0, 600, 270, 0, 0, w, h);
    double x = w * .27;
    s.shade(0, 0, w * .69, h, 0xff041729, 0x00041729, false);
    s.shade(0, 0, w * .60, h, 0xcb051c31, 0x00051c31, false);
    s.shade(0, h * .69, w, h * .31, 0x00061629, 0xb9061629, true);
    double px = w * .706, py = h * .826 + sin(t * 2) * 4;
    for (int i = 0; i < 80; i++) {
      double f = (i / 80. + t * .42) % 1;
      double yy = py + (i % 2 == 0 ? 1 : -1) * (15 + f * 20) + sin(i * 42) * 7;
      box(px + 52 + f * 198, yy, 5 + f * 24, 3, ((int) (190 * (1 - f)) << 24) | 0xcaeeee);
    }
    ship(0, px, py, 2.85, min(5.1, h / 114));
    label("破  浪  舰  队", x, cy - 145, 24, FOAM);
    logo(x, cy - 81, min(w * .45, 465));
    line(x - 100, cy - 14, x - 13, cy - 14, 1, GOLD);
    line(x + 13, cy - 14, x + 100, cy - 14, 1, GOLD);
    diamond(x, cy - 14, 6, GOLD);
    button(x, cy + 46, 282, 60, game.unlocked == 0 ? "扬帆起航   〉" : "选择海域   〉", true);
    button(x, cy + 118, 282, 54, "航海手册", false);
    panel(w - 51, 43, 66, 46, 0xd5072135, 0xff83babc);
    label(game.sound ? "音效 开" : "音效 关", w - 51, 43, 15, ICE);
    int total = game.stars[0] + game.stars[1] + game.stars[2];
    label("航海勋章    " + total + " / 9", x, cy + 181, 16, GREY);
  }

  void chart() {
    background(0, t * 6, 0);
    box(0, 0, w, h, 0xaf04192c);
    label("〈 返回", 64, 45, 19, ICE);
    label("航海手册", w - 74, 45, 18, ICE);
    label("选择海域", cx, cy - 204, 34, ICE);
    note("依次清除三片海域的敌舰，夺回航线", cx, cy - 162, 17, GREY);
    for (int i = 0; i < 3; i++) {
      double x = cx + (i - 1) * 258, y = cy + 17;
      boolean locked = i > game.unlocked;
      panel(x, y, 234, 300, NAVY, locked ? EDGE : i == game.unlocked ? GOLD : FOAM);
      s.image(i + 1, 80, 120, 250, 140, x - 111, y - 144, 222, 130);
      ship(i == 2 ? 2 : 1, x, y - 62 + sin(t * 2 + i) * 3, 2.6, i == 2 ? 2.05 : 1.7);
      if (locked) box(x - 111, y - 144, 222, 130, 0x99081729);
      panel(x - 78, y - 119, 50, 32, INK, EDGE);
      label("0" + (i + 1), x - 78, y - 119, 17, GOLD);
      label(NAMES[i], x, y + 17, 24, locked ? GREY : ICE);
      note(GOALS[i], x, y + 50, 16, GREY);
      stars(x, y + 82, game.stars[i], 12);
      label(
          locked ? "完成上一关解锁" : game.best[i] > 0 ? "最佳 " + game.best[i] + " 秒   ·   再战" : "出航   〉",
          x,
          y + 120,
          17,
          locked ? GREY : GOLD);
    }
    note("每关三枚勋章   ·   击沉全部敌舰   /   剩余耐久 ≥ 60   /   达到目标时间", cx, cy + 211, 16, ICE);
  }

  static final String[][] GUIDE = {
    {
      "掌舵与航行", "拖动左下摇杆，船头会转向拖动方向。", "推得越远航速越快，松手后逐渐停船。", "青色箭头是船头，红色箭头指向屏外敌舰。", "每关击沉全部敌舰，连过三关即可获胜。"
    },
    {
      "瞄准与齐射",
      "让船侧对准敌人，金色准星代表已锁定。",
      "按住「开炮」连续齐射，每轮自动装填。",
      "双侧都能开火，优先攻击射角内最近的船。",
      "松开摇杆并按住开炮，可自动接近或转舵。"
    },
    {
      "闪避与补给",
      "避开红色射线和雷圈，耐久归零就会沉船。",
      "轻点「冲刺」向前突进，短暂无敌。",
      "冲刺冷却 4.5 秒，驶过绿色补给可修复 25 点。",
      "右上角可暂停、查看手册或重试本关。"
    }
  };

  void guide() {
    int i = game.lesson;
    background(i, t * 8, 0);
    box(0, 0, w, h, 0x94041829);
    panel(cx, cy, 736, 426, 0xf9092237, 0xff6598a1);
    label("航海手册    /    0" + (i + 1), cx, cy - 171, 18, GOLD);
    label("×", cx + 324, cy - 174, 31, GREY);
    line(cx - 320, cy - 140, cx + 320, cy - 140, 1, EDGE);
    double x = cx - 210, y = cy - 12;
    s.image(i + 1, 50, 60, 210, 210, x - 110, y - 110, 220, 220);
    if (i == 0) {
      double a = t * 1.4;
      ship(0, x, y - 12, a, 1.65);
      arrow(x + cos(a) * 64, y - 12 + sin(a) * 64, a, FOAM);
      ring(x, y + 65, 29, 2, ICE);
      dot(x + cos(a) * 17, y + 65 + sin(a) * 17, 12, FOAM);
    } else if (i == 1) {
      ship(0, x - 64, y + 18, -PI / 2, 1.2);
      ship(1, x + 62, y + 18, PI / 2, 1.2);
      reticle(x + 62, y + 18, 39);
      for (int j = -1; j <= 1; j++) dot(x - 45 + 90 * (t % 1), y + 18 + j * 9, 4, GOLD);
    } else {
      ring(x - 17, y + 25, 45, 3, RED);
      ring(x - 17, y + 25, 44 * (1 - t % 1), 2, RED);
      ship(0, x - 17, y + 45 - (t % 2) * 60, -PI / 2, 1.4);
      kit(x + 64, y - 56);
    }
    x = cx + 119;
    label(GUIDE[i][0], x, cy - 94, 27, ICE);
    for (int j = 1; j <= 4; j++) note(GUIDE[i][j], x, cy - 72 + j * 39, 17, j == 4 ? FOAM : ICE);
    button(cx - 220, cy + 149, 166, 54, i == 0 ? "返回" : "上一页", false);
    button(cx + 216, cy + 149, 180, 54, i < 2 ? "下一页" : game.autoStart ? "进入浅湾" : "完成", true);
    for (int j = 0; j < 3; j++) dot(cx + (j - 1) * 20, cy + 148, 5, i == j ? GOLD : EDGE);
  }

  void pauseMenu() {
    box(0, 0, w, h, 0x96020e1d);
    panel(cx, cy, 386, 434, NAVY, EDGE);
    label("航行暂停", cx, cy - 157, 32, ICE);
    note(NAMES[game.chapter] + "   ·   " + GOALS[game.chapter], cx, cy - 104, 17, GREY);
    String[] actions = {"继续航行", "航海手册", "重新挑战", "选择海域"};
    for (int j = 0; j < 4; j++) button(cx, cy - 40 + 64 * j, 258, 52, actions[j], j == 0);
  }

  void results() {
    Battle b = game.battle;
    boolean lost = b.player.hp <= 0, finale = !lost && b.level == 2;
    box(0, 0, w, h, 0x9503182a);
    panel(cx, cy, 590, 428, 0xf8092237, lost ? RED : GOLD);
    label("0" + (b.level + 1) + "    /    " + NAMES[b.level], cx, cy - 172, 18, GREY);
    label(lost ? "战舰沉没" : finale ? "航线夺回 · 全部通关" : "海域肃清", cx, cy - 116, 37, lost ? RED : GOLD);
    if (lost) note("绕着敌舰航行并持续开炮，冲刺可躲避伤害", cx, cy - 56, 19, ICE);
    else stars(cx, cy - 56, b.stars(), 21);
    line(cx - 245, cy - 15, cx + 245, cy - 15, 1, EDGE);
    label("击沉  " + (b.count - b.enemies.size()) + " / " + b.count, cx - 168, cy + 26, 20, ICE);
    label("耐久  " + b.player.hp, cx, cy + 26, 20, ICE);
    label("用时  " + (int) ceil(b.time) + " 秒", cx + 166, cy + 26, 20, ICE);
    note(
        finale
            ? "三个海域均已解放    ·    最佳勋章  " + (game.stars[0] + game.stars[1] + game.stars[2]) + " / 9"
            : "勋章条件    全歼敌舰   /   耐久 ≥ 60   /   " + PAR[b.level] + " 秒内完成",
        cx,
        cy + 76,
        17,
        GREY);
    button(cx - 126, cy + 142, 222, 54, "选择海域", false);
    button(cx + 126, cy + 142, 222, 54, lost ? "再试一次" : finale ? "返回港口" : "下一关   〉", true);
  }

  void arrow(double x, double y, double a, int color) {
    for (int j = -1; j <= 1; j += 2)
      line(x, y, x - 14 * cos(a + j * .59), y - 14 * sin(a + j * .59), 4, color);
  }

  void reticle(double x, double y, double r) {
    ring(x, y, r, 1.6, GOLD);
    for (int i = 0; i < 4; i++) {
      double a = i * PI / 2;
      line(
          x + (r - 6) * cos(a),
          y + (r - 6) * sin(a),
          x + (r + 6) * cos(a),
          y + (r + 6) * sin(a),
          3,
          GOLD);
    }
  }

  void kit(double x, double y) {
    panel(x, y, 32, 32, 0xff117956, FOAM);
    box(x - 3, y - 10, 6, 20, ICE);
    box(x - 10, y - 3, 20, 6, ICE);
  }

  void wake(Body b, double ox, double oy, boolean night) {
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
        double dx = sin(game.battle.time * 5 + j * 54) * 7;
        box(x + dx - 11, y + 9 + j * 3, 23 - j, 2, ((118 - j * 9) << 24) | 0xffb547);
      }
      dot(x, y, 18, 0x23ffb533);
      dot(x, y, 10, 0x50ffa344);
      dot(x, y, 4, GOLD);
    }
  }

  void sea(boolean active) {
    Battle b = game.battle;
    Body p = b.player;
    double u = cx + sin(b.time * 131) * b.shake, v = cy + cos(b.time * 103) * b.shake;
    double ox = u - p.x, oy = v - p.y;
    background(b.level, -ox + b.time * 2, -oy + b.time * 4);
    if (b.level < 2) {
      // A small shoal moves independently of the sea floor.
      double fishX = ((ox + b.time * 41) % (w + 140) + w + 140) % (w + 140) - 70;
      double fishY = ((oy + sin(b.time * .61) * 25) % (h + 100) + h + 100) % (h + 100) - 50;
      for (int i = 0; i < 9; i++) {
        double x = fishX + sin(i * 13.5) * 44, y = fishY + cos(i * 41) * 24;
        double tail = y + sin(b.time * 8 + i) * 2;
        line(x - 5, y, x + 6, y, 4, 0x61062f4b);
        line(x - 4, y, x - 10, tail - 3, 2, 0x61062f4b);
        line(x - 4, y, x - 10, tail + 3, 2, 0x61062f4b);
      }
    }
    for (int i = 0; i < 108; i++) {
      double x = ((i * 329.1 + ox) % w + w) % w, y = ((i * 97.18 + oy) % h + h) % h;
      double r = sin(i * 348. + b.time * 2.6) * 3;
      if (r > 0) {
        line(x - r * 2, y, x + r * 2, y, 1.5, 0x9fe6ffff);
        line(x, y - r, x, y + r, 1, 0x93ffffff);
      }
    }
    wake(p, ox, oy, b.level > 0);
    for (Body e : b.enemies) wake(e, ox, oy, b.level > 0);
    for (Body k : b.kits) kit(ox + k.x, oy + k.y + sin(b.time * 4) * 3);
    if (b.level == 2) {
      double x = ox + b.stormX, y = oy + b.stormY;
      if (b.stormTimer < 1.6) {
        dot(x, y, 67, 0x55ee343d);
        ring(x, y, 67, 3, RED);
        ring(x, y, b.stormTimer * 41, 2, ICE);
        label("落雷", x, y - 84, 18, ICE);
      }
      if (b.lightning > 0) {
        box(0, 0, w, h, 0x3c96ecff);
        for (int j = 0; j < 22; j++) {
          double x2 = x + sin(j * 222 + b.ticks) * 21;
          line(x, y, x2, y - 32, 12, 0x8842baff);
          line(x, y, x2, y - 32, 4, ICE);
          x = x2;
          y -= 32;
        }
        ring(ox + b.stormX, oy + b.stormY, 67, 4, ICE);
      }
    }
    for (Speck q : b.spray)
      if (q.life > 0) {
        double f = q.life / q.total;
        box(ox + q.x, oy + q.y, q.size * f + 1, q.size * f + 1, ((int) (f * 230) << 24) | q.color);
      }
    for (Body e : b.enemies)
      if (e.warning > 0) {
        double x = ox + e.x, y = oy + e.y;
        double a = e.aim;
        line(x, y, x + cos(a) * 520, y + sin(a) * 520, 3, 0xd6ff4848);
        for (int j = -1; j <= 1; j += 2) {
          double f = a + j * (e.kind == 2 ? .32 : .115);
          line(x, y, x + cos(f) * 520, y + sin(f) * 520, 1, 0xaaff6962);
        }
      }
    for (Body e : b.enemies) {
      double x = ox + e.x, y = oy + e.y;
      double size = e.kind == 2 ? 1.67 : 1.14;
      if (x < 25 || y < 25 || x > w - 25 || y > h - 25) {
        double a = p.bearing(e);
        double r = min((cx - 43) / abs(cos(a)), (cy - 97) / abs(sin(a)));
        double ax = cx + cos(a) * r, ay = cy + sin(a) * r;
        dot(ax, ay, 17, 0xbb061b2c);
        arrow(ax + cos(a) * 8, ay + sin(a) * 8, a, RED);
      }
      dot(x + 4, y + 7, 20 * size, 0x38102845);
      ship(e.kind, x, y, e.angle, size);
      if (e.flash > 0) dot(x, y, 16, 0x8affcf75);
      if (e == b.target) reticle(x, y, 35 * size);
      double a = 53 * size, yy = y - 51 * size;
      if (yy < 96) yy = y + 43 * size + 15;
      box(x - a / 2 - 2, yy - 2, a + 4, 10, INK);
      box(x - a / 2, yy, a * e.hp / e.maxHp, 6, RED);
      if (e.kind == 2 || e.warning > 0) {
        panel(x, yy - 17, 60, 24, INK, e.warning > 0 ? RED : GOLD);
        label(e.warning > 0 ? "齐射 !" : "旗舰", x, yy - 17, 14, ICE);
      }
    }
    dot(u + 3, v + 6, 29, 0x4417283c);
    if (b.dash > 0) {
      dot(u, v, 48, 0x567afffa);
      ring(u, v, 48, 3, FOAM);
    }
    ship(0, u, v, p.angle, 1.43);
    arrow(u + cos(p.angle) * 60, v + sin(p.angle) * 60, p.angle, FOAM);
    if (b.repair > 0) label("耐久 +25", u, v - 82, 19, FOAM);
    for (Shot q : b.shots) {
      double x = ox + q.x, y = oy + q.y;
      line(x, y, x - q.vx * .047, y - q.vy * .047, 4, q.hostile ? 0xccff7758 : 0xbaefffff);
      dot(x, y, q.hostile ? 8 : 5, q.hostile ? RED : INK);
      dot(x, y, q.hostile ? 5 : 3, q.hostile ? INK : GOLD);
    }
    if (b.level == 2)
      for (int i = 0; i < 142; i++) {
        double x = ((i * 375.3 + i * i * 7.23 + b.time * (175 + i % 7 * 5)) % w),
            y = ((i * 173.73 + i * i * 3.89 + b.time * (482 + i % 7 * 13)) % h);
        line(x, y, x + 5, y + 14, 1.4, 0x58b8e4fa);
      }
    if (p.flash > 0) {
      s.shade(0, 0, w, h * .25, 0x98ff3e24, 0x00ff4826, true);
      s.shade(0, h * .75, w, h * .25, 0x00ff4826, 0x98ff3e24, true);
    }
    if (active) hud(b);
  }

  void hud(Battle b) {
    panel(132, 43, 224, 54, 0xd7061d32, EDGE);
    label("耐久", 53, 43, 17, ICE);
    box(82, 36, 110, 14, 0xff34485a);
    box(82, 36, b.player.hp * 1.1, 14, b.player.hp > 30 ? FOAM : RED);
    for (int j = 1; j < 5; j++) box(82 + 22 * j, 36, 2, 14, INK);
    label("" + b.player.hp, 216, 43, 17, ICE);
    boolean contested = false;
    for (Body e : b.enemies)
      if (abs(e.x - b.player.x) < 165 && e.y - b.player.y < 110 - cy && e.y - b.player.y > -cy - 25)
        contested = true;
    double statusY = 43;
    if (contested) {
      box(cx - 134, 19, 268, 48, 0x46061d32);
    } else panel(cx, statusY, 268, 54, 0xd7061d32, EDGE);
    label("0" + (b.level + 1) + "   " + NAMES[b.level], cx - 56, statusY, 18, ICE);
    label("击沉  " + (b.count - b.enemies.size()) + "/" + b.count, cx + 72, statusY, 17, GOLD);
    panel(w - 50, 43, 56, 50, 0xd7061d32, EDGE);
    box(w - 60, 33, 6, 20, ICE);
    box(w - 46, 33, 6, 20, ICE);
    panel(w - 139, 43, 98, 48, 0xd7061d32, EDGE);
    label(
        ((int) b.time) + " / " + PAR[b.level] + " s",
        w - 139,
        43,
        16,
        b.time > PAR[b.level] ? GREY : GOLD);
    double x = 110, y = h - 105;
    dot(x, y, 76, 0x80072139);
    ring(x, y, 76, 2, 0x9bceffff);
    ring(x, y, 57, 1, 0x79b2e9f8);
    for (int i = 0; i < 4; i++) {
      double a = i * PI / 2;
      arrow(x + cos(a) * 64, y + sin(a) * 64, a, 0xacdaffff);
    }
    dot(x + game.dx * 53, y + game.dy * 53, 30, 0xc63e98a9);
    ring(x + game.dx * 53, y + game.dy * 53, 30, 3, ICE);
    x = w - 98;
    y = h - 99;
    boolean ready = b.player.cd <= 0;
    dot(x, y, 70, 0xcc04192c);
    ring(x, y, 66, 3, ready ? GOLD : GREY);
    dot(x, y, 58, ready ? 0xe3ae4328 : 0xdc193a50);
    if (!ready) progress(x, y, 61, 1 - b.player.cd / RELOAD, GOLD);
    dot(x - 10, y - 11, 9, INK);
    dot(x + 10, y - 11, 9, INK);
    dot(x, y - 27, 9, INK);
    dot(x - 13, y - 14, 3, GREY);
    dot(x + 7, y - 14, 3, GREY);
    dot(x - 3, y - 30, 3, GREY);
    label(ready ? "开炮" : "装填", x, y + 23, 22, ICE);
    x = w - 224;
    y = h - 77;
    dot(x, y, 48, 0xcc04192c);
    ring(x, y, 44, 2, b.dashCd > 0 ? EDGE : FOAM);
    progress(x, y, 41, 1 - b.dashCd / DASH_CD, FOAM);
    if (b.dashCd > 0) label("" + (int) ceil(b.dashCd), x, y - 12, 19, FOAM);
    else {
      arrow(x + 2, y - 12, 0, FOAM);
      arrow(x + 14, y - 12, 0, FOAM);
    }
    label("冲刺", x, y + 14, 17, ICE);
    if (b.ended) return;
    String hint = null;
    if (b.time < 4) hint = b.level == 0 ? "长按开炮  ·  拖动摇杆躲避红线" : GOALS[b.level];
    else if (b.target == null) hint = "松开摇杆，按住开炮自动追击";
    else if (game.trigger < 0 && !game.fireKey && b.salvos == 0) hint = "目标锁定  ·  按住开炮";
    for (Body e : b.enemies) {
      if (abs(e.x - b.player.x) < 206 && e.y - b.player.y > cy - 110 && e.y - b.player.y < cy + 90)
        hint = null;
    }
    if (hint != null) {
      panel(cx, h - 48, 306, 41, 0xda06192c, EDGE);
      label(hint, cx, h - 48, 17, ICE);
    }
  }

  void progress(double x, double y, double r, double f, int c) {
    for (int i = 0; i < 48 * f; i++) {
      double a = i * PI / 24 - PI / 2;
      line(x + r * cos(a), y + r * sin(a), x + r * cos(a + .132), y + r * sin(a + .132), 4, c);
    }
  }
}
