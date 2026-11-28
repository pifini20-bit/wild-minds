package com.wildminds.liveengine.anim.core.model.codec;

public final class SplitMix {
   private SplitMix() {
   }

   public static long next(long seed, int n) {
      long z = seed + -7046029254386353131L * (n + 1L);
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      return z ^ z >>> 31;
   }
}
