package com.wildminds.fauna;

import java.util.UUID;
import net.minecraft.util.Mth;

/**
 * A creature's temper (Dragons Library's fauna.identity.Temper): drawn once from its id, so it is the same creature every
 * time it loads, and kept within its species' bands. Bravery, energy and sympathy are drawn freely (pushed towards the
 * ends: individuals differ); aggression leans on energy and bravery less sympathy; dominance on the mean of energy,
 * bravery and aggression (pulled towards the middle); nervousness on energy less bravery.
 */
public final class Temper {
   private final float[] values;

   private Temper(float[] values) {
      this.values = values;
   }

   public static Temper of(UUID id, Species species) {
      float bravery = extreme(Seeds.unit(id, 3030900749L));
      float energy = extreme(Seeds.unit(id, 3840310289L));
      float sympathy = extreme(Seeds.unit(id, 1394055697L));
      float aggression = extreme(pull(Seeds.unit(id, 2791564625L), (energy + bravery) * (1.0F - sympathy) / 2.0F));
      float dominance = moderate(pull(Seeds.unit(id, 3492813335L), (energy + bravery + aggression) / 3.0F));
      float nervousness = extreme(pull(Seeds.unit(id, 1588004178L), (energy - bravery + 1.0F) / 2.0F));
      float[] raw = new float[Trait.values().length];
      raw[Trait.AGGRESSION.ordinal()] = aggression;
      raw[Trait.BRAVERY.ordinal()] = bravery;
      raw[Trait.DOMINANCE.ordinal()] = dominance;
      raw[Trait.ENERGY.ordinal()] = energy;
      raw[Trait.NERVOUSNESS.ordinal()] = nervousness;
      raw[Trait.SYMPATHY.ordinal()] = sympathy;
      for (Trait t : Trait.values()) {
         float[] band = species.band(t);
         float lo = Mth.clamp(Math.min(band[0], band[1]), 0.0F, 1.0F);
         float hi = Mth.clamp(Math.max(band[0], band[1]), 0.0F, 1.0F);
         raw[t.ordinal()] = Mth.lerp(Mth.clamp(raw[t.ordinal()], 0.0F, 1.0F), lo, hi);
      }

      return new Temper(raw);
   }

   public float get(Trait trait) {
      return this.values[trait.ordinal()];
   }

   private static float pull(float draw, float target) {
      return Mth.lerp(0.6F, draw, Mth.clamp(target, 0.0F, 1.0F));
   }

   private static float extreme(float value) {
      return skew(value, 0.6F);
   }

   private static float moderate(float value) {
      return skew(value, 1.6666666F);
   }

   private static float skew(float value, float exponent) {
      float c = Mth.clamp(value, 0.0F, 1.0F);
      float moved = (float)Math.pow(Math.abs(c - 0.5F) * 2.0F, exponent) / 2.0F;
      return c < 0.5F ? 0.5F - moved : 0.5F + moved;
   }

   @Override
   public String toString() {
      StringBuilder out = new StringBuilder();
      for (Trait t : Trait.values()) {
         out.append(out.isEmpty() ? "" : " ").append(t.name().toLowerCase(java.util.Locale.ROOT)).append('=').append(String.format(java.util.Locale.ROOT, "%.2f", this.get(t)));
      }

      return out.toString();
   }
}
