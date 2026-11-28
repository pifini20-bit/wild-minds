package com.wildminds.liveengine.sound;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.platform.Logs;

public class FaunaSoundLoader extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement> {
   private static final Logger LOGGER = Logs.get("FaunaSoundLoader");
   private static final Gson GSON = new Gson();
   public static final Map<String, String> RAW_JSON = new HashMap<>();

   public FaunaSoundLoader() {
      super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json("fauna/sounds"));
   }

   protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
      RAW_JSON.clear();
      FaunaSoundRegistry.clear();

      for (Entry<String, Entry<Identifier, JsonElement>> entry : SpeciesAssets.byId(files, "[Sounds] voice table", LOGGER).entrySet()) {
         String species = entry.getKey();
         if (!species.startsWith("_")) {
            try {
               JsonObject root = GsonHelper.convertToJsonObject(entry.getValue().getValue(), "voice table");
               FaunaSoundRegistry.register(species, FaunaSoundTable.parse(root));
               RAW_JSON.put(species, root.toString());
            } catch (Exception var8) {
               LOGGER.error("[Sounds] {} failed to parse: {}", entry.getValue().getKey(), var8.getMessage());
            }
         }
      }

      LOGGER.debug("[Sounds] loaded {} species voice table(s)", RAW_JSON.size());
   }
}
