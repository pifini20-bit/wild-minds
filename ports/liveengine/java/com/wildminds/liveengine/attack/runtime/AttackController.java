package com.wildminds.liveengine.attack.runtime;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.attack.data.AttackDefinition;
import com.wildminds.liveengine.attack.data.delivery.BurstDelivery;
import com.wildminds.liveengine.attack.data.delivery.ChargedDelivery;
import com.wildminds.liveengine.attack.data.delivery.FuelConfig;
import com.wildminds.liveengine.attack.data.delivery.InstantDelivery;
import com.wildminds.liveengine.attack.data.delivery.StreamDelivery;

public class AttackController {
   private static final int IDLE = 0;
   private static final int CHARGING = 1;
   private static final int BURSTING = 2;
   public static final int PHASE_WINDUP = 3;
   public static final int PHASE_STREAMING = 4;

   public static void tick(AttackDefinition def, AttackContext ctx, AttackState state, boolean inputPressed) {
      if (state.getCooldown() > 0) {
         state.setCooldown(state.getCooldown() - 1);
      }

      if (def.delivery() instanceof InstantDelivery inst) {
         tickInstant(def, inst, ctx, state, inputPressed);
      } else if (def.delivery() instanceof ChargedDelivery charged) {
         tickCharged(def, charged, ctx, state, inputPressed);
      } else if (def.delivery() instanceof BurstDelivery burst) {
         tickBurst(def, burst, ctx, state, inputPressed);
      } else if (def.delivery() instanceof StreamDelivery stream) {
         tickStream(def, stream, ctx, state, inputPressed);
      }
   }

   private static void tickInstant(AttackDefinition def, InstantDelivery delivery, AttackContext ctx, AttackState state, boolean inputPressed) {
      if (!inputPressed || state.getCooldown() > 0) {
         state.setActive(false);
      } else if (ctx.isCrippled() == null || !ctx.isCrippled().getAsBoolean()) {
         if (ctx.tryConsumeStamina() == null || ctx.tryConsumeStamina().getAsBoolean()) {
            state.setChargeScale(1.0F);
            AttackInvoker.spawn(def, ctx, 1.0F);
            if (ctx.onFire() != null) {
               ctx.onFire().run();
            }

            state.setCooldown(delivery.cooldownTicks());
            state.setActive(true);
         }
      }
   }

   public static void cancel(AttackState state) {
      state.setPhase(0);
      state.setTimer(0);
      state.setChargeScale(0.0F);
      state.setActive(false);
   }

   private static void tickCharged(AttackDefinition def, ChargedDelivery delivery, AttackContext ctx, AttackState state, boolean inputPressed) {
      if (state.getCooldown() > 0) {
         state.setActive(false);
         state.setPhase(0);
      } else {
         if (inputPressed) {
            if (ctx.isCrippled() != null && ctx.isCrippled().getAsBoolean()) {
               state.setPhase(0);
               state.setActive(false);
               return;
            }

            state.setPhase(1);
            int timer = state.getTimer() + 1;
            state.setTimer(timer);
            float t = Mth.clamp((float)timer / delivery.chargeTimeTicks(), 0.0F, 1.0F);
            state.setChargeScale(Mth.lerp(t, delivery.minScale(), delivery.maxScale()));
            state.setActive(true);
         } else {
            if (state.getPhase() == 1) {
               float scale = state.getChargeScale();
               if (scale > delivery.minScale() && (ctx.tryConsumeStamina() == null || ctx.tryConsumeStamina().getAsBoolean())) {
                  AttackInvoker.spawn(def, ctx, scale);
                  if (ctx.onFire() != null) {
                     ctx.onFire().run();
                  }
               }

               state.setCooldown(delivery.cooldownTicks());
            }

            state.setPhase(0);
            state.setTimer(0);
            state.setChargeScale(0.0F);
            state.setActive(false);
         }
      }
   }

   private static void tickBurst(AttackDefinition def, BurstDelivery delivery, AttackContext ctx, AttackState state, boolean inputPressed) {
      if (state.getPhase() != 2) {
         if (!inputPressed || state.getCooldown() > 0) {
            state.setActive(false);
         } else if (ctx.isCrippled() == null || !ctx.isCrippled().getAsBoolean()) {
            state.setPhase(2);
            state.setChargeScale(delivery.rounds());
            state.setTimer(0);
            state.setActive(true);
         }
      } else {
         int timer = state.getTimer() - 1;
         state.setTimer(timer);
         if (timer <= 0) {
            int roundsLeft = (int)state.getChargeScale();
            if (roundsLeft > 0) {
               if (ctx.tryConsumeStamina() == null || ctx.tryConsumeStamina().getAsBoolean()) {
                  AttackInvoker.spawn(def, ctx, 1.0F);
                  if (ctx.onFire() != null) {
                     ctx.onFire().run();
                  }
               }

               state.setChargeScale(roundsLeft - 1);
               state.setTimer(delivery.roundIntervalTicks());
            } else {
               state.setPhase(0);
               state.setTimer(0);
               state.setActive(false);
               state.setCooldown(delivery.cooldownTicks());
            }
         }
      }
   }

   private static void tickStream(AttackDefinition def, StreamDelivery delivery, AttackContext ctx, AttackState state, boolean inputPressed) {
      regenFuel(delivery, state);
      if (state.getCooldown() > 0) {
         state.setActive(false);
         state.setPhase(0);
      } else if (!inputPressed) {
         if (state.getPhase() == 3 || state.getPhase() == 4) {
            stopStream(delivery, state);
         }
      } else if (ctx.isCrippled() != null && ctx.isCrippled().getAsBoolean()) {
         if (state.getPhase() == 3 || state.getPhase() == 4) {
            stopStream(delivery, state);
         }
      } else if (state.getPhase() == 0) {
         state.setPhase(3);
         state.setTimer(delivery.windupTicks());
         state.setActive(true);
      } else if (state.getPhase() == 3) {
         int timer = state.getTimer() - 1;
         state.setTimer(timer);
         if (timer <= 0) {
            state.setPhase(4);
            state.setTimer(0);
         }
      } else {
         int ticksActive = state.getTimer() + 1;
         state.setTimer(ticksActive);
         if (ctx.tryConsumeStamina() != null && !ctx.tryConsumeStamina().getAsBoolean()) {
            stopStream(delivery, state);
         } else {
            float fuel = Math.max(0.0F, state.getFuel() - delivery.fuel().drainPerTick());
            state.setFuel(fuel);
            if (ticksActive < delivery.maxDurationTicks() && !(fuel <= 0.0F)) {
               if ((ticksActive - 1) % Math.max(1, delivery.fireRate()) == 0 && ctx.onFire() != null) {
                  ctx.onFire().run();
               }

               AttackInvoker.streamEmit(def, ctx, ticksActive);
            } else {
               stopStream(delivery, state);
            }
         }
      }
   }

   private static void stopStream(StreamDelivery delivery, AttackState state) {
      boolean fuelEmpty = state.getFuel() <= 0.0F;
      state.setPhase(0);
      state.setTimer(fuelEmpty ? delivery.fuel().rechargeTicks() : 0);
      state.setCooldown(delivery.cooldownTicks());
      state.setActive(false);
   }

   private static void regenFuel(StreamDelivery delivery, AttackState state) {
      if (state.getPhase() == 0) {
         int timer = state.getTimer();
         if (timer > 0) {
            state.setTimer(timer - 1);
         } else {
            FuelConfig fuel = delivery.fuel();
            float current = state.getFuel();
            if (current < fuel.max()) {
               state.setFuel(Math.min((float)fuel.max(), current + fuel.regenPerSec() / 20.0F));
            }
         }
      }
   }
}
