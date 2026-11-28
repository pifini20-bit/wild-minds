package com.wildminds.liveengine.fauna.api;

public record Armament(boolean present, boolean ready, int fuelTicks, boolean stream, int chargeTicks, double reach, double blast, double path) {
   public static final Armament NONE = new Armament(false, false, 0, false, 0);

   public Armament(boolean present, boolean ready, int fuelTicks, boolean stream, int chargeTicks) {
      this(present, ready, fuelTicks, stream, chargeTicks, Double.POSITIVE_INFINITY);
   }

   public Armament(boolean present, boolean ready, int fuelTicks, boolean stream, int chargeTicks, double reach) {
      this(present, ready, fuelTicks, stream, chargeTicks, reach, 0.0, 0.0);
   }
}
