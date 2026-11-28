package pifini20bit.dominanceambitionbookofdragons.entity.data;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public final class RenamedIds {
   public static final Map<String, String> ENTITIES = Map.of("hiddeous_zippleback", "hideous_zippleback");
   public static final Map<String, String> ITEMS = Map.of(
      "hiddeous_zippleback_spawn_egg", "hideous_zippleback_spawn_egg", "hiddeouszippleback_scales", "hideouszippleback_scales"
   );

   private RenamedIds() {
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", path);
   }
}
