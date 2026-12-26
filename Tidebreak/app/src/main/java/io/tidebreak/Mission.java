package io.tidebreak;

import static io.tidebreak.Battle.*;
import static java.lang.Math.*;

/** Mission rules are separate from ship movement, weapons and drawing. */
enum Mission {
  REEF("珊瑚浅湾", "击沉巡逻艇", "瞄准移动目标，蓄满后松手齐射", 22, 13) {
    void populate(Battle b) {
      b.spawn(230, -64, 1, 146, 2.4);
    }

    boolean won(Battle b) {
      return b.enemies.isEmpty();
    }

    String status(Battle b) {
      return "击沉  " + (1 - b.enemies.size()) + "/1";
    }
  },
  RESCUE("暮色海峡", "接回两艇，护送返港", "驶近两艘金色救生艇，再回到灯塔", 26, 10.6) {
    void populate(Battle b) {
      b.spawn(-303, 2, 1, 90, 1.4);
      b.spawn(281, -119, 1, 90, 3);
      b.boats.add(new Body(-202, -108, 0, 3, 1));
      b.boats.add(new Body(222, 27, 0, 3, 1));
    }

    void step(Battle b) {
      for (int i = b.boats.size() - 1; i >= 0; i--) {
        Body raft = b.boats.get(i);
        if (b.player.range(raft) > 47) continue;
        b.towed.add(b.boats.remove(i));
        b.sound.play(HEAL);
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
  FLAGSHIP("风暴之眼", "击沉紫帆旗舰", "每艘护卫替旗舰抵挡 30% 伤害", 48, 9.8) {
    void populate(Battle b) {
      b.spawn(225, -78, 1, 90, 2.3);
      b.spawn(-248, 18, 1, 90, 3.7);
      b.spawn(28, 152, 2, 242, 4.6);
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
