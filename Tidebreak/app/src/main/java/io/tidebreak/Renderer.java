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
  double w, h, cx, cy, t, ox, oy;
  final Navigation navigation = new Navigation(this);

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
    double f = 1 - (game.clock - game.enteredAt) / .21;
    if (f > 0) box(0, 0, w, h, ((int) (f * f * 145) << 24) | 0x021a32);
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
    double residual = a - round(a * 32 / PI) * PI / 32;
    s.push(x, y, residual);
    s.image(0, k % 8 * 96, k / 8 * 96, 96, 96, -48 * scale, -55 * scale, 96 * scale, 96 * scale);
    double wind =
        game.page == Game.Page.HOME || game.page == Game.Page.CHART || game.page == Game.Page.GUIDE
            ? t
            : game.battle.time;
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

  void motionButton() {
    panel(w - 51, 43, 66, 46, 0xd5072135, 0xff83babc);
    label(game.sound ? "音效 开" : "音效 关", w - 51, 43, 15, ICE);
    panel(w - 165, 43, 133, 46, 0xf0072135, game.calm ? FOAM : GREY);
    label(game.calm ? "低动态  ·  开" : "低动态  ·  关", w - 165, 43, 16, game.calm ? FOAM : ICE);
  }

  void home() {
    s.image(4, 0, 0, 600, 270, 0, 0, w, h);
    double x = w * .27;
    s.shade(0, 0, w * .69, h, 0xff041729, 0x00041729, false);
    s.shade(0, 0, w * .60, h, 0xcb051c31, 0x00051c31, false);
    s.shade(0, h * .69, w, h * .31, 0x00061629, 0xb9061629, true);
    double px = w * .706, py = h * .826 + sin(t * 2) * (game.calm ? 1 : 4);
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
    button(x, cy + 46, 320, 60, game.unlocked == 0 ? "扬帆起航   〉" : "选择海域   〉", true);
    panel(x - 84, cy + 118, 152, 54, 0xff103d49, FOAM);
    icon(7, x - 139, cy + 117, 38);
    label("萤潮寻宝", x - 68, cy + 117, 20, ICE);
    button(x + 84, cy + 118, 152, 54, "航海手册", false);
    motionButton();
    int total = game.stars[0] + game.stars[1] + game.stars[2];
    label("航海勋章    " + total + " / 9", x, cy + 181, 16, GREY);
  }

  void chart() {
    background(0, -cx, -cy);
    box(0, 0, w, h, 0xaf04192c);
    label("〈 返回", 64, 45, 19, ICE);
    label("航海手册", w - 74, 45, 18, ICE);
    label("选择海域", cx, cy - 204, 34, ICE);
    note("巡逻艇拦截   /   海上救援   /   旗舰决战", cx, cy - 162, 17, GREY);
    for (int i = 0; i < 3; i++) {
      double x = cx + (i - 1) * 258, y = cy + 17;
      boolean locked = i > game.unlocked;
      panel(x, y, 234, 300, NAVY, locked ? EDGE : i == game.unlocked ? GOLD : FOAM);
      s.image(i + 1, 12, 12, 287, 159, x - 111, y - 144, 222, 130);
      double bob = sin(t * 2 + i) * (game.calm ? 1 : 3);
      if (i == 1) {
        s.image(9, 0, 0, 96, 96, x - 27, y - 135, 123, 123);
        s.image(9, 96, 0, 48, 48, x - 88, y - 95 + bob, 69, 69);
      } else ship(i == 2 ? 2 : 1, x, y - 62 + bob, 2.6, i == 2 ? 1.92 : 1.7);
      if (locked) box(x - 111, y - 144, 222, 130, 0x99081729);
      panel(x - 78, y - 119, 50, 32, INK, EDGE);
      label("0" + (i + 1), x - 78, y - 119, 17, GOLD);
      label(Mission.ALL[i].name, x, y + 17, 24, locked ? GREY : ICE);
      note(Mission.ALL[i].goal, x, y + 50, 16, GREY);
      stars(x, y + 82, game.stars[i], 12);
      label(
          locked ? "完成上一关解锁" : game.best[i] > 0 ? "最佳 " + game.best[i] + " 秒   ·   再战" : "出航   〉",
          x,
          y + 120,
          17,
          locked ? GREY : GOLD);
    }
    note("每关三枚勋章   ·   完成目标   /   剩余耐久 ≥ 60   /   达到目标时间", cx, cy + 211, 16, ICE);
  }

  static final String[][] GUIDE = {
    {"双手操舵", "左摇杆控制航向和速度，松开逐渐停船。", "拖动右摇杆选择炮口方向，松手发射。", "右摇杆拉回中心可以取消，双击左舵冲刺。", "依次完成拦截、救援与旗舰决战。"},
    {
      "蓄瞄与提前量",
      "按住至少 0.36 秒，松手打出三发。",
      "约两秒变金，全中造成 96 点基础伤害。",
      "金色扇区里仍有散布，近射更准。",
      "首关瞄准菱形，避开收窄的红色射界。"
    },
    {"踏浪与闪避", "白浪打断双方蓄瞄，按住可重新蓄瞄。", "冲刺能躲炮弹和落雷，仍会被浪打断。", "绿色补给修复 25 点，耐久归零可重试。", "右上角暂停，可调音效和低动态。"},
    {"看海图找航向", "海图白框是视野，青色箭头是你的船。", "先击沉红帆，下一关接两艘金色小艇。", "跟着青色路标返港，最后击沉紫帆旗舰。", "用时只影响勋章，超时仍能通关。"}
  };
  static final String[] DESKTOP = {
    "键鼠操舵",
    "按 WASD 或方向键掌舵，松开逐渐停船。",
    "移动鼠标，按住左键瞄准，松开发射。",
    "右键取消，空格或 Shift 冲刺，Esc 暂停。",
    "依次完成拦截、救援与旗舰决战。"
  };

  void guide() {
    int i = game.lesson;
    if (i == Game.NIGHT_LESSON) {
      NightView.guide(this);
      return;
    }
    int scene = i == 3 ? 1 : i;
    background(scene, -cx, -cy);
    box(0, 0, w, h, 0x94041829);
    panel(cx, cy, 736, 426, 0xf9092237, 0xff6598a1);
    label("航海手册    /    0" + (i + 1), cx, cy - 171, 18, GOLD);
    label("×", cx + 324, cy - 174, 31, GREY);
    line(cx - 320, cy - 140, cx + 320, cy - 140, 1, EDGE);
    double x = cx - 210, y = cy - 12;
    s.image(scene + 1, 50, 60, 210, 210, x - 110, y - 110, 220, 220);
    if (i == 0) {
      double a = t * 1.4;
      ship(0, x, y - 12, a, 1.65);
      arrow(x + cos(a) * 64, y - 12 + sin(a) * 64, a, FOAM);
      ring(x, y + 65, 29, 2, ICE);
      dot(x + cos(a) * 17, y + 65 + sin(a) * 17, 12, FOAM);
    } else if (i == 1) {
      double phase = t % 3.4;
      if (phase < 2.45) cone(x - 61, y + 12, 0, spread(phase), 151, false, phase > FOCUS_TIME);
      else
        for (int j = -1; j <= 1; j++)
          dot(x - 55 + min(114, (phase - 2.45) * 265), y + 12 + j * 3, 3, GOLD);
      ship(0, x - 62, y + 12, -PI / 2, 1.15);
      ship(1, x + 60, y + 12, PI / 2, 1.2);
      diamond(x + 57, y - 13, 7, GOLD);
    } else if (i == 2) {
      double sx = x - 110 + (t % 2) * 110;
      s.image(5, (int) (t * 9) % 8 * 128 + 61, 0, 40, 128, sx - 17, y - 106, 34, 212);
      ring(x - 17, y + 25, 45, 3, RED);
      ring(x - 17, y + 25, 44 * (1 - t % 1), 2, RED);
      ship(0, x - 17, y + 45 - (t % 2) * 60, -PI / 2, 1.4);
      kit(x + 64, y - 56);
    } else {
      panel(x, y, 212, 170, 0xed061e30, 0xff699ca5);
      for (int j = -2; j <= 2; j++) {
        line(x - 99, y + j * 30, x + 99, y + j * 30, 1, EDGE);
        line(x + 40 * j, y - 80, x + 40 * j, y + 80, 1, EDGE);
      }
      double a = t * .44, px = x + 42 * cos(a), py = y + 23 * sin(a);
      box(px - 41, py - 24, 82, 48, 0x3755e1e2);
      for (int side = -1; side <= 1; side += 2) {
        line(px - 41, py + side * 24, px + 41, py + side * 24, 1.5, ICE);
        line(px + side * 41, py - 24, px + side * 41, py + 24, 1.5, ICE);
      }
      dot(px, py, 6, FOAM);
      arrow(px - 13 * sin(a), py + 13 * cos(a), a + PI / 2, FOAM);
      diamond(x - 73, y - 47, 7, GOLD);
      diamond(x + 74, y + 53, 7, GOLD);
      dot(x - 68, y + 14, 5, RED);
      dot(x + 63, y - 43, 6, 0xffe6a6ff);
      ring(x + 63, y - 43, 10, 2, 0xffe6a6ff);
      box(x - 16, y + 56, 11, 11, FOAM);
    }
    x = cx + 119;
    String[] lesson = i == 0 && game.desktop ? DESKTOP : GUIDE[i];
    label(lesson[0], x, cy - 94, 27, ICE);
    for (int j = 1; j <= 4; j++) note(lesson[j], x, cy - 72 + j * 39, 17, j == 4 ? FOAM : ICE);
    button(cx - 220, cy + 149, 166, 54, i == 0 ? "返回" : "上一页", false);
    button(
        cx + 216,
        cy + 149,
        180,
        54,
        i + 1 < Game.LESSONS ? "下一页" : game.autoStart ? game.unlocked > 0 ? "选择海域" : "进入浅湾" : "完成",
        true);
    for (int j = 0; j < Game.LESSONS; j++)
      dot(cx + (j - (Game.LESSONS - 1) * .5) * 20, cy + 148, 5, i == j ? GOLD : EDGE);
  }

  void pauseMenu() {
    box(0, 0, w, h, 0x96020e1d);
    motionButton();
    panel(cx, cy, 386, 434, NAVY, EDGE);
    label("航行暂停", cx, cy - 157, 32, ICE);
    note(game.battle.mission.name + "   ·   " + game.battle.mission.goal, cx, cy - 104, 17, GREY);
    String[] actions = {
      "继续航行", "航海手册", game.night() ? "重新夜航" : "重新挑战", game.night() ? "返回港口" : "选择海域"
    };
    for (int j = 0; j < 4; j++) button(cx, cy - 40 + 64 * j, 258, 52, actions[j], j == 0);
  }

  void results() {
    if (game.night()) {
      NightView.results(this);
      return;
    }
    Battle b = game.battle;
    boolean lost = b.player.hp <= 0, finale = !lost && b.level == 2;
    box(0, 0, w, h, 0x9503182a);
    panel(cx, cy, 590, 428, 0xf8092237, lost ? RED : GOLD);
    label("0" + (b.level + 1) + "    /    " + b.mission.name, cx, cy - 172, 18, GREY);
    label(
        lost ? "战舰沉没" : finale ? "航线夺回 · 全部通关" : b.level == 1 ? "救援成功" : "拦截成功",
        cx,
        cy - 116,
        37,
        lost ? RED : GOLD);
    if (lost) note(b.mission.hint, cx, cy - 56, 19, ICE);
    else stars(cx, cy - 56, b.stars(), 21);
    line(cx - 245, cy - 15, cx + 245, cy - 15, 1, EDGE);
    label(
        b.level == 1 ? "救援  " + (2 - b.boats.size()) + " / 2" : "齐射  " + b.salvos + " 轮",
        cx - 168,
        cy + 26,
        20,
        ICE);
    label("耐久  " + b.player.hp, cx, cy + 26, 20, ICE);
    label("用时  " + (int) ceil(b.time) + " 秒", cx + 166, cy + 26, 20, ICE);
    note(
        finale
            ? "三个海域均已解放    ·    最佳勋章  " + (game.stars[0] + game.stars[1] + game.stars[2]) + " / 9"
            : "勋章条件    完成目标   /   耐久 ≥ 60   /   " + b.mission.par + " 秒内完成",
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
    ship(b.kind, 0, 0, b.angle, size);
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
      String caption = (b.volleyHits >= SHELLS ? "全中  " : "") + "−" + b.volleyDamage;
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
    Body p = b.player;
    ox = cx - b.camera.x;
    oy = cy - b.camera.y;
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
    if (b.mission == Mission.RESCUE || b.dive != null) rescue(b);
    if (b.dive != null) NightView.buoys(this, b);
    wake(p, ox, oy, b.level > 0 && b.dive == null);
    for (Body e : b.enemies) wake(e, ox, oy, b.level > 0);
    for (Body wreck : b.wrecks) {
      double x = ox + wreck.x, y = oy + wreck.y, f = wreck.sinkAge / .72;
      ring(x, y, 21 + 49 * f, 2, ((int) (185 * (1 - f)) << 24) | 0xc5ffff);
      s.alpha(1 - f * f);
      ship(
          wreck.kind,
          x,
          y + 14 * f,
          wreck.angle + .87 * f,
          (wreck.kind == 2 ? 1.67 : 1.26) * (1 - .53 * f));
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
    for (Body k : b.kits)
      if (!b.wrecks.contains(k) || k.sinkAge > .41) kit(ox + k.x, oy + k.y + sin(b.time * 4) * 3);
    if (b.level == 2) {
      double x = ox + b.stormX, y = oy + b.stormY;
      if (b.stormTimer < 1.6) {
        dot(x, y, 67, 0x55ee343d);
        ring(x, y, 67, 3, RED);
        ring(x, y, b.stormTimer * 41, 2, ICE);
        label("落雷", x, y - 84, 18, ICE);
      }
      if (b.lightning > 0) {
        if (!game.calm) {
          double f = b.lightning / .29;
          box(0, 0, w, h, ((int) (32 * f * f) << 24) | 0x96ecff);
        }
        for (int j = 0; j < 22; j++) {
          double x2 = x + sin(j * 222 + floor(b.time * 5)) * 21;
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
        cone(x, y, e.aim, b.enemySpread(e), 515, true, false);
      }
    if (b.aiming && game.centerTime < 0)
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
      // Avoid snapping the health bar from one side of a moving ship to the other.
      double a = 51 * size, yy = y - 43 * size - max(0, e.motion.height) * (game.calm ? .59 : 1);
      int color = e.kind == 2 ? 0xffda9aff : RED;
      box(x - a / 2 - 2, yy - 2, a + 4, 10, INK);
      box(x - a / 2, yy, a * e.hp / e.maxHp, 6, color);
      if (e.warning > 0) {
        double f = 1 - e.warning / warningTime(b.level);
        box(x - a / 2 - 2, yy + 7, a + 4, 5, INK);
        box(x - a / 2, yy + 8, a * f, 2.5, GOLD);
      }
      if (e.kind == 2 || e.warning > 0) {
        boolean nearBoost =
            !game.desktop && abs(yy - (h - 72)) < 60 && abs(x + a / 2 + 27 - game.boostX()) < 72;
        double side = x > w - 111 || nearBoost ? -1 : 1;
        double tx = x + side * (a / 2 + 27);
        panel(tx, yy + 3, 48, 23, INK, e.warning > 0 ? RED : color);
        label(e.warning > 0 ? "齐射" : "旗舰", tx, yy + 3, 14, ICE);
      }
    }

    if (b.dash > 0) {
      dot(u, v, 48, 0x567afffa);
      ring(u, v, 48, 3, FOAM);
    }
    if (p.hp > 0) vessel(p, u, v, 1.43, b.time);
    if (b.dive != null) NightView.winch(this, b);
    if (b.aiming && game.centerTime < 0) aimOverlay(b, ox, oy, u, v);
    if (!b.ended) arrow(u + cos(p.angle) * 60, v + sin(p.angle) * 60, p.angle, FOAM);

    for (Shot q : b.shots) {
      if (q.delay > 0) continue;
      double x = ox + q.x, y = oy + q.y;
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
    for (Body e : b.enemies) hitCaption(e);
    for (Body e : b.wrecks) hitCaption(e);
    if (p.flash > 0 && !game.calm) {
      s.shade(0, 0, w, h * .25, 0x4aff462c, 0x00ff4826, true);
      s.shade(0, h * .75, w, h * .25, 0x00ff4826, 0x4aff462c, true);
    }
    if (active) {
      navigation.draw(b);
      if (b.dive != null) NightView.hud(this, b);
      else hud(b);
    }
  }

  void hud(Battle b) {
    panel(132, 43, 224, 54, 0xd7061d32, EDGE);
    label("耐久", 53, 43, 17, ICE);
    box(82, 36, 110, 14, 0xff34485a);
    box(82, 36, b.player.hp * 1.1, 14, b.player.hp > 30 ? FOAM : RED);
    for (int j = 1; j < 5; j++) box(82 + 22 * j, 36, 2, 14, INK);
    label("" + b.player.hp, 216, 43, 17, ICE);
    panel(cx, 43, 294, 54, 0xef061d32, EDGE);
    label("0" + (b.level + 1) + "   " + b.mission.name, cx - 63, 43, 18, ICE);
    label(b.mission.status(b), cx + 78, 43, 17, GOLD);
    pauseButton();
    panel(w - 139, 43, 98, 48, 0xd7061d32, EDGE);
    label(
        ((int) b.time) + " / " + b.mission.par + " s",
        w - 139,
        43,
        16,
        b.time > b.mission.par ? GREY : GOLD);
    double x = w - 110, y = h - 105;
    boolean ready = b.focus >= FOCUS_TIME && b.player.cd <= 0;
    int tint = ready ? GOLD : ICE;
    if (!game.desktop) {
      wheel(110, y, game.dx, game.dy, FOAM, false);
      wheel(x, y, game.aimX, game.aimY, tint, true);
      if (b.player.cd > 0) progress(x, y, 82, 1 - b.player.cd / RELOAD, RED);
      else if (b.aiming) progress(x, y, 82, b.focus / FOCUS_TIME, GOLD);
      label(
          b.player.cd > 0
              ? "装填"
              : game.centerTime >= 0
                  ? "松手取消"
                  : b.aiming
                      ? ready ? "稳瞄 · 松手" : b.focus < MIN_DRAW ? "继续按住" : "松手发射"
                      : game.trigger >= 0 ? "松手取消" : "拖动瞄准",
          x,
          y + 90,
          15,
          ICE);
    } else {
      panel(w - 118, h - 47, 192, 48, 0xdb051929, EDGE);
      label(
          b.player.cd > 0
              ? "装填中"
              : b.aiming
                  ? ready ? "稳瞄  ·  松开发射" : "蓄瞄  " + (int) (100 * b.focus / FOCUS_TIME) + " %"
                  : "按住左键瞄准",
          w - 118,
          h - 48,
          18,
          tint);
      if (b.aiming) box(w - 206, h - 29, 176 * b.focus / FOCUS_TIME, 3, GOLD);
      else if (b.player.cd > 0) box(w - 206, h - 29, 176 * (1 - b.player.cd / RELOAD), 3, RED);
      ring(game.mouseX, game.mouseY, 10, 1.6, INK);
      ring(game.mouseX, game.mouseY, 8, 1.4, tint);
    }
    boostButton(b);
    if (b.ended) return;
    String hint = null;
    if (b.waveNotice > 0) hint = "浪击  ·  重新蓄瞄";
    else if (b.messageTime > 0) hint = b.message;
    else if (b.dry > 0) hint = "装填中  ·  可提前蓄瞄";
    else if (b.repair > 0) hint = "修复船体  +25";
    else if (b.level == 0 && b.salvos == 0 && b.time < 10)
      hint = b.aiming ? "对准菱形  ·  变金再松手" : game.desktop ? "按住鼠标左键  ·  变金再松手" : "拖动右摇杆  ·  变金再松手";
    else if (b.time < 4) hint = b.mission.hint;
    else if (b.level == 1 && b.boats.isEmpty()) hint = "驶入灯塔周围的绿色港区";
    else if (b.player.hp <= 35 && !b.kits.isEmpty() && !b.aiming) hint = "寻找海图上的绿色十字修船";
    if (hint != null) tip(hint);
  }

  void tip(String hint) {
    double hintX = cx - (game.desktop ? 0 : max(0, 453 - cx));
    panel(hintX, h - 28, 312, 38, 0xe006192c, EDGE);
    label(hint, hintX, h - 28, 16, ICE);
  }

  void pauseButton() {
    panel(w - 50, 43, 56, 50, 0xd7061d32, EDGE);
    box(w - 60, 33, 6, 20, ICE);
    box(w - 46, 33, 6, 20, ICE);
  }

  void boostButton(Battle b) {
    double x = game.boostX();
    double y = h - 72;
    dot(x, y, 45, 0xcc04192c);
    ring(x, y, 41, 2, b.dashCd > 0 ? EDGE : FOAM);
    progress(x, y, 38, 1 - b.dashCd / DASH_CD, FOAM);
    if (b.dashCd > 0) label("" + (int) ceil(b.dashCd), x, y - 12, 19, FOAM);
    else {
      arrow(x + 2, y - 12, 0, FOAM);
      arrow(x + 14, y - 12, 0, FOAM);
    }
    label(game.desktop ? "空格" : "冲刺", x, y + 14, 16, ICE);
  }

  void rescue(Battle b) {
    double x = ox + b.harbor.x, y = oy + b.harbor.y;
    boolean home = b.dive != null ? b.dive.complete() : b.boats.isEmpty();
    dot(x, y, 53, home ? 0x3525ffc0 : 0x210a1832);
    ring(x, y, 53, 2, home ? FOAM : 0x8297b5ba);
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
      dot(u, v, 47, 0x22ffc044);
      ring(u, v, 47, 1.7, GOLD);
      s.image(9, 96, 0, 48, 48, u - 30, v - 39 + sin(b.time * 2) * 2, 60, 60);
      diamond(u, v - 40, 6, GOLD);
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
