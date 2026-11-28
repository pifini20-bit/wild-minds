package com.wildminds.liveengine.body.effect;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;

public final class FaunaEffects {
   public static final Registrar<MobEffect> MOB_EFFECTS = Services.registries().create(Registries.MOB_EFFECT, "liveengine");
   public static final RegEntry<MobEffect> INJURY = MOB_EFFECTS.register("injury", InjuryEffect::new);

   public static void register() {
   }

   private FaunaEffects() {
   }
}
