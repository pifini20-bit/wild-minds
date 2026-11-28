package com.wildminds.liveengine.fauna.know;

import java.util.Set;
import com.wildminds.liveengine.fauna.core.MindValue;

public final class ObedienceTuning {
   public static final MindValue C_EQ_BASE = MindValue.of("obedience.c_eq_base", 0.15F);
   public static final MindValue C_EQ_STEADINESS_WEIGHT = MindValue.of("obedience.c_eq_steadiness_weight", 0.15F);
   public static final MindValue C_EQ_SYMPATHY_WEIGHT = MindValue.of("obedience.c_eq_sympathy_weight", 0.1F);
   public static final MindValue W_HUNGER = MindValue.of("obedience.w_hunger", 0.55F);
   public static final MindValue W_FEAR = MindValue.of("obedience.w_fear", 0.75);
   public static final MindValue W_ANGER = MindValue.of("obedience.w_anger", 0.5);
   public static final MindValue W_FATIGUE = MindValue.of("obedience.w_fatigue", 0.25);
   public static final MindValue LATE_LINE = MindValue.of("obedience.late_line", 0.9F);
   public static final MindValue ABSENCE_TICKS = MindValue.of("obedience.absence_ticks", 12000.0);
   public static final MindValue ABSENCE_POWER = MindValue.of("obedience.absence_power", 1.5);
   public static final MindValue BASELINE = MindValue.of("obedience.baseline", 0.3F);
   public static final MindValue WORD_FLOOR = MindValue.of("obedience.word_floor", 0.6F);
   private static final Set<String> HELD_WHOLE = Set.of(
      "prey", "forage", "play", "pack", "friend", "explore", "wander", "noise", "beg", "perch", "pilfer", "bring"
   );
   private static final Set<String> HELD_HALF = Set.of("threat", "rest");
   private static final Set<String> QUARREL = Set.of("space");
   private static final MindValue QUARREL_ORDERED = MindValue.of("obedience.quarrel_ordered", 0.75);
   private static final MindValue QUARREL_FREE = MindValue.of("obedience.quarrel_free", 0.5);
   public static final MindValue D_STAY_BASE = MindValue.of("obedience.d_stay_base", 0.1F);
   public static final MindValue D_STAY_THREAT = MindValue.of("obedience.d_stay_threat", 0.4F);
   public static final MindValue D_FOLLOW_BASE = MindValue.of("obedience.d_follow_base", 0.1F);
   public static final MindValue D_FOLLOW_DANGER = MindValue.of("obedience.d_follow_danger", 0.5);
   public static final float D_FREE = 0.0F;

   private ObedienceTuning() {
   }

   public static float calm(boolean free) {
      return free ? QUARREL_FREE.f() : QUARREL_ORDERED.f();
   }

   public static float held(String drive, boolean free) {
      if (QUARREL.contains(drive)) {
         return free ? QUARREL_FREE.f() : QUARREL_ORDERED.f();
      } else if (free) {
         return 0.0F;
      } else if (HELD_WHOLE.contains(drive)) {
         return 1.0F;
      } else {
         return HELD_HALF.contains(drive) ? 0.5F : 0.0F;
      }
   }
}
