package com.wildminds.liveengine.fauna.core;

public final class GazeTuning {
   public static final int WINDOW_TICKS = 100;
   public static final float CREATURE_SHARE = 0.7F;
   public static final float ASIDE_SHARE = 0.5F;
   public static final float ASIDE_DEG = 120.0F;
   public static final float ASIDE_DEG_WALKING = 25.0F;
   public static final double GAZE_REACH = 8.0;
   public static final double GAZE_NEAR = 2.0;
   public static final long WINDOW_SALT = 3L;
   public static final long PICK_SALT = 7L;
   public static final long ASIDE_SALT = 11L;

   private GazeTuning() {
   }
}
