package com.wildminds.liveengine.fauna.drive;

import com.wildminds.liveengine.fauna.core.MindValue;

public final class SurvivalTuning {
   public static final MindValue THREAT_THETA_BOLD = MindValue.derived(() -> maxThreatTheta() * 0.9F);
   public static final MindValue THREAT_THETA_TIMID = MindValue.of("survival.threat_theta_timid", 0.25);
   public static final int FLEE_DISTANCE = 24;
   public static final double SAFE_SPAN = 1.5;
   public static final float FLEE_URGENCY = 1.0F;
   public static final float RETREAT_REAIM_COS = (float)Math.cos(Math.PI / 8);
   public static final int FLEE_REAIM_MIN_TICKS = 20;
   public static final float[] FLEE_BEARINGS = new float[]{0.0F, 0.8F, -0.8F, 1.6F, -1.6F};
   public static final MindValue PREY_THETA = MindValue.line("survival.prey_theta", "aggression", 0.7F, 0.3F);
   public static final float PREY_DISTANCE_HALF = 0.5F;
   public static final float PREY_DISTANCE_EXPONENT = 1.5F;
   public static final float PREY_UNREACHABLE_GATE = 0.25F;
   public static final int PREY_PATIENCE_TICKS = 200;
   public static final float CONTRACT_FAR_FLOOR = 0.25F;
   public static final double WAR_SPAN = 48.0;
   public static final MindValue ENMITY_THETA = MindValue.line("survival.enmity_theta", "courage", 0.45F, 0.12F);
   public static final float ENMITY_URGENCY = 1.0F;
   public static final float PREY_SWITCH_BIAS = 2.0F;
   public static final float FORAGE_GIFT_FLOOR = 0.35F;
   public static final float APPETITE_ABSORB_PLACID = 0.4F;
   public static final float APPETITE_ABSORB_FIERCE = 0.95F;
   public static final float APPETITE_ABSORB_AXES = 2.0F;
   public static final float WARN_LEAD_SHARE = 0.6F;
   public static final float WARN_CEILING = 0.2F;
   public static final float WARN_LIKE_RELIEF = 0.75F;
   public static final float HUNT_URGENCY = 1.0F;
   public static final double STRIKE_RANGE = 3.0;
   public static final double FLEE_VANTAGE_MULTIPLE = 2.0;
   public static final int PATROL_MIN_INTERVAL_TICKS = 40;
   public static final int PATROL_IDLE_MULTIPLE = 4;
   public static final int PATROL_RANGE_MIN = 10;
   public static final int PATROL_RANGE_MAX = 40;
   public static final float PATROL_URGENCY = 1.0F;
   public static final MindValue STUCK_THETA = MindValue.of("survival.stuck_theta", 0.5);
   public static final float STUCK_DECAY_PER_THINK = 0.97F;
   public static final int STUCK_FAILURES_TO_ACT = 5;
   public static final float STUCK_PRESSURE_PER_FAILURE = 0.2F;
   public static final int STUCK_RUNG_TICKS = 40;
   public static final int UNSTICK_RANGE_MIN = 8;
   public static final int UNSTICK_RANGE_MAX = 24;
   public static final float UNSTICK_URGENCY = 1.0F;
   public static final float PANIC_FRACTION = 0.34F;
   public static final int PANIC_MEMORY_TICKS = 30;
   public static final float STARTLE_SPIKE = 0.5F;
   public static final MindValue PILFER_THETA = MindValue.line("survival.pilfer_theta", "boldness", 0.6F, 0.15F);

   private SurvivalTuning() {
   }

   private static float maxThreatTheta() {
      double ceiling = 0.7F;
      return (float)Math.pow((1.0 - ceiling) / ceiling, 0.25);
   }

   public static float preyLine(float aggression) {
      return PREY_THETA.at(aggression);
   }
}
