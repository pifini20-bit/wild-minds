package pifini20bit.dominanceambitionbookofdragons.worldgen;

import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import net.minecraft.core.registries.Registries;

public class ModStructureProcessors {
   public static final Registrar<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor>> PROCESSORS = Services.registries().create(Registries.STRUCTURE_PROCESSOR, "dominanceambitionbookofdragons");
   public static final RegEntry<com.mojang.serialization.MapCodec<DragonSpawnProcessor>> DRAGON_SPAWN = PROCESSORS.register(
      "dragon_spawn", () -> DragonSpawnProcessor.CODEC
   );

   public static void register() {
   }
}
