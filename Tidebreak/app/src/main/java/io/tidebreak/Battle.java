package io.tidebreak;

import static java.lang.Math.*;

import java.util.ArrayList;
import java.util.Random;

/** Pure Java simulation. Coordinates and velocities are in sea units and seconds. */
final class Battle {
  interface Audio {
    void play(int sample);

    default void at(int sample, double dx, double dy) {
      play(sample);
    }

    default void scene(Game game) {}

    default void foley(int index) {}
  }

  static final int FIRE = 0,
      IMPACT = 1,
      SINK = 2,
      BOOST = 3,
      HEAL = 4,
      WIN = 5,
      LOSS = 6,
      CLICK = 7,
      BREAKER = 8,
      READY = 9,
      BROADSIDE = 10,
      WINCH = 11,
      THUNDER = 12,
      SPLASH = 13,
      STRAIN = 14,
      GULL = 15,
      HURT = 16,
      ABOARD = 17,
      FX_COUNT = 18;
  static final double STEP = 1. / 60,
      RANGE = 502,
      RELOAD = 2.0,
      FOCUS_TIME = 2.05,
      MUZZLE_SPEED = 395,
      DASH_CD = 4.5;
  static final double MIN_DRAW = .36;
  static final int SHELLS = 3;
  final Mission mission;
  final FollowCamera camera = new FollowCamera();
  Dive dive;
  final ArrayList<Body> towed = new ArrayList<>();
  final Lagoon lagoon;
  final ArrayList<Body> boats = new ArrayList<>();
  final Body harbor = new Body(-28, 369, 0, 4, 1);
  Words message;
  double messageTime;

  int armor() {
    if (mission != Mission.FLAGSHIP) return 0;
    int percent = 0;
    for (Body e : enemies) if (e.kind == 1) percent += 30;
    return percent;
  }

  static final class Body {
    double x, y, angle, speed, cd, flash, aim, warning;
    int crossed;
    final HullMotion motion = new HullMotion();
    double lift, muzzle, shotAngle, sinkAge, feedback;
    int volleyHits, volleyDamage;
    double prevX, prevY;
    int kind, hp, maxHp;
    // A ring buffer keeps the wake attached to the historical heading through turns.
    static final int TRAIL = 38;
    final double[] trailX = new double[TRAIL],
        trailY = new double[TRAIL],
        trailA = new double[TRAIL],
        trailPower = new double[TRAIL];
    int samples;

    double travelSpeed() {
      return hypot(x - prevX, y - prevY) / STEP;
    }

    void sample(double velocity) {
      int i = samples++ % TRAIL;
      trailX[i] = x;
      trailY[i] = y;
      trailA[i] = angle;
      trailPower[i] = min(1, velocity / 88);
    }

    Body(double x, double y, double a, int k, int hp) {
      this.x = prevX = x;
      this.y = prevY = y;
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
      prevX = x;
      prevY = y;
      x += cos(angle) * speed * STEP;
      y += sin(angle) * speed * STEP;
      flash = max(0, flash - STEP);
      lift = max(0, lift - STEP);
      feedback = max(0, feedback - STEP);
      muzzle = max(0, muzzle - STEP);
      cd = max(0, cd - STEP);
    }
  }

  static final class Shot {
    double x, y, vx, vy, life, delay;
    int damage;
    boolean hostile, precise;

    Shot(Body b, double a, double offset, boolean hostile, int damage, double speed) {
      x = b.x + cos(a) * 14 - sin(a) * offset;
      y = b.y + sin(a) * 14 + cos(a) * offset;
      vx = cos(a) * speed;
      vy = sin(a) * speed;
      this.hostile = hostile;
      this.damage = damage;
      life = (hostile ? 560 : RANGE - 14) / speed;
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

  static class Splash {
    double x, y, age;

    Splash(double x, double y) {
      this.x = x;
      this.y = y;
    }
  }

  final ArrayList<Splash> splashes = new ArrayList<>();
  final ArrayList<Body> wrecks = new ArrayList<>();
  final ArrayList<Shot> shots = new ArrayList<>();
  final Speck[] spray = new Speck[650];
  final Body player = new Body(0, 0, -PI / 2, 0, 100);
  final Audio sound;
  final int level;
  final Random random = new Random(33);
  int cursor, ticks, hits, salvos;
  double time, dash, dashCd, hurt, repair, lightning, stormX, stormY, stormTimer = 7.8;
  boolean ended;
  final Random dispersion, weather;
  boolean aiming;
  double focus, direction, waveNotice, lastSpread, turnRate, dry;
  int disrupted;
  final Swell swell = new Swell();
  double nextWave = 1.4;

  // Signed distance from the same curved front that is drawn on screen.
  static final class Swell {
    double nx, ny, originX, originY, travel, velocity, age;
    int id;

    void launch(double x, double y, double a, double speed) {
      id++;
      nx = cos(a);
      ny = sin(a);
      originX = x;
      originY = y;
      travel = -595;
      velocity = speed;
      age = 0;
    }

    double curve(double along) {
      return 18 * sin(along * .014 + id) + 7 * sin(along * .034 - age * 1.6);
    }

    double distance(double x, double y) {
      double dx = x - originX, dy = y - originY;
      return nx * dx + ny * dy - travel - curve(-ny * dx + nx * dy);
    }

    boolean active() {
      return id > 0 && travel < 3440;
    }
  }

  Battle(int level, Audio sound) {
    this(level, sound, new Random());
  }

  Battle(int level, Audio sound, Random rng) {
    dispersion = rng;
    weather = new Random(rng.nextLong());
    this.level = level;
    this.sound = sound;
    for (int i = 0; i < spray.length; i++) spray[i] = new Speck();
    mission = Mission.ALL[level];
    lagoon = new Lagoon(level);
    mission.populate(this);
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

  // Aiming and steering are independent. All shells originate inside the visible cone.
  static double spread(double charge) {
    double f = clamp(charge / FOCUS_TIME, 0, 1);
    return toRadians(4.6 + 26.4 * (1 - f * f * (3 - 2 * f)));
  }

  void aim(double angle) {
    if (ended || dive != null) return;
    aiming = true;
    direction = wrap(angle);
  }

  void cancelAim() {
    aiming = false;
    focus = 0;
  }

  void release() {
    if (!aiming || ended) return;
    if (player.cd > 0) {
      dry = .35;
      cancelAim();
      return;
    }
    if (focus < MIN_DRAW) {
      message = Words.TOO_SOON;
      messageTime = .8;
      cancelAim();
      return;
    }
    lastSpread = spread(focus);
    // Independent draws can cluster on either side. The first gun has a
    // modest centre bias, and even a fully settled broadside can miss.
    for (int i = 0; i < SHELLS; i++) {
      double offset = lastSpread * (dispersion.nextDouble() * 2 - 1);
      if (i == 0) offset = .65 * offset + .35 * lastSpread * (dispersion.nextDouble() * 2 - 1);
      double velocity = MUZZLE_SPEED * (.968 + dispersion.nextDouble() * .064);
      int power = focus >= FOCUS_TIME ? 32 : focus >= 1.55 ? 24 : 16;
      Shot shell = new Shot(player, direction + offset, 0, false, power, velocity);
      shell.delay = i * STEP * 2.5;
      shell.precise = focus >= FOCUS_TIME;
      shots.add(shell);
    }
    player.cd = RELOAD;
    salvos++;
    smoke(player, direction);

    sound.play(BROADSIDE);
    cancelAim();
  }

  static double warningTime(int stage) {
    return stage == 0 ? 1.85 : 1.48;
  }

  double enemySpread(Body b) {
    return (b.kind == 2 ? .29 : .105) + .40 * pow(max(0, b.warning) / warningTime(level), 1.6);
  }

  double leadTime(Body b) {
    double rx = b.x - player.x, ry = b.y - player.y;
    double r = rx * b.speed * cos(b.angle) + ry * b.speed * sin(b.angle);
    double a = MUZZLE_SPEED * MUZZLE_SPEED - b.speed * b.speed;
    return (r + sqrt(r * r + a * (rx * rx + ry * ry))) / a;
  }

  void waves() {
    // Downwind sailing can keep the current crest beside the ship for longer than
    // the normal gap. Let it leave view before replacing its collision front.
    if (time >= nextWave && (!swell.active() || swell.distance(player.x, player.y) < -865)) {
      // Spawn upwind of the player once, then leave the crest in world space.
      double angle =
          (swell.id % 2 == 0 ? 1 : -1) * (.45 + .16 * (swell.id % 3))
              + (swell.id % 3 == 1 ? PI : 0);
      swell.launch(player.x, player.y, angle + (weather.nextDouble() - .5) * .32, 136 + level * 12);
      for (Body e : enemies) if (swell.distance(e.x, e.y) < 0) e.crossed = swell.id;
      nextWave = time + mission.waveGap;
    }
    if (!swell.active()) return;
    swell.age += STEP;
    swell.travel += swell.velocity * STEP;
    wash(player);
    for (Body e : enemies) wash(e);
  }

  void wash(Body b) {
    if (b.crossed == swell.id || swell.distance(b.x, b.y) > 0) return;
    b.crossed = swell.id;
    b.motion.shove(b, swell);
    burst(b, 0xc0faff, 9);
    if (b == player) {
      if (aiming) {
        disrupted++;
        waveNotice = .88;
      }
      focus = 0;
      sound.play(BREAKER);
    } else if (b.warning > 0) {
      b.warning = 0;
      b.cd = 1.05;
    }
  }

  void boost() {
    if (dashCd > 0 || ended) return;
    dash = .53;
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
    for (int i = splashes.size() - 1; i >= 0; i--) {
      Splash splash = splashes.get(i);
      splash.age += seconds;
      if (splash.age > .6) splashes.remove(i);
    }
    for (int i = wrecks.size() - 1; i >= 0; i--) {
      Body wreck = wrecks.get(i);
      wreck.sinkAge += seconds;
      if (wreck.sinkAge >= .72) wrecks.remove(i);
    }
  }

  void step(double dx, double dy) {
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
    double delta = throttle > .09 ? wrap(atan2(dy, dx) - p.angle) : 0;
    // Ease in and brake near the target. Preserve steering sense across a noisy 180° reversal.
    if (abs(delta) > 3.06 && abs(turnRate) > .4) delta = copySign(abs(delta), turnRate);
    double wanted = clamp(delta * 9, -4.25, 4.25);
    turnRate += clamp(wanted - turnRate, -STEP * 27, STEP * 27);
    if (throttle <= .09) {
      throttle = 0;
      turnRate *= .76;
    } else if (abs(turnRate * STEP) > abs(delta) && delta * turnRate >= 0) turnRate = delta / STEP;
    p.angle = wrap(p.angle + turnRate * STEP);
    double cruise = throttle * 101 * (1 - .37 * min(1, abs(delta) / PI));
    p.speed = dash > 0 ? 198 : p.speed + (cruise - p.speed) * (p.speed > cruise ? .085 : .108);
    p.move();
    messageTime = max(0, messageTime - STEP);

    waveNotice = max(0, waveNotice - STEP);
    dry = max(0, dry - STEP);
    int beforeWave = disrupted;
    if (mission.waveGap > 0) {
      waves();
      p.motion.advance(p, swell);
    }
    constrain(p);
    wake(p);
    camera.step(p);
    if (aiming && disrupted == beforeWave && focus < FOCUS_TIME) {
      focus = min(FOCUS_TIME, focus + STEP);
      if (focus >= FOCUS_TIME) sound.play(READY);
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

    lagoon.step(this);
    mission.step(this);
    if (p.hp <= 0 || mission.won(this)) {
      ended = true;
      if (p.hp <= 0) {
        wrecks.add(p);
        burst(p, 0xff9147, 48);
        burst(p, 0xffd259, 18);
      }
      shots.clear();
      cancelAim();
      sound.play(p.hp > 0 ? WIN : LOSS);
    }
  }

  void enemy(Body b, int i) {
    double d = b.range(player), a = b.bearing(player);
    double flank = (i % 2 == 0 ? 1 : -1) * (d > 300 ? .24 : d < 145 ? 2.34 : 1.42);
    b.angle = turn(b.angle, a + flank, STEP * 1.72);
    b.speed =
        (d > 490 ? 109 : d > 370 ? 78 : level == 0 ? 27 : b.kind == 2 ? 27 : 38)
            * (b.warning > 0 ? .68 : 1);
    b.move();
    b.motion.advance(b, swell);
    for (Body other : enemies) if (other != b) separate(b, other, 72);
    separate(b, player, 79);
    constrain(b);
    wake(b);
    if (b.warning > 0) {
      b.warning -= STEP;
      if (b.warning > .64) {
        double lead = level == 0 ? .25 : level == 1 ? .55 : .82;
        double goal =
            atan2(
                player.y - b.y + sin(player.angle) * player.speed * lead,
                player.x - b.x + cos(player.angle) * player.speed * lead);
        b.aim = turn(b.aim, goal, STEP * .78);
      }
      if (b.warning <= 0) {
        int spread = b.kind == 2 ? 2 : 1;
        for (int n = -spread; n <= spread; n++)
          shots.add(
              new Shot(
                  b,
                  b.aim + n * enemySpread(b) / spread,
                  n * 5,
                  true,
                  b.kind == 2 ? 14 : 10,
                  145 + level * 22));
        smoke(b, b.aim);
        b.cd = (level == 0 ? 3.2 : level == 1 ? 2.65 : 2.2) + random.nextDouble() * .6;
        sound.at(FIRE, b.x - player.x, b.y - player.y);
      }
    } else if (b.cd <= 0 && d < 355) {
      double lead = level == 0 ? 0 : level == 1 ? .32 : .75;
      b.aim =
          atan2(
              player.y - b.y + sin(player.angle) * player.speed * lead,
              player.x - b.x + cos(player.angle) * player.speed * lead);
      b.warning = warningTime(level);
    }
  }

  // The camera can show water outside the perimeter. Only hulls must stay inside.
  static final double WEST_EAST = 1040, NORTH = -640, SOUTH = 640;

  static void constrain(Body b) {
    double inset = b.kind == 2 ? 23 : 0;
    b.x = clamp(b.x, -WEST_EAST + inset, WEST_EAST - inset);
    b.y = clamp(b.y, NORTH + inset, SOUTH - inset);
  }

  static void separate(Body b, Body other, double gap) {
    double d = b.range(other);
    if (d < gap) {
      double a = other.bearing(b);
      b.x += cos(a) * (gap - d);
      b.y += sin(a) * (gap - d);
    }
  }

  double rainfall() {
    if (level == 1) return max(0, sin(time * .27 - .72)) * .55;
    return level == 2 ? .67 + .3 * sin(time * .42) : 0;
  }

  void storm() {
    stormTimer -= STEP;
    if (stormTimer <= 1.6 && stormTimer + STEP > 1.6) {
      stormX = player.x;
      stormY = player.y;
    }
    if (stormTimer <= 0) {
      if (hypot(player.x - stormX, player.y - stormY) < 67) damage(20);
      stormTimer = 8.4;
      lightning = .29;
      burst(new Body(stormX, stormY, 0, 0, 0), 0x99eeff, 48);
      sound.at(THUNDER, stormX - player.x, stormY - player.y);
    }
  }

  void damage(int amount) {
    if (hurt > 0 || dash > 0) return;
    player.hp = max(0, player.hp - amount);
    player.flash = .22;
    hurt = .72;
    burst(player, 0xff7448, 20);
    sound.play(HURT);
  }

  void projectiles() {
    for (int i = shots.size() - 1; i >= 0; i--) {
      Shot s = shots.get(i);
      if (s.delay > 0) {
        s.delay -= STEP;
        continue;
      }
      s.x += s.vx * STEP;
      s.y += s.vy * STEP;
      s.life -= STEP;
      if (s.life <= 0 || abs(s.x) > WEST_EAST + 60 || s.y < NORTH - 60 || s.y > SOUTH + 60) {
        splashes.add(new Splash(s.x, s.y));
        sound.at(SPLASH, s.x - player.x, s.y - player.y);
        shots.remove(i);
        continue;
      }
      if (s.hostile) {
        if (hypot(player.x - s.x, player.y - s.y) < 24) {
          damage(s.damage);
          s.life = 0;
        }
      } else {
        for (int j = enemies.size() - 1; j >= 0; j--) {
          Body b = enemies.get(j);
          if (hypot(b.x - s.x, b.y - s.y) > (b.kind == 2 ? 28 : 20)) continue;
          hits++;
          s.life = 0;
          if (b.flash <= 0) sound.at(IMPACT, b.x - player.x, b.y - player.y);
          b.volleyHits = b.feedback > 0 ? b.volleyHits + 1 : 1;
          int dealt = b.kind == 2 ? max(1, (int) round(s.damage * (1 - armor() / 100.))) : s.damage;
          b.volleyDamage = (b.feedback > 0 ? b.volleyDamage : 0) + dealt;
          b.feedback = .72;
          b.flash = .16;
          b.hp -= dealt;
          burst(b, 0xffd47a, 6);
          if (b.hp <= 0) {
            burst(b, 0xff7f31, 44);
            burst(b, 0xffeb9b, 28);
            enemies.remove(j);
            if (mission == Mission.FLAGSHIP && b.kind == 1) {
              message = armor() == 0 ? Words.NO_ARMOR : Words.WEAK_ARMOR;
              messageTime = 1.6;
            }
            wrecks.add(b);
            kits.add(b);
            sound.at(SINK, b.x - player.x, b.y - player.y);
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
    double velocity = b.travelSpeed();
    b.sample(velocity);
    if (velocity < 5) return;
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
    b.muzzle = .21;
    b.shotAngle = angle;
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
    return player.hp <= 0 ? 0 : 1 + (player.hp >= 60 ? 1 : 0) + (time <= mission.par ? 1 : 0);
  }
}
