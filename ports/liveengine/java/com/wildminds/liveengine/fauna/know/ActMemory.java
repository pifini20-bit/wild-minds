package com.wildminds.liveengine.fauna.know;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class ActMemory {
   private final int halfLife;
   private final Map<UUID, float[]> counts = new HashMap<>();
   private final Map<UUID, float[]> passed = new HashMap<>();
   private final Map<UUID, Long> stamps = new HashMap<>();

   ActMemory(int halfLife) {
      this.halfLife = halfLife;
   }

   float[] counts(UUID id, long now) {
      float[] held = this.counts.computeIfAbsent(id, c -> new float[Courtship.Act.values().length]);
      long last = this.stamps.getOrDefault(id, now);
      if (now > last) {
         float keep = (float)Math.pow(0.5, (double)(now - last) / this.halfLife);
         float[] missed = this.passed(id);

         for (int i = 0; i < held.length; i++) {
            held[i] *= keep;
            missed[i] *= keep;
         }
      }

      this.stamps.put(id, now);
      return held;
   }

   float[] passed(UUID id) {
      return this.passed.computeIfAbsent(id, c -> new float[Courtship.Act.values().length]);
   }

   float had(UUID id, int slot, long now) {
      return 1.0F - (float)Math.pow(CourtshipTuning.HAD_PAY_RETAIN.f(), this.counts(id, now)[slot]);
   }

   void forget(UUID id) {
      this.counts.remove(id);
      this.passed.remove(id);
      this.stamps.remove(id);
   }
}
