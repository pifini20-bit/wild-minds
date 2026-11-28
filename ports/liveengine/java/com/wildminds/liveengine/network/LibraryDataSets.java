package com.wildminds.liveengine.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayLoader;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayProfile;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayRegistry;
import com.wildminds.liveengine.body.grip.GripRules;
import com.wildminds.liveengine.body.physics.PhysicsSheet;
import com.wildminds.liveengine.body.physics.PhysicsSheetLoader;
import com.wildminds.liveengine.chassis.component.melee.data.MeleeAttackDefinition;
import com.wildminds.liveengine.chassis.component.ranged.data.FaunaAttackManager;
import com.wildminds.liveengine.fauna.api.SpeciesProfiles;
import com.wildminds.liveengine.genetics.LinkRuleRegistry;
import com.wildminds.liveengine.genetics.PalettePoolRegistry;
import com.wildminds.liveengine.genetics.PaletteTaxonomyRegistry;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsConfig;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsConfigRegistry;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsJsonLoader;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.render.nametag.NametagLooks;
import com.wildminds.liveengine.sound.FaunaSoundLoader;
import com.wildminds.liveengine.sound.FaunaSoundRegistry;
import com.wildminds.liveengine.sound.FaunaSoundTable;
import com.wildminds.liveengine.spawn.SpawnRules;
import com.wildminds.liveengine.variant.CreatureVariants;

public final class LibraryDataSets {
   private static final Logger LOGGER = Logs.get();

   private LibraryDataSets() {
   }

   public static void register() {
      DataSync.register("genetics", LibraryDataSets::geneticsRaw, LibraryDataSets::installGenetics);
      DataSync.register("physics", () -> PhysicsSheetLoader.RAW_JSON, LibraryDataSets::installPhysics);
      DataSync.register("gameplay", () -> SpeciesGameplayLoader.RAW_JSON, LibraryDataSets::installGameplay);
      DataSync.register("sounds", () -> FaunaSoundLoader.RAW_JSON, LibraryDataSets::installSounds);
      DataSync.register("melee", () -> FaunaAttackManager.RAW_JSON, LibraryDataSets::installMelee);
      DataSync.register("species", () -> byName(SpeciesProfiles.rawJson()), files -> SpeciesProfiles.install(parse(files, "species file")));
      DataSync.register("variants", () -> byName(CreatureVariants.rawJson()), files -> CreatureVariants.install(parse(files, "variant file")));
      DataSync.register("spawns", () -> byName(SpawnRules.rawJson()), files -> SpawnRules.install(parse(files, "spawn file")));
      DataSync.register("grip_rules", GripRules::raw, LibraryDataSets::installGripRules);
   }

   static Map<String, String> geneticsRaw() {
      Map<String, String> files = new LinkedHashMap<>();

      for (Entry<String, SpeciesGeneticsJsonLoader.RawLayers> species : SpeciesGeneticsJsonLoader.RAW_JSON_LAYERS.entrySet()) {
         files.put(species.getValue().namespace() + ":" + species.getKey(), "[" + String.join(",", species.getValue().json()) + "]");
      }

      return files;
   }

   private static void installGenetics(Map<String, String> files) {
      NametagLooks.clear();
      SpeciesGeneticsConfigRegistry.clear();
      LinkRuleRegistry.clear();
      PaletteTaxonomyRegistry.clear();
      PalettePoolRegistry.clear();

      for (Entry<String, String> file : files.entrySet()) {
         int colon = file.getKey().indexOf(58);
         String namespace = file.getKey().substring(0, colon);
         String speciesId = file.getKey().substring(colon + 1);
         SpeciesGeneticsConfig.Builder builder = SpeciesGeneticsConfig.builder(speciesId);

         JsonArray layers;
         try {
            layers = JsonParser.parseString(file.getValue()).getAsJsonArray();
         } catch (RuntimeException var13) {
            layers = new JsonArray();
         }

         for (JsonElement layer : layers) {
            try {
               JsonObject root = GsonHelper.convertToJsonObject(layer, "species config");
               SpeciesGeneticsJsonLoader.parseSpeciesConfigInto(namespace, speciesId, root, builder);
               SpeciesGeneticsJsonLoader.registerLinkRules(namespace, speciesId, root);
               if (root.has("palette_taxonomy")) {
                  JsonObject taxonomy = GsonHelper.getAsJsonObject(root, "palette_taxonomy");
                  SpeciesGeneticsJsonLoader.parsePaletteTaxonomy(namespace, speciesId, taxonomy);
               }
            } catch (Exception var12) {
            }
         }

         SpeciesGeneticsConfigRegistry.register(speciesId, builder.build());
      }
   }

   private static void installPhysics(Map<String, String> files) {
      Map<String, PhysicsSheet> sheets = new LinkedHashMap<>();

      for (Entry<String, String> sheet : files.entrySet()) {
         try {
            sheets.put(sheet.getKey(), PhysicsSheet.parse(JsonParser.parseString(sheet.getValue()).getAsJsonObject()));
         } catch (Exception var5) {
            LOGGER.error("[SpeciesGameplay] {}'s physics sheet did not parse on this client: {}", sheet.getKey(), var5.getMessage());
         }
      }

      PhysicsSheet.installAll(sheets);
   }

   private static void installGameplay(Map<String, String> raw) {
      Map<String, JsonObject> files = new HashMap<>();

      for (Entry<String, String> entry : raw.entrySet()) {
         try {
            files.put(entry.getKey(), JsonParser.parseString(entry.getValue()).getAsJsonObject());
         } catch (Exception var6) {
            LOGGER.error("[SpeciesGameplay] gameplay file {} did not parse on this client: {}", entry.getKey(), var6.getMessage());
         }
      }

      try {
         SpeciesGameplayRegistry.installAll(SpeciesGameplayProfile.parseAll(files), files);
      } catch (Exception var5) {
         LOGGER.error("[SpeciesGameplay] the server's gameplay data did not parse on this client: {}", var5.getMessage());
      }
   }

   private static void installSounds(Map<String, String> files) {
      FaunaSoundRegistry.clear();

      for (Entry<String, String> entry : files.entrySet()) {
         try {
            JsonObject root = GsonHelper.convertToJsonObject(JsonParser.parseString(entry.getValue()), "body sounds");
            FaunaSoundRegistry.register(entry.getKey(), FaunaSoundTable.parse(root));
         } catch (Exception var4) {
         }
      }
   }

   private static void installMelee(Map<String, String> files) {
      Map<ResourceLocation, MeleeAttackDefinition> parsed = new HashMap<>();

      for (Entry<String, String> entry : files.entrySet()) {
         try {
            MeleeAttackDefinition.CODEC
               .parse(JsonOps.INSTANCE, JsonParser.parseString(entry.getValue()))
               .result()
               .ifPresent(def -> parsed.put(ResourceLocation.tryParse(entry.getKey()), def));
         } catch (Exception var5) {
         }
      }

      FaunaAttackManager.getInstance().acceptSynced(parsed);
   }

   private static void installGripRules(Map<String, String> files) {
      Map<String, JsonObject> parsed = new LinkedHashMap<>();

      for (Entry<String, String> file : files.entrySet()) {
         try {
            parsed.put(file.getKey(), JsonParser.parseString(file.getValue()).getAsJsonObject());
         } catch (RuntimeException var5) {
            LOGGER.error("[Grip] {}'s grip rules did not parse on this client: {}", file.getKey(), var5.getMessage());
         }
      }

      GripRules.install(parsed);
   }

   private static Map<String, String> byName(Map<ResourceLocation, String> files) {
      Map<String, String> named = new LinkedHashMap<>();

      for (Entry<ResourceLocation, String> file : files.entrySet()) {
         named.put(file.getKey().toString(), file.getValue());
      }

      return named;
   }

   private static Map<ResourceLocation, JsonElement> parse(Map<String, String> files, String what) {
      Map<ResourceLocation, JsonElement> parsed = new LinkedHashMap<>();

      for (Entry<String, String> file : files.entrySet()) {
         try {
            parsed.put(ResourceLocation.tryParse(file.getKey()), JsonParser.parseString(file.getValue()));
         } catch (RuntimeException var6) {
            LOGGER.error("[Sync] {} {} did not parse on this client: {}", new Object[]{what, file.getKey(), var6.getMessage()});
         }
      }

      return parsed;
   }
}
