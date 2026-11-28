package com.wildminds.liveengine.variant;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import com.wildminds.liveengine.body.gameplay.VariantGameplay;
import com.wildminds.liveengine.platform.Logs;

public class CreatureVariants extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement> {
   private static final Logger LOGGER = Logs.get("Variants");
   private static final Gson GSON = new GsonBuilder().create();
   private static volatile Map<Identifier, CreatureVariant> byId = Map.of();
   private static volatile Map<Identifier, String> rawJson = Map.of();

   public CreatureVariants() {
      super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json("fauna/variants"));
   }

   @Nullable
   public static CreatureVariant get(Identifier id) {
      return byId.get(id);
   }

   public static Collection<CreatureVariant> all() {
      return byId.values();
   }

   public static void installAll(Collection<CreatureVariant> variants) {
      Map<Identifier, CreatureVariant> ids = new LinkedHashMap<>();

      for (CreatureVariant v : variants) {
         ids.put(v.id(), v);
      }

      byId = Map.copyOf(ids);
      VariantGameplay.invalidate();
   }

   public static Map<Identifier, String> rawJson() {
      return rawJson;
   }

   protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
      install(files);
   }

   public static void install(Map<Identifier, JsonElement> files) {
      Map<Identifier, CreatureVariant> loaded = new LinkedHashMap<>();
      Map<Identifier, String> raw = new LinkedHashMap<>();

      for (Entry<Identifier, JsonElement> file : new TreeMap<>(files).entrySet()) {
         String path = file.getKey().getPath();
         if (!path.startsWith("_") && !path.contains("/_")) {
            try {
               CreatureVariant variant = CreatureVariant.parse(file.getKey(), file.getValue().getAsJsonObject());
               if (!variant.missing().isEmpty()) {
                  LOGGER.warn("[Variants] {}: its profile leaves out {}; the defaults fill them", file.getKey(), variant.missing());
               }

               loaded.put(variant.id(), variant);
               raw.put(file.getKey(), file.getValue().toString());
            } catch (RuntimeException var7) {
               LOGGER.warn("[Variants] {}: left out: {}", file.getKey(), var7.getMessage());
            }
         }
      }

      installAll(loaded.values());
      rawJson = Map.copyOf(raw);
      LOGGER.debug("[Variants] loaded {} variant(s)", loaded.size());
   }
}
