package com.wildminds.liveengine.attack.runtime;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.attack.client.particle.AttackParticleOptions;
import com.wildminds.liveengine.attack.data.AttackDefinition;
import com.wildminds.liveengine.attack.data.EmissionConfig;
import com.wildminds.liveengine.attack.data.EmitterConfig;
import com.wildminds.liveengine.attack.data.ProjectileEmitter;
import com.wildminds.liveengine.attack.data.VisualEmitter;
import com.wildminds.liveengine.attack.entity.AttackProjectileEntity;
import com.wildminds.liveengine.attack.sim.BreathRandom;
import com.wildminds.liveengine.attack.sim.BreathStepper;
import com.wildminds.liveengine.body.registry.FaunaEntities;
import com.wildminds.liveengine.body.state.RiderMotion;
import com.wildminds.liveengine.chassis.FaunaBase;

public class AttackInvoker {
   public static final float IMPACT_SCALE_MIN = 1.0F;
   public static final float IMPACT_SCALE_FULL = 3.0F;
   public static final float IMPACT_SCALE_CAP = 4.5F;

   public static void spawn(AttackDefinition def, AttackContext ctx, float chargeScale) {
      Vec3 origin = ctx.origin().get();
      Vec3 direction = ctx.direction().get();
      List<EmitterConfig> emitters = def.emitters();

      for (int idx = 0; idx < emitters.size(); idx++) {
         if (emitters.get(idx) instanceof ProjectileEmitter pe) {
            spawnProjectileBurst(ctx, pe, idx, chargeScale, origin, direction);
         }
      }
   }

   public static void streamEmit(AttackDefinition def, AttackContext ctx, int tick) {
      Vec3 origin = ctx.origin().get();
      Vec3 direction = ctx.direction().get();
      List<EmitterConfig> emitters = def.emitters();

      for (int idx = 0; idx < emitters.size(); idx++) {
         if (emitters.get(idx) instanceof ProjectileEmitter pe && tick % Math.max(1, pe.emission().rateTicks()) == 0) {
            spawnProjectileBurst(ctx, pe, idx, 1.0F, origin, direction);
         }
      }
   }

   private static void spawnProjectileBurst(AttackContext ctx, ProjectileEmitter pe, int emitterIndex, float chargeScale, Vec3 origin, Vec3 direction) {
      EmissionConfig emission = pe.emission();
      RandomSource random = ctx.level().getRandom();
      float speed = pe.sim().speed();
      Vec3 carried = carried(ctx.owner());

      for (int i = 0; i < emission.count(); i++) {
         EmissionConfig.OffsetSample sample = emission.sample(direction, random, speed);
         Vec3 offset = sample.offset();
         AttackProjectileEntity proj = new AttackProjectileEntity(
            FaunaEntities.ATTACK_PROJECTILE.get(), ctx.level(), ctx.owner(), ctx.attackId(), chargeScale, emitterIndex
         );
         proj.setPos(origin.x + offset.x, origin.y + offset.y, origin.z + offset.z);
         proj.markLaunch();
         proj.setupTargetDirection(direction, speed, carried);
         int delayTicks = Math.round(sample.delay());
         proj.setDelayTicks(delayTicks);
         ctx.level().addFreshEntity(proj);
      }
   }

   public static Vec3 carried(Entity body) {
      if (body == null) {
         return Vec3.ZERO;
      } else if (!body.level().isClientSide()) {
         return body instanceof FaunaBase fauna ? RiderMotion.of(fauna) : body.getDeltaMovement();
      } else {
         return new Vec3(body.getX() - body.xo, body.getY() - body.yo, body.getZ() - body.zo);
      }
   }

   public static void spawnVisualParticles(Level level, Vec3 origin, Vec3 direction, ResourceLocation attackId, VisualEmitter visual, int emitterIndex) {
      spawnVisualParticles(level, origin, direction, attackId, visual, emitterIndex, 1.0F, level.getGameTime(), 0, Vec3.ZERO);
   }

   public static void spawnVisualParticles(
      Level level, Vec3 origin, Vec3 direction, ResourceLocation attackId, VisualEmitter visual, int emitterIndex, float progress
   ) {
      spawnVisualParticles(level, origin, direction, attackId, visual, emitterIndex, progress, level.getGameTime(), 0, Vec3.ZERO);
   }

   public static void spawnVisualParticles(
      Level level,
      Vec3 origin,
      Vec3 direction,
      ResourceLocation attackId,
      VisualEmitter visual,
      int emitterIndex,
      float progress,
      long runSeed,
      int tick,
      Vec3 carried
   ) {
      int count = scaledCount(visual.emission().count(), visual, progress);
      float sizeScale = scaledSize(visual, progress);

      for (int i = 0; i < count; i++) {
         long seed = BreathRandom.seedFor(runSeed, emitterIndex, tick, i);
         BreathStepper.Launch launch = BreathStepper.sample(visual, direction, seed);
         Vec3 at = origin.add(launch.offset()).add(carried.scale(launch.delay()));
         level.addAlwaysVisibleParticle(
            new AttackParticleOptions(attackId, emitterIndex, sizeScale, seed),
            at.x,
            at.y,
            at.z,
            launch.velocity().x + carried.x,
            launch.velocity().y + carried.y,
            launch.velocity().z + carried.z
         );
      }
   }

   public static int scaledCount(int count, VisualEmitter visual, float progress) {
      if (!visual.chargeScale().count()) {
         return count;
      } else {
         return progress <= 0.0F ? 0 : Math.max(1, Mth.ceil(count * Mth.clamp(progress, 0.0F, 1.0F)));
      }
   }

   public static float scaledSize(VisualEmitter visual, float progress) {
      return !visual.chargeScale().size() ? 1.0F : Mth.clamp(progress, 0.1F, 1.0F);
   }

   public static void spawnImpactParticles(ServerLevel level, Vec3 pos, ResourceLocation attackId, VisualEmitter visual, int emitterIndex, float share) {
      if (!(share < visual.minPower())) {
         float scale = impactScale(share);
         long runSeed = level.getGameTime() * 31L + Double.doubleToLongBits(pos.x + pos.z);
         double range = level.getServer().getPlayerList().getViewDistance() * 16.0;
         List<ServerPlayer> viewers = new ArrayList<>();

         for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos) <= range * range) {
               viewers.add(player);
            }
         }

         if (!viewers.isEmpty()) {
            for (int i = 0; i < visual.emission().count(); i++) {
               long seed = BreathRandom.seedFor(runSeed, emitterIndex, 0, i);
               BreathStepper.Launch launch = BreathStepper.sample(visual, Vec3.ZERO, seed);
               Vec3 at = pos.add(launch.offset().scale(scale));
               Vec3 velocity = launch.velocity().scale(scale);
               AttackParticleOptions options = new AttackParticleOptions(attackId, emitterIndex, scale, seed);

               for (ServerPlayer playerx : viewers) {
                  level.sendParticles(playerx, options, true, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
               }
            }
         }
      }
   }

   public static float impactScale(float share) {
      return Math.min(4.5F, 1.0F + 2.0F * Math.max(0.0F, share));
   }
}
