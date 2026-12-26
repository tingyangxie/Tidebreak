package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

/** Mission rules are separate from ship movement, weapons and drawing. */
enum Mission {
  REEF("珊瑚浅湾", "击沉巡逻艇", "瞄准移动目标，蓄满后松手齐射", 28, 13) {
    void populate(Battle b) {
      b.spawn(283 + b.weather.nextInt(49), -80 + b.weather.nextInt(95), 1, 146, 2.4);
    }

    boolean won(Battle b) {
      return b.enemies.isEmpty();
    }

    String status(Battle b) {
      return "击沉  " + (1 - b.enemies.size()) + "/1";
    }
  },
  RESCUE("暮色海峡", "接回两艇，护送返港", "驶近两艘金色救生艇，再回到灯塔", 44, 10.6) {
    void populate(Battle b) {
      b.spawn(-394, -36, 1, 90, 1.4);
      b.spawn(450, -145, 1, 90, 3);
      // Mirrored courses take the rescue beyond the initial screen, with two possible pickups
      // first.
      int side = b.weather.nextBoolean() ? 1 : -1;
      int route = b.weather.nextInt(3);
      int a = route == 0 ? 660 : route == 1 ? 430 : 730;
      int c = route == 0 ? 490 : route == 1 ? 680 : 415;
      int north = route == 0 ? -267 : route == 1 ? -426 : -74;
      int south = route == 0 ? 196 : route == 1 ? 56 : 342;
      b.boats.add(
          new Body(-side * (a + b.weather.nextInt(95)), north - b.weather.nextInt(83), 0, 3, 1));
      b.boats.add(
          new Body(side * (c + b.weather.nextInt(91)), south + b.weather.nextInt(86), 0, 3, 1));
      offshoreSupplies(b, side);
    }

    void step(Battle b) {
      for (int i = b.boats.size() - 1; i >= 0; i--) {
        Body raft = b.boats.get(i);
        if (b.player.range(raft) > 47) continue;
        b.towed.add(b.boats.remove(i));
        b.sound.play(ABOARD);
        b.burst(raft, 0xffdc74, 22);
        b.message = b.boats.isEmpty() ? "全员接回  ·  驶向灯塔" : "接回一艇  ·  还有一艇";
        b.messageTime = 1.35;
      }
      // Towlines transfer tension only when taut. The skiffs swing naturally in a turn.
      Body lead = b.player;
      for (Body raft : b.towed) {
        double a = raft.bearing(lead);
        double pull = max(0, raft.range(lead) - (lead == b.player ? 64 : 43));
        raft.x += cos(a) * pull;
        raft.y += sin(a) * pull;
        raft.speed = pull / STEP;
        raft.angle = a;
        lead = raft;
      }
    }

    boolean won(Battle b) {
      return b.boats.isEmpty() && b.player.range(b.harbor) <= 53;
    }

    String status(Battle b) {
      if (won(b)) return "救援成功";
      return b.boats.isEmpty() ? "返回灯塔" : "救援  " + (2 - b.boats.size()) + "/2";
    }
  },
  FLAGSHIP("风暴之眼", "击沉紫帆旗舰", "每艘护卫替旗舰抵挡 30% 伤害", 57, 10.4) {
    void populate(Battle b) {
      b.spawn(262 + b.weather.nextInt(86), -85, 1, 90, 2.3);
      b.spawn(-304 - b.weather.nextInt(98), 9 + b.weather.nextInt(99), 1, 90, 3.7);
      b.spawn(7 + b.weather.nextInt(98), 310 + b.weather.nextInt(88), 2, 242, 4.6);
      offshoreSupplies(b, b.weather.nextBoolean() ? 1 : -1);
    }

    boolean won(Battle b) {
      for (Body e : b.enemies) if (e.kind == 2) return false;
      return true;
    }

    String status(Battle b) {
      if (won(b)) return "旗舰沉没";
      return b.armor() == 0 ? "旗舰破防" : "护甲 " + b.armor() + "%";
    }
  },
  SALVAGE("萤潮寻宝", "打捞三件宝物，再驶回灯塔", "靠近金色浮标，松开方向停船打捞", 0, 0) {
    void populate(Battle b) {
      b.dive = new Dive(b.dispersion);
    }

    boolean won(Battle b) {
      return b.dive.complete() && b.player.range(b.harbor) <= 53;
    }

    String status(Battle b) {
      return b.dive.complete() ? "返回灯塔" : "打捞  " + b.dive.collected + "/3";
    }

    void step(Battle b) {
      b.dive.step(b);
    }
  };

  // Optional repairs require a detour. They do not change the number of objectives.
  static void offshoreSupplies(Battle b, int side) {
    b.kits.add(
        new Body(-side * (688 + b.weather.nextInt(158)), 335 + b.weather.nextInt(142), 0, 4, 1));
    b.kits.add(
        new Body(side * (579 + b.weather.nextInt(245)), -330 - b.weather.nextInt(167), 0, 4, 1));
  }

  static final int CAMPAIGN_SIZE = FLAGSHIP.ordinal() + 1;
  final String name, goal, hint;
  final int par;
  final double waveGap;

  Mission(String name, String goal, String hint, int seconds, double gap) {
    this.name = name;
    this.goal = goal;
    this.hint = hint;
    par = seconds;
    waveGap = gap;
  }

  abstract void populate(Battle battle);

  abstract boolean won(Battle battle);

  abstract String status(Battle battle);

  void step(Battle battle) {}

  static final Mission[] ALL = values();
}
