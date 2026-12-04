package pifini20bit.dominanceambitionbookofdragons.entity.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import com.wildminds.liveengine.platform.Logs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

public final class PartWounds extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement> {
   private static final Logger LOGGER = Logs.get();
   private static volatile Map<String, PartWounds.Wound> wounds = Map.of();

   public PartWounds() {
      super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json("fauna/wounds"));
   }

   @Nullable
   public static PartWounds.Wound of(String species) {
      return wounds.get(species);
   }

   protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
      Map<String, PartWounds.Wound> loaded = new HashMap<>();

      for (Entry<Identifier, JsonElement> file : files.entrySet()) {
         try {
            JsonObject json = GsonHelper.convertToJsonObject(file.getValue(), "wound");
            PartWounds.Wound wound = new PartWounds.Wound(
               GsonHelper.getAsString(json, "part"),
               GsonHelper.getAsFloat(json, "limit"),
               GsonHelper.getAsFloat(json, "mend_per_tick"),
               GsonHelper.getAsInt(json, "grounded_ticks"),
               GsonHelper.getAsString(json, "line")
            );
            if (wound.limit() <= 0.0F || wound.groundedTicks() <= 0 || wound.mendPerTick() < 0.0F) {
               throw new IllegalArgumentException("limit and grounded_ticks must be over zero, mend_per_tick not under it");
            }

            loaded.put(file.getKey().getPath(), wound);
         } catch (RuntimeException var9) {
            LOGGER.error("fauna/wounds/{}.json is not read: {}", file.getKey().getPath(), var9.getMessage());
         }
      }

      wounds = Map.copyOf(loaded);
   }

   public record Wound(String part, float limit, float mendPerTick, int groundedTicks, String line) {
   }
}
