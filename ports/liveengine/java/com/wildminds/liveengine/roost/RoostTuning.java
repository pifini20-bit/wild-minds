package com.wildminds.liveengine.roost;

public final class RoostTuning {
   public static final int HEARTBEAT_TICKS = 200;
   public static final int SEARCH_TICKS = 20;
   public static final int CLAIM_REACH = 8;
   public static final int CANDIDATES = 4;
   public static final long STALE_TICKS = 24000L;
   public static final long CONQUEST_WINDOW_TICKS = 1200L;
   public static final int EXTRA_SLOTS = 1;
   public static final int MAX_BLOCKS = 9;

   private RoostTuning() {
   }
}
