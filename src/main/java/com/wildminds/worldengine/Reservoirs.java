package com.wildminds.worldengine;

import net.minecraft.util.Mth;

/**
 * A world's slow pressures, each from 0 to 1 (the Live Engine's Reservoirs, for a world), built each second and spent by
 * the events that answer them: tension builds through quiet while anyone is about (faster in a wrathful world) and is
 * spent by danger; the sky's pressure builds through fair weather, falls while it rains, and is spent by a storm; wonder
 * builds slowly (faster in a whimsical world) and is spent by a wonder; bounty builds from the hardship of those in the
 * world (faster in a merciful one) and is spent by a boon; trade builds while a road lies near someone (faster in an
 * orderly world) and is spent by a caravan; stillness builds while nothing at all is happening and lowers every
 * event's threshold (a world that has been quiet long wants something to happen), and falls while something does.
 */
public final class Reservoirs {
   public static final String TENSION = "tension";
   public static final String PRESSURE = "pressure";
   public static final String WONDER = "wonder";
   public static final String BOUNTY = "bounty";
   public static final String TRADE = "trade";
   public static final String STILLNESS = "stillness";
   public static final String[] ALL = {TENSION, PRESSURE, WONDER, BOUNTY, TRADE, STILLNESS};
   float tension;
   float pressure;
   float wonder;
   float bounty;
   float trade;
   float stillness;

   /** What it built on, this second. */
   public record Inputs(boolean peopled, boolean raining, boolean quiet, boolean roadNear, float hardship) {
   }

   /**
    * One second: {@code rate} is how fast things build (the settings' event rate, and its restlessness), {@code temper}
    * the world's.
    */
   void tick(Inputs in, float rate, Temper temper, float seconds) {
      float r = rate * seconds;
      if (in.peopled()) {
         this.tension = clamp(this.tension + r / 1800.0F * (0.5F + temper.get(Trait.WRATH)));
         this.wonder = clamp(this.wonder + r / 1200.0F * (0.5F + temper.get(Trait.WHIMSY)));
         this.bounty = clamp(this.bounty + r * (in.hardship() / 120.0F * (0.3F + temper.get(Trait.MERCY)) + temper.get(Trait.MERCY) / 3600.0F));
      }

      this.pressure = clamp(in.raining() ? this.pressure - seconds / 300.0F : this.pressure + r / 1500.0F * (0.6F + 0.8F * temper.get(Trait.WRATH)));
      if (in.roadNear()) {
         this.trade = clamp(this.trade + r / 600.0F * (0.5F + temper.get(Trait.ORDER)));
      }

      this.stillness = clamp(in.quiet() ? this.stillness + (in.peopled() ? r / 900.0F : 0.0F) : this.stillness - seconds / 60.0F);
   }

   public float level(String name) {
      return switch (name) {
         case TENSION -> this.tension;
         case PRESSURE -> this.pressure;
         case WONDER -> this.wonder;
         case BOUNTY -> this.bounty;
         case TRADE -> this.trade;
         case STILLNESS -> this.stillness;
         default -> 0.0F;
      };
   }

   public void set(String name, float value) {
      switch (name) {
         case TENSION -> this.tension = clamp(value);
         case PRESSURE -> this.pressure = clamp(value);
         case WONDER -> this.wonder = clamp(value);
         case BOUNTY -> this.bounty = clamp(value);
         case TRADE -> this.trade = clamp(value);
         case STILLNESS -> this.stillness = clamp(value);
         default -> {
         }
      }
   }

   /** {@code share} (0 to 1) of {@code name} spent. */
   public void spend(String name, float share) {
      this.set(name, this.level(name) * (1.0F - Mth.clamp(share, 0.0F, 1.0F)));
   }

   private static float clamp(float v) {
      return Float.isNaN(v) ? 0.0F : Mth.clamp(v, 0.0F, 1.0F);
   }

   @Override
   public String toString() {
      return String.format(java.util.Locale.ROOT, "tension=%.2f pressure=%.2f wonder=%.2f bounty=%.2f trade=%.2f stillness=%.2f", this.tension,
         this.pressure, this.wonder, this.bounty, this.trade, this.stillness);
   }
}
