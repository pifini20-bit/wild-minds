package com.wildminds.liveengine.attack.impact.builtin;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.attack.data.ImpactConfig;
import com.wildminds.liveengine.attack.data.impact.ExplosionImpact;
import com.wildminds.liveengine.attack.entity.AttackProjectileEntity;
import com.wildminds.liveengine.attack.impact.ImpactEffect;
import com.wildminds.liveengine.config.WorldRules;
import com.wildminds.liveengine.network.BlastKnockMessage;
import com.wildminds.liveengine.network.FaunaNetwork;

public class ExplosionEffect implements ImpactEffect {
   private static final double BLAST_RANGE_SQR = 4096.0;

   public static float computePower(float chargeScale, ExplosionImpact ex) {
      return Mth.lerp(chargeScale, ex.minPower(), ex.maxPower());
   }

   public static float computePower(float chargeScale, float speedRatio, ExplosionImpact ex) {
      return ex.power(chargeScale, speedRatio);
   }

   @Override
   public boolean apply(AttackProjectileEntity projectile, HitResult hit, ImpactConfig config) {
      ExplosionImpact ex = (ExplosionImpact)config;
      float power = computePower(projectile.getChargeScale(), projectile.speedRatio(), ex);
      if (power > 0.0F && projectile.level() instanceof ServerLevel level) {
         Entity shooter = projectile.getOwner();
         boolean breaks = ex.breaksBlocks() && WorldRules.mayBreakBlocks(level);
         boolean fire = ex.setsFire() && WorldRules.maySetFire(level);
         ExplosionInteraction interaction = breaks ? ExplosionInteraction.TNT : ExplosionInteraction.NONE;
         Vec3 pos = hit != null ? hit.getLocation() : projectile.position();
         detonate(level, projectile, projectile.damageSources().explosion(projectile, shooter), pos, power, fire, interaction);
      }

      projectile.discard();
      return true;
   }

   private static void detonate(ServerLevel level, Entity source, DamageSource damage, Vec3 pos, float power, boolean fire, ExplosionInteraction interaction) {
      Explosion blast = level.explode(source, damage, null, pos.x(), pos.y, pos.z(), power, fire, interaction, false);
      ParticleOptions puff = power >= 2.0F && blast.interactsWithBlocks() ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION;
      float pitch = (1.0F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.2F) * 0.7F;
      level.playSound(null, pos.x(), pos.y, pos.z(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, pitch);

      for (ServerPlayer player : level.players()) {
         if (!(player.distanceToSqr(pos) >= 4096.0)) {
            level.sendParticles(player, puff, true, pos.x(), pos.y, pos.z(), 0, 1.0, 0.0, 0.0, 1.0);
            Vec3 knock = (Vec3)blast.getHitPlayers().get(player);
            if (knock != null) {
               FaunaNetwork.sendToPlayer(new BlastKnockMessage(knock), player);
            }
         }
      }
   }
}
