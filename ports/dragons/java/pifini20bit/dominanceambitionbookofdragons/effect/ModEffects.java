package pifini20bit.dominanceambitionbookofdragons.effect;

import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;

public final class ModEffects {
   public static final Registrar<MobEffect> MOB_EFFECTS = Services.registries().create(Registries.MOB_EFFECT, "dominanceambitionbookofdragons");
   public static final RegEntry<MobEffect> PARALYSIS = MOB_EFFECTS.register("paralysis", ParalysisEffect::new);

   private ModEffects() {
   }

   public static void register() {
   }
}
