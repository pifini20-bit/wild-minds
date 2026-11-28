package com.wildminds.liveengine.body.state;

public enum TransportMode {
   GROUNDED,
   AIRBORNE,
   AQUATIC,
   CLIMBING;

   private static final TransportMode[] VALUES = values();

   public static TransportMode fromOrdinal(int ordinal) {
      return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : GROUNDED;
   }
}
