package pifini20bit.dominanceambitionbookofdragons.particle;

import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;

public class ModParticles {
   public static final Registrar<ParticleType<?>> PARTICLE_TYPES = Services.registries().create(Registries.PARTICLE_TYPE, "dominanceambitionbookofdragons");
   public static final RegEntry<SimpleParticleType> NIGHTMARE_JACKET_FLAME = PARTICLE_TYPES.register(
      "nightmare_jacket_flame", () -> new SimpleParticleType(false)
   );

   public static void register() {
   }
}
