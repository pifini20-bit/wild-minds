package com.wildminds.liveengine.compat.v26;

import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import com.wildminds.liveengine.platform.registry.RegEntry;

public final class EffectsImpl {
   private EffectsImpl() {
   }

   public static boolean has(LivingEntity entity, RegEntry<MobEffect> effect) {
      return entity.hasEffect(effect.holder());
   }

   public static boolean is(MobEffectInstance instance, RegEntry<MobEffect> effect) {
      return instance.getEffect().value() == effect.get();
   }

   public static boolean remove(LivingEntity entity, RegEntry<MobEffect> effect) {
      return entity.removeEffect(effect.holder());
   }

   public static MobEffectInstance instance(RegEntry<MobEffect> effect, int duration, int amplifier, boolean ambient, boolean visible, boolean showIcon) {
      return new MobEffectInstance(effect.holder(), duration, amplifier, ambient, visible, showIcon);
   }

   public static Optional<MobEffectInstance> instance(Identifier id, int duration, int amplifier) {
      return BuiltInRegistries.MOB_EFFECT.get(id).map(effect -> new MobEffectInstance(effect, duration, amplifier));
   }

   public static int levelOf(LivingEntity entity, Identifier id) {
      MobEffectInstance held = BuiltInRegistries.MOB_EFFECT.get(id).map(entity::getEffect).orElse(null);
      return held == null ? -1 : held.getAmplifier();
   }
}
