package pifini20bit.dominanceambitionbookofdragons.worldgen;

import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;

public class ModStructureProcessors {
   public static final Registrar<StructureProcessorType<?>> PROCESSORS = Services.registries().create(Registries.STRUCTURE_PROCESSOR, "dominanceambitionbookofdragons");
   public static final RegEntry<StructureProcessorType<DragonSpawnProcessor>> DRAGON_SPAWN = PROCESSORS.register(
      "dragon_spawn", () -> () -> DragonSpawnProcessor.CODEC
   );

   public static void register() {
   }
}
