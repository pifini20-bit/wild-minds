package com.wildminds.liveengine.spawn;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.platform.Logs;

public class SpawnSettingsLoader extends SimplePreparableReloadListener<Map<String, JsonObject>> {
   private static final Logger LOGGER = Logs.get("SpawnSettings");
   public static final String PATH = "spawn_settings.json";

   protected Map<String, JsonObject> prepare(ResourceManager manager, ProfilerFiller profiler) {
      Map<String, JsonObject> files = new LinkedHashMap<>();

      for (String host : SpeciesAssets.namespaces()) {
         ResourceLocation location = ResourceLocation.fromNamespaceAndPath(host, "spawn_settings.json");
         Resource resource = (Resource)manager.getResource(location).orElse(null);
         if (resource != null) {
            try (Reader reader = resource.openAsReader()) {
               files.put(host, JsonParser.parseReader(reader).getAsJsonObject());
            } catch (RuntimeException | IOException var13) {
               LOGGER.warn("[SpawnSettings] could not read {}; {} keeps the defaults", new Object[]{location, host, var13});
            }
         }
      }

      return files;
   }

   protected void apply(Map<String, JsonObject> files, ResourceManager manager, ProfilerFiller profiler) {
      Map<String, SpawnSettings> settings = new LinkedHashMap<>();
      files.forEach((host, json) -> settings.put(host, SpawnSettings.parse(json, host)));
      SpawnSettings.installAll(settings);
      LOGGER.debug("[SpawnSettings] loaded the spawn settings of {}", settings.keySet());
   }
}
