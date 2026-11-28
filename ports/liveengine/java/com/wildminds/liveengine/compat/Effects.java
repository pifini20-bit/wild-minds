package com.wildminds.liveengine.compat;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import com.wildminds.liveengine.compat.v20.EffectsImpl;
import com.wildminds.liveengine.platform.registry.RegEntry;

public final class Effects {
   private Effects() {
   }

   public static boolean has(LivingEntity entity, RegEntry<MobEffect> effect) {
      return EffectsImpl.has(entity, effect);
   }

   public static boolean is(MobEffectInstance instance, RegEntry<MobEffect> effect) {
      return EffectsImpl.is(instance, effect);
   }

   public static boolean remove(LivingEntity entity, RegEntry<MobEffect> effect) {
      return EffectsImpl.remove(entity, effect);
   }

   public static MobEffectInstance instance(RegEntry<MobEffect> effect, int duration, int amplifier, boolean ambient, boolean visible, boolean showIcon) {
      return EffectsImpl.instance(effect, duration, amplifier, ambient, visible, showIcon);
   }

   public static Optional<MobEffectInstance> instance(ResourceLocation id, int duration, int amplifier) {
      return EffectsImpl.instance(id, duration, amplifier);
   }

   public static int levelOf(LivingEntity entity, ResourceLocation id) {
      return EffectsImpl.levelOf(entity, id);
   }
}
