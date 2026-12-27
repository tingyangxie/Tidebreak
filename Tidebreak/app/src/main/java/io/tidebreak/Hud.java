package io.tidebreak;

import static io.tidebreak.Battle.*;
import static io.tidebreak.Renderer.*;
import static io.tidebreak.Ui.*;
import static java.lang.Math.*;

/** Read left to right: hull or inventory, current objective, clock and pause. */
final class Hud {
  final Renderer r;
  final Game g;
  final Ui u;

  Hud(Renderer r) {
    this.r = r;
    g = r.game;
    u = r.ui;
  }

  String t(Words key) {
    return g.t(key);
  }

  void instrument(double x, double y, double w, double h) {
    int stroke = g.contrast ? 0xff97d8e1 : 0xb45a9ba8;
    int fill = g.contrast ? INK_BLUE : 0xe3081d30;
    r.box(x - w / 2 + 6, y - h / 2, w - 12, 2, stroke);
    r.box(x - w / 2 + 6, y + h / 2 - 2, w - 12, 2, stroke);
    for (int sign = -1; sign <= 1; sign += 2) {
      r.box(x + sign * (w / 2 - 1) - 1, y - h / 2 + 6, 2, h - 12, stroke);
      for (int side = -1; side <= 1; side += 2)
        r.box(x + sign * (w / 2 - 4) - 2, y + side * (h / 2 - 4) - 2, 4, 4, stroke);
    }
    u.slab(x, y, w - 4, h - 4, 4, fill);
  }

  void draw(Battle b) {
    double w = r.w, h = r.h, x = r.cx, y = 48;
    boolean night = b.dive != null;
    instrument(128, y, 208, 56);
    if (night) {
      for (int i = 0; i < 3; i++) r.menus.relic(i, 68 + i * 60, y, 40);
    } else {
      int hp = b.player.hp, ink = hp > 30 ? MINT : RED;
      u.glyph(SHIELD, 50, y, 34);
      u.left(t(Words.HULL), 76, y - 11, META, ICE, true, 72);
      u.right("" + hp, 214, y - 12, ACTION, ink, true, 60);
      for (int i = 0; i < 10; i++) {
        r.box(76 + i * 14, y + 5, 12, 10, 0xff345067);
        double part = Battle.clamp((hp - i * 10) / 10., 0, 1);
        if (part > 0) r.box(76 + i * 14, y + 5, 12 * part, 10, ink);
      }
    }
    instrument(x, y, 328, 56);
    u.glyph(night ? LANTERN : FLAG, x - 137, y, 30);
    u.txt(t(b.mission.name), x - 53, y - 1, ACTION, ICE, true, 126);
    r.box(x + 20, y - 14, 2, 28, RAIL);
    u.txt(status(b), x + 91, y - 1, BODY, SUN, true, 122);
    if (!night) {
      instrument(w - 164, y, 152, 56);
      u.glyph(CLOCK, w - 216, y, 26);
      String value = time((int) b.time) + " / " + time(b.mission.par);
      u.txt(value, w - 150, y - 1, META, b.time > b.mission.par ? DIM : ICE, true, 108);
    }
    instrument(w - 48, y, 56, 56);
    u.glyph(PAUSE, w - 48, y, 28);
    if (!g.desktop) r.wheel(110, h - 105, g.dx, g.dy, FOAM, false);
    if (!night) weapon(b);
    boost(b);
    if (!b.ended) tip(b);
  }

  String status(Battle b) {
    switch (b.mission) {
      case REEF:
        return t(Words.STRIKE) + "  " + (1 - b.enemies.size()) + "/1";
      case RESCUE:
        return b.boats.isEmpty()
            ? t(Words.RETURN)
            : t(Words.RESCUE) + "  " + (2 - b.boats.size()) + "/2";
      case FLAGSHIP:
        return b.mission.won(b)
            ? t(Words.FALLEN)
            : b.armor() == 0 ? t(Words.EXPOSED) : t(Words.ARMOR) + "  " + b.armor() + "%";
      default:
        return b.dive.complete()
            ? t(Words.RETURN)
            : t(Words.TREASURE) + "  " + b.dive.collected + "/3";
    }
  }

  void weapon(Battle b) {
    boolean ready = b.focus >= FOCUS_TIME && b.player.cd <= 0;
    int tint = ready ? SUN : ICE;
    double w = r.w, h = r.h;
    if (!g.desktop) {
      double x = w - 110, y = h - 105;
      r.wheel(x, y, g.aimX, g.aimY, tint, true);
      if (b.player.cd > 0) r.progress(x, y, 82, 1 - b.player.cd / RELOAD, RED);
      else if (b.aiming) r.progress(x, y, 82, b.focus / FOCUS_TIME, GOLD);
      Words msg =
          b.player.cd > 0
              ? Words.LOADING
              : g.centerTime >= 0
                  ? Words.CANCEL
                  : b.aiming
                      ? b.focus < MIN_DRAW ? Words.HOLD : Words.FIRE_NOW
                      : g.trigger >= 0 ? Words.CANCEL : Words.AIM_DRAG;
      u.slab(x, y + 83, 166, 28, 4, 0xd006192a);
      u.txt(t(msg), x, y + 82, META, tint, true, 152);
    } else {
      double x = w - 136, y = h - 48;
      instrument(x, y, 224, 56);
      u.glyph(TARGET, x - 86, y, 30);
      String msg =
          b.player.cd > 0
              ? t(Words.LOADING)
              : g.centerTime >= 0
                  ? t(Words.CANCEL)
                  : b.aiming
                      ? ready
                          ? t(Words.FIRE_NOW)
                          : t(Words.FOCUS) + "  " + (int) (100 * b.focus / FOCUS_TIME) + "%"
                      : t(Words.AIM_HOLD);
      u.txt(msg, x + 16, y - 2, BODY, tint, true, 172);
      if (b.aiming || b.player.cd > 0) {
        double f = b.player.cd > 0 ? 1 - b.player.cd / RELOAD : b.focus / FOCUS_TIME;
        r.box(x - 96, y + 15, 192, 4, RULE);
        r.box(x - 96, y + 15, 192 * f, 4, b.player.cd > 0 ? RED : SUN);
      }
      r.ring(g.mouseX, g.mouseY, 10, 2, INK);
      r.ring(g.mouseX, g.mouseY, 8, 1.6, tint);
    }
  }

  void boost(Battle b) {
    double x = g.boostX(), y = r.h - 72;
    r.dot(x, y, 44, 0xe1051d31);
    r.ring(x, y, 43, 2, b.dashCd > 0 ? RAIL : FOAM);
    r.progress(x, y, 38, 1 - b.dashCd / DASH_CD, FOAM);
    if (b.dashCd > 0) r.label("" + (int) ceil(b.dashCd), x, y - 11, ACTION, FOAM);
    else {
      r.arrow(x + 2, y - 11, 0, FOAM);
      r.arrow(x + 14, y - 11, 0, FOAM);
    }
    r.label(t(g.desktop ? Words.SPACE : Words.BOOST), x, y + 14, META, ICE);
  }

  void tip(Battle b) {
    String hint = null;
    int tint = ICE;
    if (b.waveNotice > 0) {
      hint = t(Words.INTERRUPT);
      tint = GOLD;
    } else if (b.messageTime > 0)
      hint = b.dive != null ? t(Words.FOUND) + "   " + t(b.message) : t(b.message);
    else if (b.dry > 0) hint = t(Words.EARLY);
    else if (b.repair > 0) {
      hint = t(Words.REPAIRED) + "  +25";
      tint = FOAM;
    } else if (b.dive != null && b.dive.complete()
        || b.mission == Mission.RESCUE && b.boats.isEmpty()) hint = t(Words.PORT_TIP);
    else if (b.dive != null && b.dive.waiting) hint = t(Words.STOP);
    else if (!g.tips) return;
    else if (b.level == 0 && b.salvos == 0 && b.time < 10)
      hint = t(b.aiming ? Words.AIM_MARK : g.desktop ? Words.MOUSE_TIP : Words.TOUCH_TIP);
    else if (b.time < 4) hint = t(b.mission.hint);
    else if (b.player.hp <= 35 && !b.kits.isEmpty() && !b.aiming) hint = t(Words.HELP);
    if (hint == null) return;
    double width = min(392, max(192, 8 * ceil((u.width(hint, META, true) + 48) / 8)));
    double right = g.desktop ? r.w - 260 : g.boostX() - 56;
    double x = min(r.cx, right - width * .5);
    double y = r.h - 36;
    u.slab(x, y, width, 40, 6, g.contrast ? INK_BLUE : 0xe606192c);
    r.box(x - width / 2 + 8, y - 10, 3, 20, tint == ICE ? MINT : tint);
    u.txt(hint, x + 3, y - 1, META, tint, true, width - 40);
  }
}
