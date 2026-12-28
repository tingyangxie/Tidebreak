package io.tidebreak;

import static io.tidebreak.Layout.Action.*;
import static io.tidebreak.Renderer.*;
import static io.tidebreak.Ui.*;
import static java.lang.Math.*;

import io.tidebreak.Layout.Action;
import io.tidebreak.Layout.Slot;

/** Home port, course selection, guide and interruption screens. */
final class Menus {
  final Renderer r;
  final Ui u;
  final Layout l;
  final Game g;

  Menus(Renderer renderer) {
    r = renderer;
    g = r.game;
    l = g.layout;
    u = r.ui;
  }

  String t(Words key) {
    return g.t(key);
  }

  void backdrop(int region) {
    r.background(region, -r.cx, -r.cy);
    r.box(0, 0, r.w, r.h, 0xc1051728);
    r.s.shade(0, 0, r.w, r.h * .54, 0x97041426, 0x00041729, true);
    r.s.shade(0, r.h * .54, r.w, r.h * .46, 0x00041729, 0xc1041426, true);
  }

  void award(double x, double y) {
    u.slab(x, y, 112, 44, 6, 0xd8061c2d);
    u.glyph(MEDAL, x - 31, y, 28);
    r.label(g.medals() + " / 9", x + 14, y - 1, ACTION, CREAM);
  }

  double logoWidth() {
    return min(480, 4 * floor(g.w * .47 / 4));
  }

  void homeTitle() {
    double x = l.homeX, y = l.cy - 56;
    r.logo(x, l.cy - 138, logoWidth());
    if (!g.english) {
      r.callsign(x, y, 200, 0, 1);
      u.ornament(x - 143, y, 62);
      u.ornament(x + 143, y, 62);
    } else {
      u.glyph(COMPASS, x, y, 44);
      u.ornament(x - 86, y, 88);
      u.ornament(x + 86, y, 88);
    }
  }

  void home() {
    double x = l.homeX;
    homeTitle();
    double reveal = g.landfall < 0 ? 1 : Cinema.ease(g.clock - g.landfall, 0, .54);
    if (reveal < 1) r.s.opacity(reveal);
    award(80, 48);
    u.button(LANGUAGE, g.english ? t(Words.SWITCH) : "EN", GLOBE, false);
    u.button(SETTINGS, Words.SETTINGS, GEAR, false);
    u.button(SAIL, g.chartReady() ? Words.SELECT : Words.SAIL, ANCHOR, true);
    u.button(NIGHT, Words.MOON, LANTERN, false);
    u.button(GUIDE, Words.GUIDE, BOOK, false);
    if (l.get(FILMS).visible) {
      Slot films = l.get(FILMS);
      if (u.lit(FILMS)) u.slab(films.x, films.y, films.w, 44, 8, MID);
      String str = t(Words.INTRO);
      double len = u.width(str, BODY, true);
      u.glyph(FILM, x - len * .5 - 8, films.y, 24);
      r.label(str, x + 18, films.y - 1, BODY, u.lit(FILMS) ? GOLD : DIM);
    }
    if (reveal < 1) r.s.opacity(1);
  }

  void gallery() {
    backdrop(1);
    double x = r.cx, y = r.cy;
    Opening o = g.opening;
    u.button(BACK, Words.BACK, ARROW, false);
    u.button(LANGUAGE, g.english ? t(Words.SWITCH) : "EN", GLOBE, false);
    r.label(t(Words.INTRO), x, 46, TITLE, CREAM);
    for (int i = 0; i < Layout.FILM_OPTIONS.length; i++) {
      Action id = Layout.FILM_OPTIONS[i];
      Slot c = l.get(id);
      double py = c.y + (u.down(id) ? 4 : 0);
      boolean selected = i == o.style;
      int rim = u.lit(id) ? MINT : selected ? SUN : RAIL;
      u.frame(c.x, py, c.w, c.h, selected ? MID : CARD, rim);
      double left = c.left() + 8, top = py - c.h / 2 + 8;
      String title = t(Opening.NAMES[i]),
          style = t(Opening.STYLES[i]),
          length = time(Opening.LENGTH[i]);
      int ink = selected ? SUN : ICE;
      boolean feature = Opening.feature(i);
      if (feature) {
        r.cinema.poster(i, left, top, c.w - 16, 168);
        u.slab(left + 30, top + 24, 44, 30, 4, i == Opening.SHOWCASE ? MINT : SUN);
        u.glyph(i == Opening.SHOWCASE ? WHEEL : FILM, left + 30, top + 24, 24, 1);
        u.txt(title, c.x, py + 72, SUB, ink, true, c.w - 24);
        u.txt(style + "   ·   " + length, c.x, py + 106, BODY, DIM, false, c.w - 24);
      } else {
        double thumb = min(128, 96 + 4 * floor((c.w - 296) / 12));
        r.cinema.poster(i, left, top, thumb, 64);
        double start = left + thumb + 16;
        double available = c.w - thumb - 40;
        u.left(title, start, py - 14, ACTION, ink, true, available);
        u.left(style + "  ·  " + length, start, py + 14, META, DIM, false, available);
      }
      if (selected) {
        double check = feature ? c.x + c.w * .5 - 32 : left + 18;
        double v = top + (feature ? 24 : 18);
        r.dot(check, v, feature ? 18 : 14, INK);
        r.dot(check, v, feature ? 16 : 12, SUN);
        u.glyph(CHECK, check, v, feature ? 24 : 18, 1);
      }
    }
    Slot auto = l.get(AUTOPLAY);
    u.toggle(SCORE, Words.SCORE, o.music);
    u.toggle(AUTOPLAY, Words.AUTOPLAY, !g.calm && o.everyLaunch);
    u.left(
        t(g.calm ? Words.NO_AUTOPLAY : Words.SAVED_INTRO),
        auto.left() + 2,
        auto.y + 50,
        META,
        DIM,
        false,
        440);
    u.button(PREVIEW, Words.PREVIEW, PLAY, true);
  }

  void chart() {
    backdrop(0);
    double x = l.chartLeft, w = l.chartWidth, y = l.chartTop, h = l.chartHeight;
    u.button(BACK, Words.BACK, ARROW, false);
    u.button(GUIDE, Words.GUIDE, BOOK, false);
    r.label(t(Words.CHART_HEAD), r.cx, 46, TITLE, CREAM);
    u.frame(x + w / 2, y + h / 2, w, h, WELL, RAIL);
    r.s.image(Surface.ATLAS, 0, 0, 512, 336, x + 6, y + 6, w - 12, h - 12);
    for (int i = 1; i <= 2; i++) {
      Slot a = l.get(Layout.SEAS[i - 1]), b = l.get(Layout.SEAS[i]);
      for (int j = 1; j <= 18; j++) {
        double f = j / 19.,
            px = a.x + (b.x - a.x) * f,
            py = a.y - 20 + (b.y - a.y) * f - 24 * sin(PI * f);
        r.dot(px, py, 4.4, INK);
        r.dot(px, py, i <= g.unlocked ? 2.8 : 2.4, i <= g.unlocked ? SUN : DIM);
      }
    }
    for (int i = 0; i < 3; i++) {
      Action id = Layout.SEAS[i];
      Slot a = l.get(id);
      boolean selected = i == g.region, locked = i > g.unlocked;
      double px = a.x, py = a.y - 20;
      int outline = u.lit(id) ? MINT : selected ? SUN : locked ? RAIL : ICE;
      if (selected) r.ring(px, py, 35 + (g.calm ? 0 : 1.8 * sin(g.clock * 3)), 2, outline);
      r.dot(px, py + 3, 30, INK);
      r.dot(px, py, 29, outline);
      r.dot(px, py, 26, selected && !locked ? SUN : WELL);
      if (locked) u.glyph(LOCK, px, py, 28);
      else r.label(Ui.no(i), px, py - 1, SUB, selected ? INK : CREAM);
      u.slab(px, py + 54, 144, 36, 6, outline);
      u.slab(px, py + 54, 140, 32, 4, INK_BLUE);
      u.txt(t(Mission.ALL[i].name), px, py + 53, BODY, selected ? SUN : ICE, true, 128);
    }
    u.glyph(COMPASS, x + 38, y + 38, 52);
    int idx = g.region;
    Mission region = Mission.ALL[idx];
    double sx = l.sideX;
    u.frame(sx, y + h / 2, 304, h, CARD, BRASS);
    double imageH = h - 256;
    vista(idx, sx, y + imageH / 2 + 8, 288, imageH);
    u.slab(sx - 106, y + 32, 48, 32, 4, INK_BLUE);
    r.label(no(idx), sx - 106, y + 31, BODY, SUN);
    if (idx <= g.unlocked) {
      u.slab(sx + 84, y + 32, 96, 32, 4, 0xe2071b32);
      for (int j = 0; j < 3; j++)
        u.glyph(MEDAL, sx + 56 + j * 28, y + 32, 24, j < g.stars[idx] ? 0 : 2);
    }
    r.label(t(region.name), sx, y + h - 218, 28, CREAM);
    u.txt(t(region.goal), sx, y + h - 180, BODY, ICE, false, 272);
    u.seam(sx, y + h - 154, 256);
    stat(sx - 66, y + h - 122, t(Words.TIME_GOAL), Ui.time(region.par), SUN);
    stat(sx + 66, y + h - 122, t(Words.BEST), g.best[idx] > 0 ? Ui.time(g.best[idx]) : "—", MINT);
    r.box(sx - 1, y + h - 138, 2, 40, RULE);
    if (idx > g.unlocked) u.button(LAUNCH, Words.FUTURE, LOCK, false);
    else u.button(LAUNCH, g.best[idx] > 0 ? Words.PLAY_AGAIN : Words.START, SHIP, true);
    award(x + 68, y + h + 36);
    u.left(t(Words.CHART_CAPTION), x + 150, y + h + 35, META, DIM, false, w + 164);
  }

  void vista(int idx, double x, double y, double w, double h) {
    r.s.image(Surface.MAPS[idx], 45, 27, 403, 210, x - w / 2, y - h / 2, w, h);
    r.s.shade(x - w / 2, y - h / 2, w, h, 0x00102538, 0x70021226, true);
    double bob = sin(r.t * 1.8) * (g.calm ? .5 : 2.4);
    if (idx == 1) {
      r.s.image(9, 0, 0, 96, 96, x - 20, y - 60, 132, 132);
      r.s.image(9, 96, 0, 48, 48, x - 86, y - 34 + bob, 72, 72);
    } else if (idx == 3) {
      r.icon(3, x, y, 88);
    } else r.ship(idx == 2 ? 2 : 1, x, y + 20 + bob, 2.78, idx == 2 ? 1.98 : 1.84);
  }

  void stat(double x, double y, String caption, String value, int color) {
    r.note(caption, x, y - 6, META, DIM);
    r.label(value, x, y + 20, SUB, color);
  }

  void settings() {
    if (g.settingsFrom == Game.Page.PAUSED) {
      r.sea(false);
      u.dim();
    } else backdrop(0);
    double x = r.cx, y = r.cy;
    u.window(x, y, 696, 464);
    u.glyph(GEAR, x - 298, y - 188, 36);
    u.left(t(Words.SETTINGS), x - 266, y - 190, TITLE, CREAM, true, 390);
    u.button(Action.CLOSE, "", Ui.CLOSE, false);
    u.seam(x, y - 158, 616);
    r.box(x - 1, y - 140, 2, 284, RULE);
    u.toggle(MASTER, Words.MASTER, g.sound);
    for (Action lang : new Action[] {ZH, EN}) {
      boolean on = lang == EN ? g.english : !g.english;
      u.button(lang, lang == EN ? Words.ENGLISH : Words.CHINESE, -1, on);
    }
    volume(FX_LEVEL, g.fxVolume, t(Words.EFFECTS), ON);
    volume(SEA_LEVEL, g.seaVolume, t(Words.AMBIENT), WAVES);
    u.toggle(MOTION, Words.MOTION, g.calm);
    u.toggle(TIPS, Words.TIPS, g.tips);
    u.toggle(CONTRAST, Words.CONTRAST, g.contrast);
    u.seam(x, y + 160, 616);
    Action hot =
        g.hover != null
            ? g.hover
            : g.focus != null ? g.focus : g.clock < g.helpUntil ? g.recentSetting : null;
    Words msg =
        Layout.level(hot)
            ? (g.focus == hot ? Words.AUDIO_KEYS : Words.AUDIO_DRAG)
            : hot == MOTION
                ? Words.MOTION_SUB
                : hot == TIPS
                    ? Words.TIPS_SUB
                    : hot == CONTRAST ? Words.CONTRAST_SUB : Words.AUTO_SAVE;
    u.left(t(msg), x - 302, y + 194, META, DIM, false, 402);
    u.button(FILMS, Words.INTRO, FILM, false);
  }

  void volume(Action level, int amount, String title, int symbol) {
    boolean fx = level == FX_LEVEL;
    Action less = fx ? FX_LESS : SEA_LESS, more = fx ? FX_MORE : SEA_MORE;
    Slot a = l.get(less), b = l.get(more);
    Slot bar = l.get(level);
    double cx = bar.x, y = bar.y;
    u.glyph(g.sound ? symbol : OFF, a.left() + 14, y - 54, 26);
    u.left(title, a.left() + 36, y - 55, BODY, ICE, true, 172);
    u.right((20 * amount) + "%", b.x + 26, y - 55, BODY, g.sound ? MINT : DIM, true, 76);
    u.button(less, "−", -1, false);
    u.button(more, "+", -1, false);
    if (u.lit(level)) {
      u.slab(cx, y - 2, bar.w, 40, 4, u.down(level) ? SUN : MINT);
      u.slab(cx, y - 2, bar.w - 4, 36, 4, INK_BLUE);
    }
    for (int i = 0; i < 5; i++) {
      int color = amount > i ? (g.sound ? MINT : RAIL) : RULE;
      r.box(cx - 12 + (i - 2) * Layout.STEP, y - 10, 24, 16, color);
      r.box(cx - 12 + (i - 2) * Layout.STEP, y + 6, 24, 3, 0x88061529);
    }
  }

  void pause() {
    double x = r.cx, y = r.cy;
    u.dim();
    u.window(x, y, 656, 440);
    r.box(x - 1, y - 176, 2, 352, RULE);
    u.glyph(ANCHOR, x - 264, y - 172, 40);
    u.left(t(Words.PAUSED), x - 226, y - 174, 28, CREAM, true, 201);
    r.label(t(g.battle.mission.name), x - 160, y - 104, SUB, SUN);
    u.txt(t(g.battle.mission.goal), x - 160, y - 65, BODY, ICE, false, 264);
    u.seam(x - 160, y - 28, 244);
    if (g.night()) {
      for (int i = 0; i < 3; i++) relic(i, x - 244 + i * 84, y + 42, 54);
      u.txt(
          t(Words.TREASURE) + "  " + g.battle.dive.collected + "/3",
          x - 160,
          y + 108,
          BODY,
          MINT,
          true,
          240);
    } else {
      stat(x - 218, y + 22, t(Words.HULL), "" + g.battle.player.hp, MINT);
      stat(x - 98, y + 22, t(Words.TIME), time((int) g.battle.time), SUN);
      u.ornament(x - 160, y + 97, 128);
      u.txt(
          t(Words.TIME_GOAL) + "   " + time(g.battle.mission.par),
          x - 160,
          y + 146,
          BODY,
          DIM,
          false,
          240);
    }
    u.right(
        g.night()
            ? t(Words.PORT_COUNT) + "  " + g.dives
            : t(Words.CHAPTER) + "  " + no(g.chapter) + " / 03",
        x + 284,
        y - 174,
        BODY,
        MINT,
        true,
        196);
    u.button(RESUME, Words.CONTINUE, PLAY, true);
    u.button(GUIDE, Words.GUIDE, BOOK, false);
    u.button(SETTINGS, Words.SETTINGS, GEAR, false);
    u.button(RESTART, g.night() ? Words.NIGHT_AGAIN : Words.RESTART, RETRY, false);
    u.button(LEAVE, g.night() ? Words.HARBOR : Words.SELECT, Ui.ARROW, false);
  }

  void relic(int i, double x, double y, double size) {
    if (g.battle.dive.sites[i].recovered) r.icon(i, x, y, size);
    else {
      r.ring(x, y, size * .42, 2, RAIL);
      r.diamond(x, y, 6, DIM);
    }
  }

  void results() {
    Battle b = g.battle;
    double x = r.cx, y = r.cy;
    boolean lost = g.page == Game.Page.LOST, finale = g.page == Game.Page.COMPLETE;
    u.dim();
    u.window(x, y, 634, 448);
    String heading = g.night() ? t(Words.MOON) : no(b.level) + "   /   " + t(b.mission.name);
    r.label(heading, x, y - 180, BODY, MINT);
    u.txt(
        t(lost ? Words.DEFEAT : Words.WIN[b.level]),
        x,
        y - 126,
        DISPLAY,
        lost ? RED : SUN,
        true,
        560);
    if (g.night()) {
      for (int i = 0; i < 3; i++) {
        double px = x + (i - 1) * 168;
        u.slab(px, y - 10, 156, 126, 8, WELL);
        relic(i, px, y - 24, 72);
        u.txt(t(Dive.NAMES[i]), px, y + 26, BODY, ICE, true, 140);
      }
      r.note(t(Words.PORT_COUNT) + "   " + g.dives, x, y + 88, BODY, MINT);
    } else {
      if (lost) u.txt(t(b.mission.hint), x, y - 68, BODY, ICE, false, 550);
      else
        for (int i = 0; i < 3; i++)
          u.glyph(MEDAL, x + 56 * (i - 1), y - 65, i == 1 ? 54 : 46, i < b.stars() ? 0 : 2);
      u.seam(x, y - 22, 528);
      stat(
          x - 178,
          y + 14,
          t(b.level == 1 ? Words.SAVED : Words.VOLLEYS),
          b.level == 1 ? (2 - b.boats.size()) + "/2" : "" + b.salvos,
          ICE);
      stat(x, y + 14, t(Words.HULL), "" + b.player.hp, b.player.hp >= 60 ? MINT : ICE);
      stat(
          x + 178,
          y + 14,
          t(Words.TIME),
          time((int) ceil(b.time)),
          b.time <= b.mission.par ? SUN : ICE);
      if (finale)
        u.txt(
            t(Words.FINAL_GOAL) + "     /     " + t(Words.TROPHIES) + "   " + g.medals() + " / 9",
            x,
            y + 96,
            BODY,
            CREAM,
            true,
            540);
      else {
        medalGoal(x - 178, y + 92, t(Words.MEDAL_GOAL), !lost);
        medalGoal(x, y + 92, t(Words.MEDAL_HP), !lost && b.player.hp >= 60);
        medalGoal(
            x + 178,
            y + 92,
            t(Words.TIME_GOAL) + " " + time(b.mission.par),
            !lost && b.time <= b.mission.par);
      }
    }
    u.button(
        PRIMARY,
        g.night()
            ? Words.NIGHT_AGAIN
            : lost ? Words.RETRY : finale ? Words.HARBOR : Words.NEXT_LEVEL,
        lost ? RETRY : SHIP,
        true);
    u.button(SECONDARY, g.night() ? Words.HARBOR : Words.SELECT, COMPASS, false);
  }

  void medalGoal(double x, double y, String msg, boolean earned) {
    int size = META;
    double width = u.width(msg, size, false);
    u.glyph(MEDAL, x - width / 2 - 5, y, 22, earned ? 0 : 2);
    r.note(msg, x + 13, y - 1, size, earned ? CREAM : DIM);
  }

  void guide() {
    int idx = g.lesson;
    int scene = idx == 4 ? Game.NIGHT : idx == 3 ? 1 : idx;
    double x = r.cx, y = r.cy;
    backdrop(scene);
    u.window(x, y, 780, 456);
    u.glyph(idx == 4 ? LANTERN : BOOK, x - 338, y - 176, 36);
    u.left(t(idx == 4 ? Words.MOON : Words.GUIDE), x - 304, y - 177, SUB, CREAM, true, 370);
    if (idx != 4) u.right(no(idx) + "   /   04", x + 266, y - 178, BODY, MINT, true, 116);
    u.button(Action.CLOSE, "", Ui.CLOSE, false);
    u.seam(x, y - 136, 700);
    u.seam(x, y + 116, 700);
    illustration(idx, scene, x - 244, y + 4);
    u.left(t(Words.LESSONS[idx]), x - 102, y - 104, SUB, SUN, true, 438);
    Words[] body = Words.LESSON_TEXT[idx == 0 && g.desktop ? 5 : idx];
    for (int j = 0; j < 4; j++) {
      double lineY = y - 56 + j * 46;
      r.diamond(x - 95, lineY, 4, MINT);
      u.paragraph(t(body[j]), x - 76, lineY, 426);
    }
    u.button(PREVIOUS, idx == 0 || idx == 4 ? Words.BACK : Words.PREV, ARROW, false);
    Words next =
        idx < 3
            ? Words.NEXT
            : !g.autoStart
                ? Words.DONE
                : idx == 4 ? Words.NIGHT_START : g.unlocked > 0 ? Words.SELECT : Words.START;
    u.button(NEXT, next, idx < 3 ? PLAY : SHIP, true);
    if (idx == 4) u.ornament(x, y + 164, 112);
    else
      for (int i = 0; i < 4; i++) {
        double px = x + 28 * (i - 1.5);
        r.diamond(px, y + 164, 6, i == idx ? SUN : RAIL);
        if (i == idx) r.dot(px, y + 164, 3, GOLD);
      }
  }

  void illustration(int idx, int scene, double x, double y) {
    u.frame(x, y, 224, 192, WELL, RAIL);
    r.s.image(Surface.MAPS[scene], 308, 116, 246, 208, x - 106, y - 90, 212, 180);
    r.box(x - 106, y - 90, 212, 180, 0x5006152a);
    double t = g.calm ? 1.3 : r.t;
    if (idx == 0) {
      double a = t * .84;
      r.ship(0, x, y - 15, a, 1.84);
      r.arrow(x + cos(a) * 60, y - 15 + sin(a) * 60, a, FOAM);
      if (g.desktop) {
        for (int i = 0; i < 4; i++) {
          double keyX = x + (i == 0 ? 0 : (i - 2) * 36), keyY = y + 64 - (i == 0 ? 32 : 0);
          u.slab(keyX, keyY, 30, 28, 4, i == 0 ? MINT : WELL);
          r.label("WASD".substring(i, i + 1), keyX, keyY - 1, META, i == 0 ? INK : ICE);
        }
      } else {
        r.ring(x - 48, y + 42, 32, 2, FOAM);
        r.dot(x - 48 + cos(a) * 17, y + 42 + sin(a) * 17, 12, FOAM);
        r.ring(x + 48, y + 42, 32, 2, GOLD);
        u.glyph(TARGET, x + 48, y + 42, 32);
      }
    } else if (idx == 1) {
      double f = t % 3.44;
      if (f < 2.52) r.cone(x - 64, y + 5, 0, Battle.spread(f), 146, false, f >= Battle.FOCUS_TIME);
      else
        for (int i = 0; i < 3; i++) {
          double a = (f - 2.52) * 2.7 - i * .13;
          if (a > 0 && a < 1) r.dot(x - 57 + 116 * a, y + 5 + (i - 1) * 8 * a, 3, GOLD);
        }
      r.ship(0, x - 65, y + 5, -PI / 2, 1.36);
      r.ship(1, x + 60, y + 5, PI / 2, 1.34);
      r.diamond(x + 60, y - 24, 7, GOLD);
    } else if (idx == 2) {
      double phase = t % 2.5;
      r.ring(x - 8, y + 18, 48, 2, RED);
      r.ring(x - 8, y + 18, (1 - phase / 2.5) * 48, 2, RED);
      r.s.image(5, (int) (t * 9) % 8 * 128 + 61, 0, 40, 128, x - 106 + phase * 70, y - 90, 36, 180);
      r.ship(0, x - 19, y + 47 - phase * 32, -PI / 2, 1.42);
      r.kit(x + 60, y - 48);
    } else if (idx == 3) {
      double a = t * .44, px = x + 42 * cos(a), py = y + 24 * sin(a);
      r.box(px - 41, py - 24, 82, 48, 0x3755e1e2);
      for (int s = -1; s <= 1; s += 2) {
        r.line(px - 41, py + s * 24, px + 41, py + s * 24, 1.5, ICE);
        r.line(px + s * 41, py - 24, px + s * 41, py + 24, 1.5, ICE);
      }
      r.dot(px, py, 6, FOAM);
      r.arrow(px - 13 * sin(a), py + 13 * cos(a), a + PI / 2, FOAM);
      r.diamond(x - 73, y - 47, 7, GOLD);
      r.diamond(x + 74, y + 53, 7, GOLD);
      r.dot(x - 68, y + 14, 6, RED);
      r.dot(x + 63, y - 43, 6, 0xffe6a6ff);
      r.ring(x + 63, y - 43, 10, 2, 0xffe6a6ff);
      r.box(x - 16, y + 56, 11, 11, FOAM);
    } else {
      r.ring(x + 12, y, 62, 2, GOLD);
      r.progress(x + 12, y, 66, (t % 2.4) / 2.4, FOAM);
      r.icon(3, x + 38, y - 8, 54);
      r.ship(0, x - 18, y + 8, 2.8, 1.43);
    }
  }
}
