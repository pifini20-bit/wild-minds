package com.wildminds.fauna;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * What a kind of creature is like (Dragons Library's fauna.api.SpeciesProfile, the parts a wild creature needs): the band
 * each side of its temper falls in, how far it sees, how close its kin keep (its flock) and strangers may come (its
 * personal space) and how far from what it fears it feels safe, at an ordinary size, and how strongly each drive bids in it (1 unless set; 0 leaves it out).
 */
public final class Species {
   final String name;
   final EnumMap<Trait, float[]> bands = new EnumMap<>(Trait.class);
   final Map<String, Float> weights = new HashMap<>();
   double sight = 48.0;
   double flock = 20.0;
   double space = 8.0;
   double safe = 24.0;

   public Species(String name) {
      this.name = name;
   }

   public Species band(Trait trait, float lo, float hi) {
      this.bands.put(trait, new float[]{lo, hi});
      return this;
   }

   public Species weight(String drive, float weight) {
      this.weights.put(drive, weight);
      return this;
   }

   public Species sight(double sight) {
      this.sight = sight;
      return this;
   }

   public Species flock(double flock) {
      this.flock = flock;
      return this;
   }

   public Species space(double space) {
      this.space = space;
      return this;
   }

   /** How far from what it fears it feels safe (blocks; it runs to half again as far from what alarmed it most). */
   public Species safe(double safe) {
      this.safe = safe;
      return this;
   }

   float[] band(Trait trait) {
      return this.bands.getOrDefault(trait, new float[]{0.0F, 1.0F});
   }

   public float weight(String drive) {
      return this.weights.getOrDefault(drive, 1.0F);
   }

   @Override
   public String toString() {
      return this.name;
   }
}
