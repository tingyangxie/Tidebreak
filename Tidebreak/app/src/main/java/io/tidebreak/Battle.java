package io.tidebreak;

import static java.lang.Math.*;

import java.util.ArrayList;
import java.util.Random;

/** Pure Java simulation. Coordinates and velocities are in sea units and seconds. */
final class Battle {
  interface Audio {
    void play(int sample);
  }

  static final int FIRE = 0,
      IMPACT = 1,
      SINK = 2,
      BOOST = 3,
      HEAL = 4,
      WIN = 5,
      LOSS = 6,
      CLICK = 7;
  static final double STEP = 1. / 60, RANGE = 370, RELOAD = 1.12, DASH_CD = 4.5;
  static final int[] PAR = {14, 32, 46};
  static final String[] NAMES = {"珊瑚浅湾", "暮色海峡", "风暴之眼"};
  static final String[] GOALS = {"击沉 1 艘巡逻艇", "击沉 3 艘护卫舰", "击沉旗舰及 2 艘护卫舰"};

  static final class Body {
    double x, y, angle, speed, cd, flash, aim, warning;
    int kind, hp, maxHp;
    // A ring buffer keeps the wake attached to the historical heading through turns.
    static final int TRAIL = 38;
    final double[] trailX = new double[TRAIL],
        trailY = new double[TRAIL],
        trailA = new double[TRAIL],
        trailPower = new double[TRAIL];
    int samples;

    void sample() {
      int i = samples++ % TRAIL;
      trailX[i] = x;
      trailY[i] = y;
      trailA[i] = angle;
      trailPower[i] = min(1, speed / 88);
    }

    Body(double x, double y, double a, int k, int hp) {
      this.x = x;
      this.y = y;
      angle = a;
      kind = k;
      this.hp = maxHp = hp;
    }

    double range(Body b) {
      return hypot(b.x - x, b.y - y);
    }

    double bearing(Body b) {
      return atan2(b.y - y, b.x - x);
    }

    void move() {
      x += cos(angle) * speed * STEP;
      y += sin(angle) * speed * STEP;
      flash = max(0, flash - STEP);
      cd = max(0, cd - STEP);
    }
  }

  static final class Shot {
    double x, y, vx, vy, life;
    int damage;
    boolean hostile;

    Shot(Body b, double a, double offset, boolean hostile, int damage, double speed) {
      x = b.x + cos(a) * 14 - sin(a) * offset;
      y = b.y + sin(a) * 14 + cos(a) * offset;
      vx = cos(a) * speed;
      vy = sin(a) * speed;
      this.hostile = hostile;
      this.damage = damage;
      life = (hostile ? 560 : RANGE + 60) / speed;
    }
  }

  static final class Speck {
    double x, y, vx, vy, life, total, size;
    int color;

    void set(double x, double y, double vx, double vy, double t, double size, int color) {
      this.x = x;
      this.y = y;
      this.vx = vx;
      this.vy = vy;
      life = total = t;
      this.size = size;
      this.color = color;
    }
  }

  final ArrayList<Body> enemies = new ArrayList<>(), kits = new ArrayList<>();
  final ArrayList<Shot> shots = new ArrayList<>();
  final Speck[] spray = new Speck[650];
  final Body player = new Body(0, 0, -PI / 2, 0, 100);
  final Audio sound;
  final int level, count;
  final Random random = new Random(33);
  int cursor, ticks, hits, salvos, damageTaken;
  double time, dash, dashCd, hurt, shake, repair, lightning, stormX, stormY, stormTimer = 6;
  boolean ended;
  Body target;

  Battle(int level, Audio sound) {
    this.level = level;
    this.sound = sound;
    for (int i = 0; i < spray.length; i++) spray[i] = new Speck();
    spawn(236, -52, 1, level == 0 ? 114 : 96, 1.8);
    if (level > 0) {
      spawn(-275, -127, 1, 96, 3.1);
      spawn(-128, 246, level == 2 ? 2 : 1, level == 2 ? 216 : 96, 4.2);
    }
    count = enemies.size();
    target = lock();
  }

  void spawn(int x, int y, int kind, int hp, double wait) {
    Body b = new Body(x, y, atan2(-y, -x), kind, hp);
    b.cd = wait;
    enemies.add(b);
  }

  static double wrap(double a) {
    return atan2(sin(a), cos(a));
  }

  static double clamp(double v, double lo, double hi) {
    return max(lo, min(hi, v));
  }

  static double turn(double a, double goal, double amount) {
    return wrap(a + clamp(wrap(goal - a), -amount, amount));
  }

  Body nearest() {
    Body result = null;
    for (Body b : enemies) if (result == null || player.range(b) < player.range(result)) result = b;
    return result;
  }

  // Both broadsides cover a 110 degree arc. The bow and stern have blind spots.
  Body lock() {
    Body best = null;
    double dist = RANGE;
    for (Body b : enemies) {
      double d = player.range(b);
      if (d <= dist && abs(cos(player.bearing(b) - player.angle)) <= sin(toRadians(55))) {
        best = b;
        dist = d;
      }
    }
    return best;
  }

  void boost() {
    if (dashCd > 0 || ended) return;
    dash = .49;
    dashCd = DASH_CD;
    sound.play(BOOST);
  }

  void fade(double seconds) {
    for (Speck p : spray)
      if (p.life > 0) {
        p.x += p.vx * seconds;
        p.y += p.vy * seconds;
        p.life -= seconds;
      }
    shake = max(0, shake - seconds * 27);
  }

  void step(double dx, double dy, boolean firing) {
    if (ended) return;
    ticks++;
    time = ticks * STEP;
    hurt = max(0, hurt - STEP);
    repair = max(0, repair - STEP);
    lightning = max(0, lightning - STEP);
    dash = max(0, dash - STEP);
    dashCd = max(0, dashCd - STEP);
    fade(STEP);
    double throttle = min(1, hypot(dx, dy));
    Body p = player;
    if (throttle > .1) p.angle = turn(p.angle, atan2(dy, dx), 3.65 * STEP);
    else {
      throttle = 0;
      if (firing && lock() == null) {
        Body n = nearest();
        double a = p.bearing(n);
        if (p.range(n) > RANGE - 18) throttle = .95;
        else a += sin(a - p.angle) > 0 ? -PI / 2 : PI / 2;
        p.angle = turn(p.angle, a, 2.95 * STEP);
      }
    }
    p.speed = dash > 0 ? 315 : p.speed + (throttle * 121 - p.speed) * .095;
    p.move();
    wake(p);
    target = lock();
    if (firing && target != null && p.cd <= 0) {
      double a = p.bearing(target);
      for (int i = -1; i <= 1; i++) shots.add(new Shot(p, a + i * .018, i * 7, false, 6, 510));
      p.cd = RELOAD;
      salvos++;
      smoke(p, a);
      shake = 2.6;
      sound.play(FIRE);
    }
    for (int i = 0; i < enemies.size(); i++) enemy(enemies.get(i), i);
    if (level == 2) storm();
    projectiles();
    for (int i = kits.size() - 1; i >= 0; i--) {
      Body k = kits.get(i);
      if (p.range(k) < 39 && p.hp > 0 && p.hp < 100) {
        p.hp = min(100, p.hp + 25);
        repair = 1;
        burst(k, 0x60ffbd, 24);
        sound.play(HEAL);
        kits.remove(i);
      }
    }
    target = lock();
    if (p.hp <= 0 || enemies.isEmpty()) {
      ended = true;
      sound.play(p.hp > 0 ? WIN : LOSS);
    }
  }

  void enemy(Body b, int i) {
    double d = b.range(player), a = b.bearing(player);
    double flank = (i % 2 == 0 ? 1 : -1) * (d > 300 ? .24 : d < 145 ? 2.34 : 1.42);
    b.angle = turn(b.angle, a + flank, STEP * 1.72);
    b.speed = (d > 370 ? 148 : level == 0 ? 25 : b.kind == 2 ? 38 : 49) * (b.warning > 0 ? .35 : 1);
    b.move();
    wake(b);
    for (Body other : enemies) if (other != b) separate(b, other, 72);
    separate(b, player, 62);
    if (b.warning > 0) {
      b.warning -= STEP;
      if (b.warning <= 0) {
        int spread = b.kind == 2 ? 2 : 1;
        for (int n = -spread; n <= spread; n++)
          shots.add(
              new Shot(
                  b,
                  b.aim + n * (b.kind == 2 ? .16 : .115),
                  n * 5,
                  true,
                  b.kind == 2 ? 16 : 12,
                  145 + level * 22));
        smoke(b, b.aim);
        b.cd = (level == 0 ? 3.2 : level == 1 ? 2.65 : 2.2) + random.nextDouble() * .6;
        sound.play(FIRE);
      }
    } else if (b.cd <= 0 && d < 355) {
      double lead = level == 0 ? 0 : level == 1 ? .32 : .75;
      b.aim =
          atan2(
              player.y - b.y + sin(player.angle) * player.speed * lead,
              player.x - b.x + cos(player.angle) * player.speed * lead);
      b.warning = level == 0 ? 1.65 : 1.25;
    }
  }

  static void separate(Body b, Body other, double gap) {
    double d = b.range(other);
    if (d < gap) {
      double a = other.bearing(b);
      b.x += cos(a) * (gap - d);
      b.y += sin(a) * (gap - d);
    }
  }

  void storm() {
    stormTimer -= STEP;
    if (stormTimer <= 1.6 && stormTimer + STEP > 1.6) {
      stormX = player.x;
      stormY = player.y;
    }
    if (stormTimer <= 0) {
      if (hypot(player.x - stormX, player.y - stormY) < 67) damage(20);
      stormTimer = 6;
      lightning = .29;
      shake = 4;
      burst(new Body(stormX, stormY, 0, 0, 0), 0x99eeff, 48);
      sound.play(SINK);
    }
  }

  void damage(int amount) {
    if (hurt > 0 || dash > 0) return;
    player.hp = max(0, player.hp - amount);
    damageTaken += amount;
    player.flash = .22;
    hurt = .72;
    shake = 6;
    burst(player, 0xff7448, 20);
    sound.play(IMPACT);
  }

  void projectiles() {
    for (int i = shots.size() - 1; i >= 0; i--) {
      Shot s = shots.get(i);
      s.x += s.vx * STEP;
      s.y += s.vy * STEP;
      s.life -= STEP;
      if (s.hostile) {
        if (hypot(player.x - s.x, player.y - s.y) < 24) {
          damage(s.damage);
          s.life = 0;
        }
      } else {
        for (int j = enemies.size() - 1; j >= 0; j--) {
          Body b = enemies.get(j);
          if (hypot(b.x - s.x, b.y - s.y) > (b.kind == 2 ? 34 : 25)) continue;
          hits++;
          s.life = 0;
          if (b.flash <= 0) sound.play(IMPACT);
          b.flash = .16;
          b.hp -= s.damage;
          burst(b, 0xffd47a, 6);
          if (b.hp <= 0) {
            burst(b, 0xff7f31, 44);
            burst(b, 0xffeb9b, 28);
            enemies.remove(j);
            kits.add(b);
            shake = 4;
            sound.play(SINK);
          }
          break;
        }
      }
      if (s.life <= 0) shots.remove(i);
    }
  }

  void speck(double x, double y, double vx, double vy, double t, double size, int c) {
    spray[cursor++ % spray.length].set(x, y, vx, vy, t, size, c);
  }

  void wake(Body b) {
    if (ticks % 2 != 0) return;
    b.sample();
    if (b.speed < 5) return;
    double c = cos(b.angle), s = sin(b.angle);
    for (int i = -1; i <= 1; i++) {
      double w = i * (11 + random.nextDouble() * 6), f = random.nextDouble() * 29 - 16;
      speck(
          b.x + c * f - s * w,
          b.y + s * f + c * w,
          -c * 34 - s * w * 1.8,
          -s * 34 + c * w * 1.8,
          .5 + random.nextDouble() * .6,
          2 + random.nextDouble() * 4,
          i == 0 ? 0x8bebff : 0xf2ffff);
    }
  }

  void burst(Body b, int color, int n) {
    for (int i = 0; i < n; i++) {
      double a = random.nextDouble() * PI * 2, v = 20 + random.nextDouble() * 99;
      speck(
          b.x,
          b.y,
          cos(a) * v,
          sin(a) * v,
          .3 + random.nextDouble() * .55,
          3 + random.nextDouble() * 6,
          color);
    }
  }

  void smoke(Body b, double angle) {
    for (int i = 0; i < 22; i++) {
      double a = angle + random.nextDouble() - .5, v = 20 + random.nextDouble() * 50;
      speck(
          b.x + cos(a) * 24,
          b.y + sin(a) * 24,
          cos(a) * v,
          sin(a) * v,
          .25 + random.nextDouble() * .45,
          5 + random.nextDouble() * 9,
          i % 4 == 0 ? 0xffbd4a : 0xfff8e9);
    }
  }

  int stars() {
    return player.hp <= 0 ? 0 : 1 + (player.hp >= 60 ? 1 : 0) + (time <= PAR[level] ? 1 : 0);
  }
}
