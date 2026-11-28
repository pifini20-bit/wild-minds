package com.wildminds.liveengine.fauna.know;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.core.MindValue;

public final class MannerTuning {
   public static final MindValue PRESENT = MindValue.of("manner.present", 0.15F);
   public static final MindValue DISPLAY = MindValue.derived(() -> 1.0F - PRESENT.f());
   public static final MindValue CROUCH_DISCOUNT = MindValue.of("manner.crouch_discount", 0.35F);
   public static final MindValue ARMOUR_WEIGHT = MindValue.of("manner.armour_weight", 0.3F);
   public static final MindValue SOFT_MAX_SHARE = MindValue.of("manner.soft_max_share", 0.4F);
   public static final float REFERENCE_SPEED = 0.36F;
   public static final MindValue PRESS_HALF_LIFE_TICKS = MindValue.derived(() -> KnowTuning.ALARM_HALF_LIFE_TICKS.i() / 5);
   public static final MindValue PRESS_CHARGE_PER_TICK = MindValue.derived(() -> 1.0 / (2.0 * PRESS_HALF_LIFE_TICKS.i()));
   public static final MindValue REACH_LOUD = MindValue.of("manner.reach_loud", 2.0);
   public static final float GAIN_PRESENT = 1.0F;
   public static final MindValue GAIN_LOUD = MindValue.of("manner.gain_loud", 1.8F);
   public static final double PRESS_RISE_PER_TICK = 1.0 - Math.pow(0.5, 0.025);

   private MannerTuning() {
   }

   public static double pressRetentionPerTick(float nervousness) {
      double halfLife = PRESS_HALF_LIFE_TICKS.i()
         * Mth.lerp(Mth.clamp(nervousness, 0.0F, 1.0F), 1.0 - KnowTuning.ALARM_HALF_LIFE_SPREAD.d(), 1.0 + KnowTuning.ALARM_HALF_LIFE_SPREAD.d());
      return Math.pow(0.5, 1.0 / halfLife);
   }
}
