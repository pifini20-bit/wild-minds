package com.wildminds.liveengine.spawn;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import com.wildminds.liveengine.platform.Logs;

public class SpawnRules extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement> {
   private static final Logger LOGGER = Logs.get("SpawnRules");
   private static final Gson GSON = new GsonBuilder().create();
   private static volatile Map<String, List<SpawnRule>> byHost = Map.of();
   private static volatile Map<Identifier, SpawnRule> byId = Map.of();
   private static volatile Map<Identifier, String> rawJson = Map.of();

   public SpawnRules() {
      super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json("spawn"));
   }

   public static List<SpawnRule> of(String host) {
      return byHost.getOrDefault(host, List.of());
   }

   public static Collection<String> hosts() {
      return byHost.keySet();
   }

   @Nullable
   public static SpawnRule byId(Identifier id) {
      return byId.get(id);
   }

   public static Collection<Identifier> ids() {
      return byId.keySet();
   }

   public static void installAll(Collection<SpawnRule> rules) {
      Map<String, List<SpawnRule>> hosts = new TreeMap<>();
      Map<Identifier, SpawnRule> ids = new LinkedHashMap<>();

      for (SpawnRule rule : rules) {
         hosts.computeIfAbsent(rule.host(), h -> new ArrayList<>()).add(rule);
         ids.put(rule.id(), rule);
      }

      hosts.replaceAll((h, list) -> List.copyOf(list));
      byHost = Map.copyOf(hosts);
      byId = Map.copyOf(ids);
   }

   public static Map<Identifier, String> rawJson() {
      return rawJson;
   }

   protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
      install(files);
   }

   public static void install(Map<Identifier, JsonElement> files) {
      List<SpawnRule> rules = new ArrayList<>();
      Map<Identifier, String> raw = new LinkedHashMap<>();

      for (Entry<Identifier, JsonElement> file : new TreeMap<>(files).entrySet()) {
         String path = file.getKey().getPath();
         if (!path.startsWith("_") && !path.contains("/_")) {
            try {
               rules.addAll(
                  SpawnRule.parseFile(
                     file.getKey(), file.getValue().getAsJsonObject(), problem -> LOGGER.warn("[SpawnRules] {}: {} (left out)", file.getKey(), problem)
                  )
               );
               raw.put(file.getKey(), file.getValue().toString());
            } catch (RuntimeException var7) {
               LOGGER.warn("[SpawnRules] {}: left out: {}", file.getKey(), var7.getMessage());
            }
         }
      }

      installAll(rules);
      rawJson = Collections.unmodifiableMap(raw);
      LOGGER.debug("[SpawnRules] loaded {} rule(s) for {}", rules.size(), byHost.keySet());
   }
}
