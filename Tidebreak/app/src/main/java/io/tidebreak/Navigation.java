package io.tidebreak;

import static io.tidebreak.Battle.*;
import static io.tidebreak.Renderer.*;
import static java.lang.Math.*;

/** North-up instrument. The viewport is the same camera transform as the playfield. */
final class Navigation {
  private static final int PURPLE = 0xffe6a6ff;
  private static final double UNIT = .069;
  private final Renderer r;
  private double x, y;
  private double best, tx, ty;
  private int tint;
  private double opacity;

  private void clearSight(double wx, double wy) {
    double dx = max(0, abs(r.ox + wx - x) - 86);
    double dy = max(0, abs(r.oy + wy - y) - 55);
    double factor = Battle.clamp((hypot(dx, dy) - 28) / 58, 0, 1);
    opacity = min(opacity, .12 + .88 * factor * factor * (3 - 2 * factor));
  }

  private int fade(int color) {
    return ((int) ((color >>> 24) * opacity) << 24) | (color & 0xffffff);
  }

  Navigation(Renderer renderer) {
    this.r = renderer;
  }

  void draw(Battle b) {
    x = r.w - 108;
    y = 144;
    Body player = b.player;
    opacity = 1;
    for (Body enemy : b.enemies) clearSight(enemy.x, enemy.y);
    for (Body boat : b.boats) clearSight(boat.x, boat.y);
    if (b.dive != null)
      for (Dive.Site site : b.dive.sites) if (!site.recovered) clearSight(site.x, site.y);
    if ((b.dive != null && b.dive.complete()) || (b.mission == Mission.RESCUE && b.boats.isEmpty()))
      clearSight(b.harbor.x, b.harbor.y);
    if (b.level == 2 && b.stormTimer < 1.6) clearSight(b.stormX, b.stormY);
    // One translucent fill keeps a ship visible below the chart, including on narrow displays.
    r.box(x - 84, y - 54, 168, 108, fade(r.game.contrast ? 0xff061728 : 0xe6042031));
    int frame = fade(0xc0578d9a);
    for (int i = -1; i <= 1; i += 2) {
      r.line(x - 82, y + i * 54, x + 82, y + i * 54, 2, frame);
      r.line(x + i * 84, y - 52, x + i * 84, y + 52, 2, frame);
    }
    for (int i = -1; i <= 1; i++) {
      r.line(x - 73, y + i * 22, x + 73, y + i * 22, 1, fade(0x3a62bac4));
      r.line(x + 36 * i, y - 44, x + 36 * i, y + 44, 1, fade(0x3a62bac4));
    }
    // Thin strokes mark the part of the sea in view, clipped to the navigable chart.
    double left = Battle.clamp(b.camera.x - r.cx, -WEST_EAST, WEST_EAST) * UNIT + x;
    double right = Battle.clamp(b.camera.x + r.cx, -WEST_EAST, WEST_EAST) * UNIT + x;
    double top = Battle.clamp(b.camera.y - r.cy, NORTH, SOUTH) * UNIT + y;
    double bottom = Battle.clamp(b.camera.y + r.cy, NORTH, SOUTH) * UNIT + y;
    r.box(left, top, right - left, bottom - top, fade(0x295de9e4));
    int edge = fade(0x9bb1e9eb);
    r.line(left, top, right, top, 1.2, edge);
    r.line(left, bottom, right, bottom, 1.2, edge);
    r.line(left, top, left, bottom, 1.2, edge);
    r.line(right, top, right, bottom, 1.2, edge);
    best = Double.POSITIVE_INFINITY;
    for (Body kit : b.kits) {
      double u = x + kit.x * UNIT, v = y + kit.y * UNIT;
      r.box(u - 3.5, v - 1, 7, 2, fade(0xff6dffaf));
      r.box(u - 1, v - 3.5, 2, 7, fade(0xff6dffaf));
    }
    for (Body e : b.enemies) {
      int col = e.kind == 2 ? PURPLE : RED;
      double u = x + e.x * UNIT, v = y + e.y * UNIT;
      r.dot(u, v, 4.8, fade(INK));
      r.dot(u, v, 3.4, fade(col));
      if (e.kind == 2) r.ring(u, v, 6, 1.3, fade(PURPLE));
      if (b.mission != Mission.RESCUE) consider(player, e.x, e.y, col);
    }
    if (b.mission == Mission.RESCUE || b.dive != null) {
      boolean ready = b.dive != null ? b.dive.complete() : b.boats.isEmpty();
      double u = x + b.harbor.x * UNIT, v = y + b.harbor.y * UNIT;
      r.box(u - 3.5, v - 3.5, 7, 7, ready ? fade(FOAM) : fade(0x9185a5bc));
      if (ready) consider(player, b.harbor.x, b.harbor.y, FOAM);
      for (Body skiff : b.boats) mark(player, skiff.x, skiff.y);
      if (b.dive != null)
        for (Dive.Site site : b.dive.sites) if (!site.recovered) mark(player, site.x, site.y);
    }
    double u = x + player.x * UNIT, v = y + player.y * UNIT;
    r.dot(u, v, 5.2, fade(INK));
    r.dot(u, v, 3.6, fade(FOAM));
    double c = cos(player.angle), s = sin(player.angle);
    r.line(u + c * 3, v + s * 3, u + c * 9, v + s * 9, 2.5, fade(FOAM));
    if (best < Double.POSITIVE_INFINITY && !b.ended) heading(b);
  }

  void mark(Body player, double tx, double ty) {
    r.diamond(x + tx * UNIT, y + ty * UNIT, 4.4, fade(GOLD));
    consider(player, tx, ty, GOLD);
  }

  void consider(Body player, double x, double y, int color) {
    double distance = hypot(x - player.x, y - player.y);
    if (distance < best) {
      best = distance;
      tx = x;
      ty = y;
      tint = color;
    }
  }

  private void heading(Battle b) {
    double sx = r.ox + tx, sy = r.oy + ty;

    boolean atWheel = !r.game.desktop && sy > r.h - 186 && (sx < 192 || sx > r.w - 208);
    if (!atWheel && sx > 35 && sx < r.w - 35 && sy > 85 && sy < r.h - 55) return;
    double u = r.ox + b.player.x, v = r.oy + b.player.y;
    double dx = sx - u, dy = sy - v;
    double angle = atan2(dy, dx);
    double fx = dx < 0 ? (u - 35) / -dx : (r.w - 35 - u) / max(.01, dx);
    double fy = dy < 0 ? (v - 104) / -dy : (r.h - 88 - v) / max(.01, dy);
    double t = min(1, min(fx, fy));
    if (u + t * dx > r.w - 205 && v + t * dy < 215 && dx > 0) t = min(t, (r.w - 216 - u) / dx);
    if (!r.game.desktop
        && (u + t * dx < 213 || u + t * dx > r.w - 299)
        && v + t * dy > r.h - 194
        && dy > 0) {
      t = min(t, (r.h - 200 - v) / dy);
    }
    double distance = max(82, t * best);
    double px = u + cos(angle) * distance, py = v + sin(angle) * distance;
    r.dot(px, py, 17, 0xdb021a2c);
    r.ring(px, py, 16, 1.7, tint);
    r.arrow(px + 6 * cos(angle), py + 6 * sin(angle), angle, tint);
  }
}
