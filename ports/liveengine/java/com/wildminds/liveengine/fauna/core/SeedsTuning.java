package com.wildminds.liveengine.fauna.core;

public final class SeedsTuning {
   public static final long SALT_STRIDE = 2654435769L;
   public static final int SHIFT_A = 15;
   public static final int MULTIPLIER = -2048144789;
   public static final int SHIFT_B = 13;
   public static final int MIX64_SHIFT_A = 30;
   public static final long MIX64_MULTIPLIER_A = -4658895280553007687L;
   public static final int MIX64_SHIFT_B = 27;
   public static final long MIX64_MULTIPLIER_B = -7723592293110705685L;
   public static final int MIX64_SHIFT_C = 31;

   private SeedsTuning() {
   }
}
