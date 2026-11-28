package com.wildminds.liveengine.fauna.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.fauna.core.MindSheet;
import com.wildminds.liveengine.platform.Logs;

public final class SpeciesProfiles extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement> {
   private static final Logger LOGGER = Logs.get();
   private static final Gson GSON = new GsonBuilder().create();
   private static volatile Map<String, SpeciesProfile> profiles = Map.of();
   private static volatile Map<Identifier, String> rawJson = Map.of();

   public SpeciesProfiles() {
      super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json("fauna/species"));
   }

   public static SpeciesProfile get(String speciesId) {
      return profiles.getOrDefault(speciesId, SpeciesProfile.DEFAULT);
   }

   public static int size() {
      return profiles.size();
   }

   public static Set<String> ids() {
      return Set.copyOf(profiles.keySet());
   }

   public static float maxSightRadius() {
      float max = SpeciesProfile.DEFAULT.senses().sightRadius();

      for (SpeciesProfile profile : profiles.values()) {
         max = Math.max(max, profile.senses().sightRadius());
      }

      return max;
   }

   public static Map<Identifier, String> rawJson() {
      return rawJson;
   }

   protected void apply(Map<Identifier, JsonElement> objects, ResourceManager manager, ProfilerFiller profiler) {
      install(objects);
   }

   public static void install(Map<Identifier, JsonElement> objects) {
      Map<String, SpeciesProfile> next = new HashMap<>();
      Map<Identifier, String> raw = new HashMap<>();
      MindSheet.clearProfiles();

      for (Entry<String, Entry<Identifier, JsonElement>> entry : SpeciesAssets.byId(objects, "[FAUNA] species file", LOGGER).entrySet()) {
         String id = entry.getKey();
         if (!id.startsWith("_")) {
            Identifier location = entry.getValue().getKey();

            try {
               JsonObject root = GsonHelper.convertToJsonObject(entry.getValue().getValue(), "fauna species");
               SpeciesProfile profile = SpeciesProfile.parse(root, id, location.getNamespace());
               next.put(id, profile);
               MindSheet.profile(profile, root.has("mind") ? GsonHelper.getAsJsonObject(root, "mind") : null, location.toString());
               raw.put(location, root.toString());
            } catch (IllegalArgumentException | JsonParseException var9) {
               LOGGER.error("[FAUNA] species '{}' failed to load, using defaults: {}", id, var9.getMessage());
            }
         }
      }

      profiles = Map.copyOf(next);
      rawJson = Map.copyOf(raw);
      LOGGER.debug("[FAUNA] loaded {} species profiles", next.size());
   }
}
