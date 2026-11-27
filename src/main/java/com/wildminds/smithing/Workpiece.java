package com.wildminds.smithing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A piece of hot metal being forged by hand: what metal, how many ingots of it, what it is being shaped into (empty
 * until a shape is chosen at the anvil), how many blows it has had and needs, the scores of those blows and of its
 * heat as they were struck, how hot it was (0 cold, 0.45 workable, 0.65 to 0.9 ideal, over 1 burning) and when; and
 * whether it has been quenched. It lives in tongs, on a forge or on an anvil; it cools in the air, never on the forge.
 */
public record Workpiece(String metal, int units, String shape, int strikes, int needed, int anvilSum, int heatSum, float heat, long at,
   int scale) {
   public static final Codec<Workpiece> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.STRING.fieldOf("metal").forGetter(Workpiece::metal),
      Codec.INT.fieldOf("units").forGetter(Workpiece::units),
      Codec.STRING.optionalFieldOf("shape", "").forGetter(Workpiece::shape),
      Codec.INT.optionalFieldOf("strikes", 0).forGetter(Workpiece::strikes),
      Codec.INT.optionalFieldOf("needed", 0).forGetter(Workpiece::needed),
      Codec.INT.optionalFieldOf("anvil", 0).forGetter(Workpiece::anvilSum),
      Codec.INT.optionalFieldOf("heat_score", 0).forGetter(Workpiece::heatSum),
      Codec.FLOAT.optionalFieldOf("heat", 0.0F).forGetter(Workpiece::heat),
      Codec.LONG.optionalFieldOf("at", 0L).forGetter(Workpiece::at),
      Codec.INT.optionalFieldOf("scale", 0).forGetter(Workpiece::scale)
   ).apply(i, Workpiece::new));

   /** Below this it will not move under the hammer. */
   public static final float WORKABLE = 0.45F;
   public static final float IDEAL_LOW = 0.65F;
   public static final float IDEAL_HIGH = 0.9F;
   /** Above this it scales (and loses quality). */
   public static final float BURNING = 1.0F;
   /** How fast it cools in the air, a tick. */
   static final float COOLING = 0.0035F;

   public static Workpiece of(Molten m, int units, float heat, long now) {
      return new Workpiece(m.id, units, "", 0, 0, 0, 0, heat, now, 0);
   }

   public @Nullable Molten molten() {
      return Molten.of(this.metal);
   }

   public @Nullable Part part() {
      return this.shape.isEmpty() ? null : Part.of(this.shape);
   }

   /** How hot it is now, having cooled in the air since it was last heated. */
   public float heatNow(long now) {
      return Math.max(0.0F, this.heat - COOLING * Math.max(0L, now - this.at));
   }

   /** It as it is now (cooled), its heat noted. */
   public Workpiece cooled(long now) {
      return this.withHeat(this.heatNow(now), now);
   }

   public Workpiece withHeat(float heat, long now) {
      return new Workpiece(this.metal, this.units, this.shape, this.strikes, this.needed, this.anvilSum, this.heatSum, heat, now, this.scale);
   }

   public Workpiece withUnits(int units) {
      return new Workpiece(this.metal, units, this.shape, this.strikes, this.needed, this.anvilSum, this.heatSum, this.heat, this.at, this.scale);
   }

   public Workpiece withShape(@Nullable Part p) {
      return new Workpiece(this.metal, this.units, p == null ? "" : p.id, 0, p == null ? 0 : blows(p), 0, 0, this.heat, this.at, this.scale);
   }

   public Workpiece struck(int anvil, int heat, int progress, long now, float cooledTo) {
      return new Workpiece(this.metal, this.units, this.shape, Math.min(this.needed, this.strikes + progress), this.needed, this.anvilSum + anvil * progress,
         this.heatSum + heat * progress, cooledTo, now, this.scale);
   }

   public Workpiece scaled() {
      return new Workpiece(this.metal, this.units, this.shape, this.strikes, this.needed, this.anvilSum, this.heatSum, this.heat, this.at, this.scale + 1);
   }

   /** Blows a part of {@code p} takes. */
   static int blows(Part p) {
      return 4 + p.cost * 3;
   }

   public boolean shaped() {
      return this.needed > 0 && this.strikes >= this.needed;
   }

   /** Its anvil score so far, 0 to 100. */
   public int anvilScore() {
      return this.strikes == 0 ? 0 : Math.max(0, Math.min(100, this.anvilSum / this.strikes - this.scale * 3));
   }

   /** How well it was kept at heat as it was struck, 0 to 100. */
   public int heatScore() {
      return this.strikes == 0 ? 0 : Math.max(0, Math.min(100, this.heatSum / this.strikes - this.scale * 4));
   }

   /** How a heat looks: "cherry red". */
   public static Component glow(float h) {
      if (h < 0.2F) {
         return Component.translatable("smithing.wildminds.heat.cold").withStyle(ChatFormatting.DARK_GRAY);
      } else if (h < WORKABLE) {
         return Component.translatable("smithing.wildminds.heat.dark").withStyle(ChatFormatting.DARK_RED);
      } else if (h < IDEAL_LOW) {
         return Component.translatable("smithing.wildminds.heat.red").withStyle(ChatFormatting.RED);
      } else if (h < 0.78F) {
         return Component.translatable("smithing.wildminds.heat.cherry").withStyle(ChatFormatting.RED);
      } else if (h < IDEAL_HIGH) {
         return Component.translatable("smithing.wildminds.heat.orange").withStyle(ChatFormatting.GOLD);
      } else if (h < BURNING) {
         return Component.translatable("smithing.wildminds.heat.yellow").withStyle(ChatFormatting.YELLOW);
      }

      return Component.translatable("smithing.wildminds.heat.white").withStyle(ChatFormatting.WHITE);
   }

   /** The colour it glows at {@code h} (its own colour, cold). */
   public static int colour(int metal, float h) {
      int glow;
      float t;
      if (h < WORKABLE) {
         glow = 0x8B1A00;
         t = Math.max(0.0F, (h - 0.15F) / (WORKABLE - 0.15F)) * 0.6F;
      } else if (h < IDEAL_LOW) {
         glow = 0xC02A08;
         t = 0.8F;
      } else if (h < 0.78F) {
         glow = 0xE0401A;
         t = 0.9F;
      } else if (h < IDEAL_HIGH) {
         glow = 0xFF8A2A;
         t = 0.95F;
      } else if (h < BURNING) {
         glow = 0xFFD860;
         t = 1.0F;
      } else {
         glow = 0xFFF6DC;
         t = 1.0F;
      }

      t = Math.max(0.0F, Math.min(1.0F, t));
      int r = Math.round(((metal >> 16) & 0xFF) * (1 - t) + ((glow >> 16) & 0xFF) * t);
      int g = Math.round(((metal >> 8) & 0xFF) * (1 - t) + ((glow >> 8) & 0xFF) * t);
      int b = Math.round((metal & 0xFF) * (1 - t) + (glow & 0xFF) * t);
      return (r << 16) | (g << 8) | b;
   }

   /** The hammer it takes: 1 for copper and gold, 2 for iron and its like, 3 for steel and netherite. */
   public static int tier(Molten m) {
      return switch (m) {
         case STEEL, NETHERITE, HEPATIZON -> 3;
         case IRON, AMETHYST_BRONZE, SLIMESTEEL, PIG_IRON -> 2;
         default -> 1;
      };
   }

   /** Whether {@code m} can be forged by hand (the metals with a tool material). */
   public static boolean forgeable(@Nullable Molten m) {
      return m != null && m.material != null;
   }
}
