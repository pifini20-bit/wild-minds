package com.wildminds.worldengine;

import com.wildminds.liveengine.Seeds;
import java.util.UUID;
import net.minecraft.util.Mth;

/**
 * A world's temper (the Live Engine's Temper, drawn from a world's seed instead of a creature's id): the same world, the
 * same temper, every time it loads. Restlessness, mercy and whimsy are drawn freely (pushed towards the ends: worlds
 * differ); wrath leans on restlessness less mercy; caprice on restlessness and whimsy; order on the want of caprice
 * (pulled towards the middle). Any side may be set instead (the settings' {@code world.temper}).
 */
public final class Temper {
   private final float[] values;

   private Temper(float[] values) {
      this.values = values;
   }

   /** The temper of a world of {@code seed}; {@code set} (by trait, -1 for drawn) set instead where it is 0 to 1. */
   public static Temper of(long seed, float[] set) {
      UUID id = new UUID(seed, Seeds.mix(seed ^ 0x5DEECE66DL));
      float restlessness = extreme(Seeds.unit(id, 2246822519L));
      float mercy = extreme(Seeds.unit(id, 3266489917L));
      float whimsy = extreme(Seeds.unit(id, 668265263L));
      float wrath = extreme(pull(Seeds.unit(id, 374761393L), (restlessness + 1.0F - mercy) / 2.0F));
      float caprice = extreme(pull(Seeds.unit(id, 2654435761L), (restlessness + whimsy) / 2.0F));
      float order = moderate(pull(Seeds.unit(id, 1597334677L), 1.0F - caprice));
      float[] raw = new float[Trait.values().length];
      raw[Trait.WRATH.ordinal()] = wrath;
      raw[Trait.MERCY.ordinal()] = mercy;
      raw[Trait.RESTLESSNESS.ordinal()] = restlessness;
      raw[Trait.WHIMSY.ordinal()] = whimsy;
      raw[Trait.ORDER.ordinal()] = order;
      raw[Trait.CAPRICE.ordinal()] = caprice;
      for (Trait t : Trait.values()) {
         float v = set != null && t.ordinal() < set.length ? set[t.ordinal()] : -1.0F;
         raw[t.ordinal()] = v >= 0.0F && v <= 1.0F ? v : Mth.clamp(raw[t.ordinal()], 0.0F, 1.0F);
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
