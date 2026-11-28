package pifini20bit.dominanceambitionbookofdragons.client.gui.book.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public enum HabitatIcon {
   MOUNTAIN("overlayhabitatmountain"),
   FOREST("overlayhabitatforest"),
   PLAINS("overlayhabitatplains"),
   SWAMP("overlayhabitatswamp"),
   BARRENS("overlayhabitatbarrens"),
   COASTAL("overlayhabitatcoastal"),
   CAVE("overlayhabitatcave"),
   UNKNOWN("overlayhabitat");

   public static final int SIZE = 62;
   private final String textureName;
   private static final ResourceLocation PICKS = ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "book/habitats.json");
   private static Map<String, String> picks;

   private HabitatIcon(String textureName) {
      this.textureName = textureName;
   }

   public ResourceLocation getTexture() {
      return ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/" + this.textureName + ".png");
   }

   public static HabitatIcon forDragon(DragonType type) {
      String picked = picks().get(type.getSerializedName());
      String var2 = picked != null ? picked : SpeciesFacts.habitatKind(type);

      return switch (var2) {
         case "high" -> MOUNTAIN;
         case "wood" -> FOREST;
         case "wild" -> PLAINS;
         case "wet" -> SWAMP;
         case "dry" -> BARRENS;
         case "sea" -> COASTAL;
         case "cave" -> CAVE;
         default -> UNKNOWN;
      };
   }

   private static Map<String, String> picks() {
      if (picks != null) {
         return picks;
      } else {
         Map<String, String> out = new HashMap<>();
         Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(PICKS);
         if (resource.isPresent()) {
            try (Reader reader = resource.get().openAsReader()) {
               for (Entry<String, JsonElement> e : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                  out.put(e.getKey(), e.getValue().getAsString());
               }
            } catch (Exception var7) {
               out.clear();
            }
         }

         picks = out;
         return picks;
      }
   }

   public static String family(String kind) {
      return switch (kind) {
         case "cold", "high" -> "high";
         case "wood", "lush" -> "wood";
         case "wet", "river" -> "wet";
         case "sea", "shore" -> "sea";
         default -> kind;
      };
   }
}
