package com.wildminds.liveengine.fauna.know;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.core.MindValue;

public final class KnowTuning {
   public static final int FIND_FAST_WINDOW_TICKS = 80;
   public static final float FIND_TAU_TICKS = 40.0F;
   public static final long PREDICT_CAP_TICKS = 40L;
   public static final float SEARCH_REACH_BODIES = 2.0F;
   public static final float NOISE_FIND_CEILING = 0.8F;
   public static final MindValue ROAR_PRESS = MindValue.derived(() -> 2.0F * CourtshipTuning.TOUCH_PRESS.f());
   public static final float ALARM_PER_CREATURE = 1.0F;
   public static final float ALARM_FIND_EXPONENT = 0.75F;
   public static final MindValue ALARM_HALF_LIFE_TICKS = MindValue.of("knowledge.alarm_half_life_ticks", 400.0);
   public static final MindValue ALARM_HALF_LIFE_SPREAD = MindValue.of("knowledge.alarm_half_life_spread", 0.4);
   public static final MindValue ANGER_HALF_LIFE_TICKS = MindValue.of("knowledge.anger_half_life_ticks", 1200.0);
   public static final float TRAPPED_RISE_PER_TICK = 4.1666668E-4F;
   public static final float TRAPPED_SOUR_PER_TICK = 8.333333E-5F;
   public static final float MEMORY_OF_FAMILIAR = 9.0F;
   public static final MindValue URGED_TICKS = MindValue.of("knowledge.urged_ticks", 600.0);
   public static final double WALKING_PACE = 0.05;
   public static final MindValue CORNERED_TURN = MindValue.of("knowledge.cornered_turn", 0.05F);
   public static final float STANDING_LINE = 0.005F;
   public static final MindValue SETTLE_IN_TICKS = MindValue.of("knowledge.settle_in_ticks", 100.0);
   public static final MindValue SURPRISE_ANGER = MindValue.of("knowledge.surprise_anger", 0.5);
   public static final MindValue SURPRISE_LEARNED = MindValue.of("acts.surprise.learned", 0.1);
   public static final MindValue OWNED_SURPRISE = MindValue.of("acts.surprise.owned_share", 0.2);
   public static final int SURPRISE_TELL_TICKS = 20;
   public static final MindValue PRESS_LEARNED = MindValue.of("acts.press.learned", 0.25);
   public static final MindValue BLOW_LEARNED = MindValue.of("acts.blow.learned", 0.5);
   public static final MindValue WITNESS_LEARNED = MindValue.of("acts.witness.learned", 0.25);
   public static final MindValue STARTLE_RING = MindValue.of("knowledge.startle_ring", 8.0);
   public static final double MARK_RADIUS = 6.0;
   public static final double MARK_MERGE_RADIUS = 3.0;
   public static final int MARK_LIFETIME_TICKS = 6000;
   public static final int MARK_CAPACITY = 8;
   public static final float MARK_PATH_COST = 8.0F;
   public static final float MARK_UNREACHABLE = 0.5F;
   public static final long FENCE_LIFETIME_TICKS = 3000L;
   public static final int CURIOSITY_DWELL_TICKS = 150;
   public static final double NOISE_CLEARED_RANGE = 3.0;
   public static final double NOISE_SEEN_MULTIPLE = 3.0;
   public static final float NOISE_SATURATION = 20.0F;
   public static final int NOISE_QUIET_TICKS = 100;
   public static final float NOISE_DECAY_PER_TICK = 0.025F;
   public static final float TERRITORY_MIN_RADIUS = 16.0F;
   public static final float TERRITORY_MAX_RADIUS = 64.0F;
   public static final float TERRITORY_DRIFT_EMA = 0.05F;
   public static final long EXILE_MIN_TICKS = 72000L;
   public static final long EXILE_MAX_TICKS = 168000L;
   public static final float FRESH_GROUND_CORE_MIN = 0.2F;
   public static final double TERRITORY_INWARD_BIAS_THRESHOLD = 0.7;
   public static final MindValue OFFER_SHADE_MAX = MindValue.of("knowledge.offer_shade_max", 0.9F);
   public static final int GROUND_PROBE_PERIOD = 100;
   public static final int GROUND_SCAN_STEP = 2;
   public static final int GROUND_CANDIDATE_CAP = 24;
   public static final float SHELTER_MIN_SCORE = 1.5F;
   public static final double SHELTER_SEARCH_SHARE = 0.5;
   public static final int BED_SEARCH_PERIOD = 400;
   public static final double VOUCH_RADIUS = 6.0;
   public static final int CHEST_HALF_LIFE_TICKS = 1200;
   public static final int CHEST_FORGET_TICKS = 24000;
   public static final int CHESTS_KEPT = 4;
   public static final int PERCH_INVITE_TICKS = 200;
   public static final double HERD_WALK = 0.05;
   public static final double COURAGE_RANGE = 16.0;
   public static final MindValue COURAGE_LIFT = MindValue.of("knowledge.courage_lift", 0.6F);
   public static final MindValue COURAGE_HALF_KIN = MindValue.of("knowledge.courage_half_kin", 2.0);
   public static final MindValue COURAGE_CALM = MindValue.of("knowledge.courage_calm", 1.6F);

   private KnowTuning() {
   }

   public static double alarmRetentionPerTick(float nervousness) {
      double halfLife = ALARM_HALF_LIFE_TICKS.i()
         * Mth.lerp(Mth.clamp(nervousness, 0.0F, 1.0F), 1.0 - ALARM_HALF_LIFE_SPREAD.d(), 1.0 + ALARM_HALF_LIFE_SPREAD.d());
      return Math.pow(0.5, 1.0 / halfLife);
   }

   public static float nerveGain(float nervousness) {
      return Mth.lerp(Mth.clamp(nervousness, 0.0F, 1.0F), 1.0F - (float)ALARM_HALF_LIFE_SPREAD.d(), 1.0F + (float)ALARM_HALF_LIFE_SPREAD.d());
   }

   public static double angerRetentionPerTick(float aggression) {
      return Math.pow(0.5, 1.0 / (ANGER_HALF_LIFE_TICKS.i() * nerveGain(aggression)));
   }
}
