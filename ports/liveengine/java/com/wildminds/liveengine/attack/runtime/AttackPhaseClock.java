package com.wildminds.liveengine.attack.runtime;

import net.minecraft.util.Mth;

public final class AttackPhaseClock {
   private AttackPhaseClock.Phase phase = AttackPhaseClock.Phase.IDLE;
   private float progress = 0.0F;
   private boolean wasCharging;
   private boolean wasBreathing;
   private int lastFiringTicks;
   private int chargeStartTick = Integer.MIN_VALUE;
   private int windupSeen = 0;

   public void update(AttackPhaseClock.Inputs in, AttackPhaseClock.Clocks clocks, int tick) {
      boolean firingRose = in.firingTicks() > 0 && this.lastFiringTicks == 0;
      boolean breathingRose = in.breathing() && !this.wasBreathing;
      if (firingRose || breathingRose) {
         this.phase = AttackPhaseClock.Phase.RELEASE;
         this.progress = 1.0F;
      } else if (in.breathing()) {
         this.phase = AttackPhaseClock.Phase.FIRE;
         this.progress = 1.0F;
      } else if (in.firingTicks() > 0) {
         this.phase = AttackPhaseClock.Phase.FIRE;
         this.progress = Mth.clamp((float)in.firingTicks() / Math.max(1, clocks.firingTotalTicks()), 0.0F, 1.0F);
      } else if (in.windupTicks() > 0) {
         this.windupSeen = Math.max(this.windupSeen, in.windupTicks());
         int total = Math.max(1, Math.max(this.windupSeen, clocks.windupTotalTicks()));
         this.phase = AttackPhaseClock.Phase.CHARGE;
         this.progress = Mth.clamp(1.0F - (float)in.windupTicks() / total, 0.0F, 1.0F);
      } else if (in.charging()) {
         if (!this.wasCharging) {
            this.chargeStartTick = tick;
         }

         int held = Math.max(0, tick - this.chargeStartTick);
         this.phase = AttackPhaseClock.Phase.CHARGE;
         this.progress = Mth.clamp((float)held / Math.max(1, clocks.chargeTimeTicks()), 0.0F, 1.0F);
      } else {
         this.phase = AttackPhaseClock.Phase.IDLE;
         this.progress = 0.0F;
         this.windupSeen = 0;
      }

      this.wasCharging = in.charging();
      this.wasBreathing = in.breathing();
      this.lastFiringTicks = in.firingTicks();
   }

   public AttackPhaseClock.Phase phase() {
      return this.phase;
   }

   public float progress() {
      return this.progress;
   }

   public boolean releasedThisTick() {
      return this.phase == AttackPhaseClock.Phase.RELEASE;
   }

   public float glow() {
      return switch (this.phase) {
         case IDLE -> 0.0F;
         case CHARGE, FIRE -> this.progress;
         case RELEASE -> 1.0F;
      };
   }

   public record Clocks(int chargeTimeTicks, int windupTotalTicks, int firingTotalTicks) {
   }

   public record Inputs(boolean charging, int firingTicks, int windupTicks, boolean breathing) {
   }

   public static enum Phase {
      IDLE,
      CHARGE,
      RELEASE,
      FIRE;
   }
}
