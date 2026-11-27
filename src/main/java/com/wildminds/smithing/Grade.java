package com.wildminds.smithing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.job.Quality;

/**
 * How well a part was made, kept on it: its forge score (how well it was heated and quenched: its durability) and its
 * anvil score (how well it was struck: its damage and digging speed), each 0 to 100; whether it has been polished at a
 * grindstone (unpolished work is held back); and who made it. A cast or a part shaped at a part builder is plain,
 * honest work (50 and 50); a part forged by hand can be anything from crude to a masterwork. The grades are the same
 * as villagers' work (Quality).
 */
public record Grade(int forge, int anvil, boolean polished, String maker) {
   public static final Codec<Grade> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.INT.optionalFieldOf("forge", 50).forGetter(Grade::forge),
      Codec.INT.optionalFieldOf("anvil", 50).forGetter(Grade::anvil),
      Codec.BOOL.optionalFieldOf("polished", true).forGetter(Grade::polished),
      Codec.STRING.optionalFieldOf("maker", "").forGetter(Grade::maker)
   ).apply(i, Grade::new));

   public static final Grade PLAIN = new Grade(50, 50, true, "");

   /** Its overall grade: the two scores together, less for want of polish. */
   public Quality quality() {
      int score = (this.forge + this.anvil) / 2 - (this.polished ? 0 : 15);
      return score < 30 ? Quality.CRUDE : score < 55 ? Quality.COMMON : score < 75 ? Quality.FINE : score < 90 ? Quality.SUPERIOR : Quality.MASTERWORK;
   }

   /** Times its durability, from its forge score. */
   public float durability() {
      return 0.8F + 0.4F * this.forge / 100.0F;
   }

   /** Times its damage and digging speed, from its anvil score (unpolished, a tenth less). */
   public float efficacy() {
      return (0.85F + 0.3F * this.anvil / 100.0F) * (this.polished ? 1.0F : 0.9F);
   }

   public Grade polish() {
      return new Grade(this.forge, this.anvil, true, this.maker);
   }

   public Grade refine(boolean durability, int by) {
      return durability ? new Grade(Math.min(100, this.forge + by), this.anvil, this.polished, this.maker)
         : new Grade(this.forge, Math.min(100, this.anvil + by), this.polished, this.maker);
   }

   /** A tool's, from its parts' (its head counts for most). */
   public static Grade blend(java.util.List<Grade> parts, String maker) {
      float f = 0;
      float a = 0;
      float w = 0;
      boolean polished = true;
      for (int i = 0; i < parts.size(); i++) {
         float weight = i == 0 ? 3.0F : 1.0F;
         Grade g = parts.get(i);
         f += g.forge * weight;
         a += g.anvil * weight;
         w += weight;
         polished &= g.polished;
      }

      return w == 0 ? PLAIN : new Grade(Math.round(f / w), Math.round(a / w), polished, maker);
   }
}
