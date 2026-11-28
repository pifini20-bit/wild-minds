package com.wildminds.liveengine.anim.core.limb;

public final class LimbTuning {
   public static final double TURN_LIMB_DEAD_ZONE_DEG = 0.8;
   public static final double ATTITUDE_PROBE_HEADROOM = 1.0;
   public static final double ATTITUDE_START_SHARE = 0.5;
   public static final double ATTITUDE_LEAD_TICKS = 4.0;
   public static final double ATTITUDE_HOLD_TICKS = 3.0;
   public static final double ATTITUDE_MAX_SLOPE_DEG = 45.0;
   public static final double ATTITUDE_STILL_MOVE = 0.01;
   public static final int ATTITUDE_STILL_REPROBE_TICKS = 10;
   public static final double ATTITUDE_EPSILON = 0.001;
   public static final int ATTITUDE_STALE_TICKS = 2;
   public static final double ATTITUDE_RATE = 0.35;
   public static final double ATTITUDE_FALL_RATE = 1.0;
   public static final double ATTITUDE_MAX_TURN_DEG = 4.0;
   public static final double ATTITUDE_MAX_LIFT = 0.2;
   public static final double ATTITUDE_MAX_FALL = 1.0;
   public static final double FOOT_RATE = 0.4;
   public static final double FOOT_MAX_STEP = 0.3;
   public static final double STEP_TRIGGER_STILL = 0.6;
   public static final int STEP_TRIGGER_TICKS = 6;
   public static final double STEP_STAND_SPEED = 0.01;
   public static final double STEP_CLIP_LIFT = 0.15;
   public static final double STEP_LEASH_SHARE = 2.0;
   public static final double STEP_SPEED = 0.075;
   public static final double STEP_LIFT_SHARE = 0.25;
   public static final int STEP_LEAD_TICKS = 4;
   public static final double STEP_LEAD_SHARE = 1.0;
   public static final int STEP_TURN_TICKS = 6;
   public static final int STEP_TURN_SWING_TICKS = 2;
   public static final double STEP_SWING_TRAIL_SHARE = 0.4;
   public static final double STRIDE_SHARE = 0.85;
   public static final double LEAD_DROP_SHARE = 0.5;
   public static final int STRIDE_TICKS = 16;
   public static final double STRIDE_FLOOR_SHARE = 0.4;
   public static final double LIMB_STRAIGHT_SHARE = 0.985;
   public static final double PLANT_IN_SHARE = 0.5;
   public static final double PLANT_OUT_SHARE = 0.0;
   public static final double PLANT_LEASH_SHARE = 0.5;
   public static final double PLANT_HOP_LIFT = 0.25;
   public static final int PLANT_RELEASE_TICKS = 3;
   public static final double PLANT_LEAD_SHARE = 0.6;
   public static final double PLANT_TWIST_DEG = 40.0;
   public static final double PROBE_RISE = 1.1;
   public static final double STEP_PACE_HOME_SHARE = 4.0;
   public static final int STEP_TICKS = 8;
   public static final int STEP_PAIR_COOLDOWN = 1;
   public static final double STEP_ASKED_SHARE = 0.35;
   public static final int IMPACT_TICKS = 4;
   public static final double STEP_SUPPORT_TOLERANCE = 0.1;
   public static final int STEP_RELEASE_TICKS = 6;
   public static final int SWING_LOOK_TICKS = 3;
   public static final double SWING_RISE_RATE = 0.5;
   public static final double SWING_FALL_RATE = 0.6;
   public static final double STEP_LANDING_RATE = 0.5;
   public static final int CURL_SCAN = 8;
   public static final int CURL_STEPS = 8;
   public static final float FALL_CATCH_BLOCKS = 6.0F;
   public static final double ONE_G = 0.08;
   public static final double LOAD_SMOOTHING_TICKS = 1.5;

   private LimbTuning() {
   }
}
