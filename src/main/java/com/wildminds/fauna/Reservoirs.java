package com.wildminds.fauna;

import net.minecraft.util.Mth;

/**
 * A creature's slow needs, each from 0 to 1 (Dragons Library's fauna.reservoir.Reservoirs, and the play and curiosity
 * stores its play and sniff drives keep): fatigue builds while it is up and about (faster when it exerts itself) and is
 * slept off; loneliness (company) builds away from its kin and falls among them; the urge to play and curiosity build
 * slowly and are spent by playing and by looking into things; hunger and thirst (for those that graze and drink) build
 * as it goes about and are spent grazing and drinking.
 */
public final class Reservoirs {
   public static final String FATIGUE = "fatigue";
   public static final String COMPANY = "company";
   public static final String PLAY = "play";
   public static final String CURIOSITY = "curiosity";
   public static final String HUNGER = "hunger";
   public static final String THIRST = "thirst";
   float fatigue;
   float hunger;
   float thirst;
   float company;
   float play;
   float curiosity;

   /** Each tick: {@code resting}, {@code exertion} (0 to 1), whether kin are about, and what is being spent. */
   /** Hunger and thirst: built up as it goes about (if it eats and drinks at all), spent grazing and drinking. */
   void tickBody(boolean eats, boolean drinks, boolean grazing, boolean drinking, float exertion) {
      if (eats) {
         this.hunger = clamp(grazing ? this.hunger - 1.0F / 160.0F : this.hunger + 1.0F / 3000.0F * (1.0F + exertion));
      }

      if (drinks) {
         this.thirst = clamp(drinking ? this.thirst - 1.0F / 120.0F : this.thirst + 1.0F / 6000.0F * (1.0F + 2.0F * exertion));
      }
   }

   void tick(boolean resting, float exertion, boolean inCompany, boolean playing, boolean investigating) {
      this.fatigue = clamp(resting ? this.fatigue - 1.0F / 400.0F : this.fatigue + 1.0F / 6000.0F * (1.0F + 2.0F * exertion));
      this.company = clamp(inCompany ? this.company - 1.0F / 60.0F : this.company + 1.0F / 1200.0F);
      this.play = clamp(playing ? this.play - 1.0F / 300.0F : this.play + 1.0F / 3600.0F);
      this.curiosity = clamp(investigating ? this.curiosity - 1.0F / 400.0F : this.curiosity + 1.0F / 2400.0F);
   }

   public float level(String name) {
      return switch (name) {
         case FATIGUE -> this.fatigue;
         case COMPANY -> this.company;
         case PLAY -> this.play;
         case CURIOSITY -> this.curiosity;
         case HUNGER -> this.hunger;
         case THIRST -> this.thirst;
         default -> 0.0F;
      };
   }

   public void set(String name, float value) {
      switch (name) {
         case FATIGUE -> this.fatigue = clamp(value);
         case COMPANY -> this.company = clamp(value);
         case PLAY -> this.play = clamp(value);
         case CURIOSITY -> this.curiosity = clamp(value);
         case HUNGER -> this.hunger = clamp(value);
         case THIRST -> this.thirst = clamp(value);
         default -> {
         }
      }
   }

   private static float clamp(float v) {
      return Float.isNaN(v) ? 0.0F : Mth.clamp(v, 0.0F, 1.0F);
   }
}
