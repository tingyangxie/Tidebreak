package io.tidebreak;

import static io.tidebreak.Cinema.*;
import static io.tidebreak.Opening.FPS;
import static io.tidebreak.Showcase.*;
import static io.tidebreak.Surface.CROSSING;
import static java.lang.Math.*;

/** Under Sail cuts between four live sessions and the matching close-ups aboard ship. */
final class ShowcaseCamera {
  final Cinema c;
  final Renderer r;

  ShowcaseCamera(Cinema cinema) {
    c = cinema;
    r = c.r;
  }

  void poster(double t) {
    double w = c.w, h = c.h;
    r.background(0, -w / 2 - 36 * t, -h / 2);
    double u = w * .275, v = h * .674, x = .74 * w, y = .364 * h;
    double course = atan2(y - v, x - u);
    double range = hypot(y - v, x - u);
    double size = min(w / 188, h / 124);
    r.ship(2, x, y, course + 2.48, size);
    r.ship(0, u, v, course + .097 * sin(3.1 * t), size * 1.19);
    double f = (t * .69 + .57) % 1;
    for (int i = -1; i <= 1; i++) {
      double a = course + .064 * i, d = range * (.25 + .59 * f + .038 * i);
      double px = u + cos(a) * d, py = v + sin(a) * d;
      r.line(px, py, px - 56 * cos(a), py - 56 * sin(a), 8, 0xbdffdc8a);
      r.dot(px, py, 13, 0xff231d2e);
      r.dot(px, py, 8, 0xffffcb57);
    }
    c.edges(.35);
  }

  // Echo the deck tracers at the simulated projectile's position and velocity.
  void tracer(Battle.Shot q, double x, double y) {
    int glow = q.hostile ? 0xff632b : 0xffba43;
    for (int i = 3; i > 0; i--) {
      double tail = .027 * i;
      r.line(x, y, x - q.vx * tail, y - q.vy * tail, i * 1.7, tint(glow, .71 / i));
    }
    c.glow(x, y, 21, .62);
    r.dot(x, y, 5.2, 0xff000000 | glow);
    r.dot(x, y, 3, 0xfffff5ca);
  }

  // Hold the same aperture over the deck and live sea. Open it only when we land.
  double bars(double t) {
    return 1 - ease(t, 30.7, 33.3);
  }

  private double homeTime(double t) {
    // Join the lighthouse close-up late and settle on the menu's clock before the title.
    return t - 1.18 * (1 - ease(t, 30.5, 33.7));
  }

  void draw(double t) {
    int frame = c.o.frame;
    if (c.o.showcase.live != null) play(c.o.showcase.live, t);
    else if (frame < STORM) c.gale.departure(t, clock(t));
    else if (frame < NIGHT) c.gale.action.battle(t, clock(t));
    else c.gale.home(homeTime(t));
    c.edges(.34 * bars(t));
    if (abs(frame - REEF) < 60) sail(t - REEF / (double) FPS);
    if (abs(frame - RESCUE) < 74) greenSea(t - RESCUE / (double) FPS);
    if (abs(frame - SQUALL) < 72) squall(t - SQUALL / (double) FPS);
    if (frame >= Passage.SPRAY && frame < DECK + 52) c.gale.action.transitions(t, clock(t));
    if (abs(frame - NIGHT) < 130) sparks(t - NIGHT / (double) FPS);
    if (abs(frame - PORT) < 140) lantern(t - PORT / (double) FPS, homeTime(t));
  }

  private double clock(double t) {
    return c.calm ? t * .29 : t;
  }

  // Like Through the Gale, follow the action in world coordinates, independently of touch input.
  private void play(SeaReplay replay, double t) {
    Battle b = replay.sea;
    Battle.Body p = b.player;
    switch (b.mission) {
      case REEF:
        // Follow the first volley across the bay, then meet the white water at the blue bow.
        double hit = ease(t, 5.46, 6.24), breaker = ease(t, 6.28, 7.96);
        double focus = .40 + .14 * hit - .49 * breaker;
        c.live(
            mix(p.x, replay.first.x, focus),
            mix(p.y, replay.first.y, .45 + .05 * hit - .41 * breaker),
            1.81 + .78 * breaker,
            .04 + .12 * breaker);
        break;
      case RESCUE:
        // Keep the second skiff in view through the turn, then give the tow room to run.
        double turn = ease(t, 8.48, 9.94);
        c.live(p.x - 52 + 23 * turn, p.y + 14 - 26 * turn, 2.54 - .66 * turn, .085 - .14 * turn);
        double cloud = ease(t, 9.07, 11.47);
        c.veil(0x0a1c36, .43 * cloud);
        c.gale.haze(clock(t), c.h * .28, .33 * cloud);
        c.storm.rain(clock(t), .59 * cloud);
        break;
      case FLAGSHIP:
        // Widen for the dash. Push in along the return fire.
        Battle.Body e = replay.boss;
        double shot = ease(t, 19.4, 20.39), deck = ease(t, 20.42, 21.58);
        double weight = .45 + .082 * shot - .13 * deck;
        double zoom = 2.15 - .52 * ease(t, 17.1, 18.96) + .58 * deck;
        zoom = min(zoom, c.w * .93 / (abs(e.x - p.x) + 150));
        c.live(mix(p.x, e.x, weight), mix(p.y, e.y, weight), zoom, -.065 - .095 * shot);
        c.gale.haze(clock(t), c.h * .24, .26);
        c.storm.rain(clock(t), c.calm ? .27 : .64);
        break;
      case SALVAGE:
        // Rise with the crown, follow the wake and match the beacon to the harbor sky.
        double sail = ease(t, 27.8, 29.15), light = ease(t, 29.49, 30.48);
        double scale = c.calm ? 1.51 : 2.82 - 1.18 * sail + .87 * ease(t, 29.92, 30.49);
        double x = mix(p.x + 79 * sail, b.harbor.x - 9 - .183 * c.w / scale, light);
        double y = mix(p.y - 25 + 64 * sail, b.harbor.y - 48 + .088 * c.h / scale, light);
        c.live(x, y, scale, 0);
        lampX = c.cx + (b.harbor.x - 9 - x) * scale;
        lampY = c.cy + (b.harbor.y - 48 - y) * scale;
        break;
    }
  }

  private double lampX, lampY;

  // Sunlight on the main course. The near shrouds cross sooner than the canvas.
  private void sail(double u) {
    if (c.calm) {
      c.veil(0x244156, 1 - ease(abs(u), .035, .45));
      return;
    }
    double size = max(c.w / 502, c.h / 302);
    double x = c.cx - u * size * 1260;
    for (int j = 0; j < 2; j++) {
      double dx = x + (j == 0 ? -331 : 337) * size - u * size * 146;
      r.line(dx - 64, 0, dx + 94, c.h, 9, 0xff2e2731);
      r.line(dx - 62, 0, dx + 96, c.h, 2.3, 0xffffc56e);
    }
    c.s.push(x, c.cy, .087 + .05 * sin(4 * u));
    c.s.image(CROSSING, 0, 384, 768, 384, -size * 390, -size * 192, size * 768, size * 384);
    c.s.pop();
    c.glow(x - size * 269, c.h * (.45 + .44 * u), 136, .34 * (1 - ease(abs(u), .06, .57)));
  }

  private void greenSea(double u) {
    if (c.calm) {
      c.veil(0x0c5165, 1 - ease(abs(u), .05, .55));
      return;
    }
    double w = c.w, h = c.h;
    double y = h * (1.08 - 1.73 * ease(u, -.49, .07) - .57 * max(0, u));
    double wash = ease(u, -.26, -.024) * (1 - ease(u, .032, .68));
    if (wash > 0) {
      c.veil(0x09314c, wash);
      c.s.shade(0, 0, w, h, tint(0x268089, wash), tint(0x092447, wash), true);
      c.s.alpha(.55 * wash);
      c.s.image(
          7, 0, 0, 512, 512, -.06 * w + u * w * .043, -.52 * h + u * .31 * h, w * 1.13, h * 1.58);
      c.s.alpha(1);
      for (int j = 0; j < 2; j++) {
        double z = j == 0 ? h * .58 : h * .32;
        c.s.alpha(wash * .66);
        c.s.image(
            6,
            80 * ((int) (u * 6 + 12) + 2 * j) % 640,
            0,
            80,
            80,
            w * (.38 + j * .33 + u * .33),
            h * (.26 + j * .28 + u * .18),
            z,
            z);
        c.s.alpha(1);
      }
    }
    if (u < .62) {
      c.s.alpha(1 - ease(u, .04, .57));
      c.s.image(CROSSING, 0, 768, 1024, 256, -w * (.18 + u * .081), y, w * 1.36, h * .87);
      c.s.alpha(1);
    }
    for (int j = 0; j < 110; j++) {
      double x = w * (j * .618 % 1) + 19 * sin(u * 3 + j),
          v = y + h * (.21 + .93 * (.13 + u) + .37 * cos(j * 77.2));
      double power = 1 - ease(abs(u), .13, .64);
      if (power > 0) r.ring(x, v, 1 + j % 5, 1.3, tint(0xdffffb, power * .76));
    }
  }

  private void squall(double u) {
    double opacity = 1 - ease(abs(u), .025, u < 0 ? .46 : .66);
    c.veil(0x101f3c, opacity);
    if (opacity > 0) {
      for (int j = 0; j < 2; j++) {
        double k = 1.34 + .43 * j;
        double left = c.w * (-.27 - .33 * j - (.22 + .16 * j) * clock(u));
        c.s.alpha(opacity * (.79 - .28 * j));
        c.s.image(
            Surface.SQUALL,
            0,
            736,
            1280,
            288,
            left,
            c.h * (-.14 - .46 * j - .25 * clock(u)),
            c.w * k,
            c.h * (1.36 + .3 * j));
        c.s.alpha(1);
      }
      for (int j = 0; j < 4; j++) {
        double q = clock(u);
        c.gale.action.puff(
            c.w * (.12 + j * .29 - q * .46),
            c.h * (.88 + .12 * cos(2 * j) - q * .34),
            c.h * (.52 + .05 * j),
            opacity * (.23 + .02 * j),
            false);
      }
      c.storm.rain(11.3 + clock(u), opacity * .83);
    }
  }

  // Golden sparks lose their heat, becoming the cool lights of the salvage grounds.
  private void sparks(double u) {
    double mask = 1 - ease(abs(u), .026, u < 0 ? .88 : .93);
    c.veil(0x08162d, mask);
    double life = ease(u, -1.83, -.27) * (1 - ease(u, .06, 1.48));
    if (life < .002) return;
    double smoke = mask * (1 - ease(u, -.25, .49));
    if (smoke > .002) {
      for (int i = 0; i < 7; i++) {
        double v = i * .781 % 1;
        double x = c.w * (.09 + v - .154 * clock(u));
        double y = c.h * (.55 + .36 * cos(i * 6.95) - .26 * clock(u));
        c.gale.action.puff(x, y, c.h * (.62 + .26 * v), .74 * smoke, true);
      }
    }
    double below = mask * ease(u, -.65, .19);
    if (below > .002) {
      c.s.shade(0, 0, c.w, c.h, tint(0x0c7f82, .59 * below), tint(0x071237, .94 * below), true);
      c.s.alpha(below * .68);
      c.s.image(
          7,
          0,
          0,
          512,
          512,
          -.05 * c.w + clock(u) * 32,
          -.09 * c.h + clock(u) * 45,
          1.24 * c.w,
          1.37 * c.h);
      c.s.alpha(1);
    }
    for (int j = 0; j < (c.calm ? 18 : 91); j++) {
      double q = j * .754 % 1;
      double x =
          c.w
              * (.682
                  + (.11 + .37 * ease(u, -1.65, .49)) * sin(32.37 * j)
                  - clock(u + 1.2) * (.14 - q * .1));
      double y =
          c.h * (.73 - q * .22 - clock(u + 1.4) * (.112 + q * .23)) + 9 * cos(5.7 * clock(u) + j);
      double pulse = (.62 + .32 * sin(5 * clock(u) + j)) * life;
      int color = mixHue(q, u);
      if (j % 8 == 1 && u < .37) c.glow(x, y, 18, pulse * .77);
      r.line(
          x,
          y,
          x - 2.63,
          y - (j % 6 + 2) * (1 - ease(u, -.94, .42)),
          1.6 + q * 1.9,
          tint(color, pulse));
    }
  }

  private int mixHue(double q, double u) {
    double v = ease(u, -.47 + q * .62, .14 + q * .81);
    return (int) mix(255, 109, v) << 16
        | (int) mix(138 + q * 101, 249, v) << 8
        | (int) mix(60 + q * 40, 238, v);
  }

  private void lantern(double u, double t) {
    double pull = c.calm ? 1 : ease(t, 28.47, 33.72);
    double z = max(c.w / 880, c.h / 360);
    double x = mix(.683 * c.w, (c.w - 880 * z) * .653 + 718 * z, pull);
    double y = mix(.412 * c.h, (c.h - 360 * z) * .40 + 86 * z, pull);
    if (u < 0 && c.o.voyage != null) {
      double v = ease(u, -.4, -.01);
      x = mix(lampX, x, v);
      y = mix(lampY, y, v);
    }
    double aura = ease(u, -1.25, -.07) * (1 - ease(u, .01, 1.86));
    double mask = 1 - ease(abs(u), .018, u < 0 ? .36 : .61);
    // Cross from the real port beacon to the exact harbor sky drawn in the next shot.
    if (u < 0 && u > -.71) {
      double s = z * mix(2.28, 1, pull);
      c.s.opacity(ease(u, -.71, -.006));
      if (c.calm) Port.home(r);
      else Port.sky(r, x - 718 * s, y - 86 * s, s, r.t);
      c.s.opacity(1);
    }
    if (!c.calm) {
      c.s.sector(x, y, c.w, Math.PI + .54 * u, .079, tint(0xffebab, .34 * aura));
      c.glow(x, y, (111 + 218 * mask) * aura, .85 * aura);
      c.star(x, y, aura * 1.56, 0xfff3a9);
    }
  }
}
