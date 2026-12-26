package io.tidebreak;

import static io.tidebreak.Renderer.*;
import static java.lang.Math.*;

/** The chart, environmental clues and collection display for the optional night expedition. */
final class NightView {
  static void guide(Renderer r) {
    double cx = r.cx, cy = r.cy;
    r.background(Game.NIGHT, -cx, -cy);
    r.box(0, 0, r.w, r.h, 0x6803182a);
    r.panel(cx, cy, 736, 426, 0xf4092237, 0xff6598a1);
    r.label("夜航手册    /    萤潮寻宝", cx, cy - 171, 19, GOLD);
    r.label("×", cx + 324, cy - 174, 31, GREY);
    r.line(cx - 320, cy - 140, cx + 320, cy - 140, 1, EDGE);
    double x = cx - 205, y = cy - 12;
    r.s.image(Surface.MAPS[Game.NIGHT], 773, 832, 215, 192, x - 116, y - 108, 232, 216);
    r.ring(x + 22, y - 3, 62, 2, GOLD);
    r.progress(x + 22, y - 3, 66, (r.t % 2.4) / 2.4, FOAM);
    r.icon(3, x + 49, y - 8, 53);
    r.ship(0, x - 10, y + 3, 2.8, 1.4);
    x = cx + 123;
    r.label("在月光下打捞", x, cy - 94, 27, ICE);
    r.note(r.game.desktop ? "按方向键或 WASD，驶近金色浮标。" : "推动左摇杆，驶近金色浮标。", x, cy - 33, 17, ICE);
    r.note(r.game.desktop ? "松开方向键，在圈内停船约一秒。" : "松开左摇杆，在圈内停船约一秒。", x, cy + 6, 17, ICE);
    r.note("集齐三件宝物，再回到绿色灯塔圈。", x, cy + 45, 17, ICE);
    r.note("海图金点标出宝物，夜航没有时限。", x, cy + 84, 17, FOAM);
    r.button(cx - 220, cy + 149, 166, 54, "返回", false);
    r.icon(7, cx, cy + 148, 46);
    r.button(cx + 216, cy + 149, 180, 54, r.game.autoStart ? "开始夜航" : "继续", true);
  }

  static void moonlight(Renderer r, Battle b) {
    double time = b.time * (r.game.calm ? .5 : 1);
    for (int i = 0; i < 42; i++) {
      double dist = i / 42., f = sin(time * 1.9 + i * 13.48);
      double x = r.ox + 95 + cos(4 + 9.63 * i) * 27 + f * 9;
      double y = r.oy - 287 + round(7.7 * i + 1.8 * sin(time + i * 4.62));
      double width = round(12 + f * 8 + 9 * sin(i * 32.69));
      if (width < 2) continue;
      r.box(
          round(x - width / 2),
          y,
          width,
          1.6,
          ((int) ((1 - dist) * (89 + f * 60)) << 24) | 0xadeefe);
    }
  }

  static void buoys(Renderer r, Battle b) {
    for (Dive.Site point : b.dive.sites) {
      if (point.recovered) continue;
      double x = r.ox + point.x, y = r.oy + point.y;
      double k = Battle.clamp((155 - hypot(point.x - b.player.x, point.y - b.player.y)) / 92, 0, 1);
      double phase = b.time * 1.9 + point.icon;
      if (k > 0) {
        r.dot(x, y, Dive.DISTANCE, ((int) (k * 26) << 24) | 0xfed368);
        r.ring(x, y, Dive.DISTANCE, 1.7, ((int) (k * 234) << 24) | 0xffda79);
      }
      r.s.alpha(.46);
      r.s.image(8, 0, 0, 96, 96, x - 46, y - 62, 92, 92);
      r.s.alpha(1);
      double v = (phase * .28) % 1;
      r.ring(x, y + 7, 14 + 23 * v, 1.6, ((int) ((1 - v) * 138) << 24) | 0xffda79);
      r.icon(3, x, y - 6 + 1.7 * sin(phase), 43);
      r.diamond(x, y - 34, 5, GOLD);
    }
  }

  static void winch(Renderer r, Battle b) {
    for (Dive.Site point : b.dive.sites) {
      if (point.recovered && point.rise > 0) {
        double x = r.ox + point.x, y = r.oy + point.y;
        double f = 1 - point.rise / 1.4;
        double lift = y - max(18, min(y - 106, 31 + f * 43));
        r.s.alpha(min(1, point.rise * 3.3));
        r.s.image(8, 0, 0, 96, 96, x - 60, lift - 60, 120, 120);
        r.icon(point.icon, x, lift, 52);
        r.s.alpha(1);
      } else if (!point.recovered && point.progress > 0) {
        double x = r.ox + b.player.x, y = r.oy + b.player.y;
        r.ring(x, y, 51, 6, 0xb0081b37);
        r.progress(x, y, 51, point.progress, FOAM);
      }
    }
  }

  static void hud(Renderer r, Battle b) {
    r.panel(114, 43, 187, 55, 0xe4072032, EDGE);
    for (Dive.Site point : b.dive.sites) {
      double x = 56 + point.icon * 58;
      if (point.recovered) r.icon(point.icon, x, 43, 42);
      else {
        r.ring(x, 43, 18, 1.5, EDGE);
        r.diamond(x, 43, 5, GREY);
      }
    }
    r.panel(r.cx, 43, 274, 54, 0xe4072032, EDGE);
    r.icon(7, r.cx - 108, 42, 38);
    r.label(b.mission.name, r.cx - 46, 43, 18, ICE);
    r.label(b.mission.status(b), r.cx + 74, 43, 17, GOLD);
    r.pauseButton();
    if (!r.game.desktop) r.wheel(110, r.h - 105, r.game.dx, r.game.dy, FOAM, false);
    r.boostButton(b);
    if (b.ended) return;
    String tip = null;
    if (b.messageTime > 0) tip = b.message;
    else if (b.dive.complete()) tip = "驶入灯塔周围的绿色港区";
    else if (b.dive.waiting) tip = r.game.desktop ? "松开方向键，在圈内停船" : "松开左摇杆，在圈内停船";
    else if (b.time < 5) tip = b.mission.hint;
    if (tip != null) r.tip(tip);
  }

  static void results(Renderer r) {
    double cx = r.cx, cy = r.cy;
    r.box(0, 0, r.w, r.h, 0x8003172d);
    r.panel(cx, cy, 590, 428, 0xf5092237, GOLD);
    r.label("萤潮寻宝    /    第 " + r.game.dives + " 次返港", cx, cy - 167, 18, GREY);
    r.label("满载而归", cx, cy - 113, 39, GOLD);
    for (int i = 0; i < Dive.NAMES.length; i++) {
      double x = cx + (i - 1) * 168;
      r.panel(x, cy + 14, 146, 140, 0xb8113846, EDGE);
      r.icon(i, x, cy - 6, 75);
      r.label(Dive.NAMES[i], x, cy + 51, 17, ICE);
    }
    r.button(cx - 126, cy + 142, 222, 54, "返回港口", false);
    r.button(cx + 126, cy + 142, 222, 54, "再航一次", true);
  }
}
