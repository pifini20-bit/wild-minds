package com.wildminds.fauna;

import net.minecraft.util.Mth;

/**
 * A creature's slow needs, each from 0 to 1 (Dragons Library's fauna.reservoir.Reservoirs, and the play and curiosity
 * stores its play and sniff drives keep): fatigue builds while it is up and about (faster when it exerts itself) and is
 * slept off; loneliness (company) builds away from its kin and falls among them; the urge to play and curiosity build
 * slowly and are spent by playing and by looking into things.
 */
public final class Reservoirs {
   public static final String FATIGUE = "fatigue";
   public static final String COMPANY = "company";
   public static final String PLAY = "play";
   public static final String CURIOSITY = "curiosity";
   float fatigue;
   float company;
   float play;
   float curiosity;

   /** Each tick: {@code resting}, {@code exertion} (0 to 1), whether kin are about, and what is being spent. */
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
         default -> 0.0F;
      };
   }

   public void set(String name, float value) {
      switch (name) {
         case FATIGUE -> this.fatigue = clamp(value);
         case COMPANY -> this.company = clamp(value);
         case PLAY -> this.play = clamp(value);
         case CURIOSITY -> this.curiosity = clamp(value);
         default -> {
         }
      }
   }

   private static float clamp(float v) {
      return Float.isNaN(v) ? 0.0F : Mth.clamp(v, 0.0F, 1.0F);
   }
}
