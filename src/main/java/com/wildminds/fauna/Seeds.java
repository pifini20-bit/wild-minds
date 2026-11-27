package com.wildminds.fauna;

import java.util.UUID;

/** Stable draws from a creature's own id (Dragons Library's fauna.core.Seeds): the same creature, the same draws, always. */
public final class Seeds {
   private Seeds() {
   }

   public static int mix(UUID id, long salt) {
      long wide = id.getMostSignificantBits();
      wide ^= id.getLeastSignificantBits() * 2654435769L;
      wide ^= salt * 2654435769L;
      int h = (int)(wide ^ wide >>> 32);
      h ^= h >>> 15;
      h *= -2048144789;
      h ^= h >>> 13;
      return h & Integer.MAX_VALUE;
   }

   public static long mix(long z) {
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      return z ^ z >>> 31;
   }

   /** A draw in [0, 1) from {@code id} and {@code salt}. */
   public static float unit(UUID id, long salt) {
      return (float)(mix(id, salt) % 100000) / 100000.0F;
   }
}
