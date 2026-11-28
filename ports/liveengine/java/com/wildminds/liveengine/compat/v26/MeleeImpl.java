package com.wildminds.liveengine.compat.v26;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class MeleeImpl {
   private MeleeImpl() {
   }

   public static float damage(LivingEntity attacker, Entity target, DamageSource source, float base) {
      return attacker.level() instanceof net.minecraft.server.level.ServerLevel level ? EnchantmentHelper.modifyDamage(level, attacker.getMainHandItem(), target, source, base) : base;
   }

   public static float knockback(LivingEntity attacker, Entity target, DamageSource source, float base) {
      return attacker.level() instanceof net.minecraft.server.level.ServerLevel level ? EnchantmentHelper.modifyKnockback(level, attacker.getMainHandItem(), target, source, base) : base;
   }

   public static void postAttack(LivingEntity attacker, Entity target, DamageSource source) {
      if (attacker.level() instanceof net.minecraft.server.level.ServerLevel level) {
         EnchantmentHelper.doPostAttackEffects(level, target, source);
      }
   }
}
