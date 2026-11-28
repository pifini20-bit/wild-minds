package com.wildminds.liveengine.body.anim.binding;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.core.clip.Easing;
import com.wildminds.liveengine.anim.event.EventTable;
import com.wildminds.liveengine.anim.mask.BoneMask;
import com.wildminds.liveengine.anim.rig.RigReport;
import com.wildminds.liveengine.anim.rig.RigSpec;
import com.wildminds.liveengine.anim.rig.StepsSpec;
import com.wildminds.liveengine.anim.v2.BindingsV2;
import com.wildminds.liveengine.anim.v2.LayerSpec;
import com.wildminds.liveengine.anim.validate.BindingReport;
import com.wildminds.liveengine.anim.validate.BindingValidator;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.render.CompiledBodies;
import com.wildminds.liveengine.render.FaunaProceduralAnimator;
import com.wildminds.liveengine.render.ModelAssets;
import com.wildminds.liveengine.sound.FaunaSoundRegistry;

public final class AnimationBindingLoader {
   private static final Logger LOGGER = Logs.get();
   private static final Gson GSON = new Gson();
   private static final String BINDING_PATH = "animation_bindings/";
   private static final Map<String, AnimationBindingTable> CACHE = new ConcurrentHashMap<>();
   private static final Map<ResourceLocation, AnimationBindingTable> DEFAULTS = new ConcurrentHashMap<>();
   private static final Map<String, BindingReport> LAST_REPORTS = new ConcurrentHashMap<>();

   private AnimationBindingLoader() {
   }

   public static void invalidate() {
      CACHE.clear();
      LAST_REPORTS.clear();
      RigReport.invalidate();
      DEFAULTS.clear();
   }

   public static Map<String, BindingReport> reports() {
      return Map.copyOf(LAST_REPORTS);
   }

   private static Predicate<String> passCheck() {
      return !Services.platform().isClient() ? name -> true : FaunaProceduralAnimator.passNames()::contains;
   }

   private static void report(String species, JsonObject json) {
      BindingReport report = BindingValidator.validate(
         species, json, clipCheck(species), AnimSignals::isRegistered, voiceCheck(species), passCheck(), AnimSignals::isScalarKey, easingCheck()
      );
      LAST_REPORTS.put(species, report);
      if (!report.isClean()) {
         LOGGER.warn(
            "[AnimationBinding] {}: {} unresolved reference(s) in {} row(s) checked", new Object[]{species, report.problems().size(), report.rowsChecked()}
         );

         for (String problem : report.problems()) {
            LOGGER.warn("[AnimationBinding]   {}: {}", species, problem);
         }
      }
   }

   private static Predicate<String> easingCheck() {
      return name -> Easing.named(LayerSpec.easingKey(name)) != null;
   }

   private static Predicate<String> voiceCheck(String species) {
      return FaunaSoundRegistry.species().isEmpty() ? name -> true : name -> FaunaSoundRegistry.of(species).voice(name) != null;
   }

   private static Predicate<String> clipCheck(String species) {
      Set<String> clips = clipsOf(species);
      return clips.isEmpty() ? name -> true : clips::contains;
   }

   private static Set<String> clipsOf(String species) {
      ModelAssets.Compiled compiled = compiled(species);
      return compiled == null ? Set.of() : Set.copyOf(compiled.clips().clips().keySet());
   }

   public static AnimationBindingTable get(String species) {
      return CACHE.computeIfAbsent(species, AnimationBindingLoader::load);
   }

   private static AnimationBindingTable load(String species) {
      ResourceLocation loc = SpeciesAssets.locate("animation_bindings/" + species + ".json");
      Optional<Resource> res = fetchResource(loc);
      JsonObject json = res.isEmpty() ? null : parseJson(res.get(), loc);
      if (json == null) {
         AnimationBindingTable base = getDefault(species);
         return new AnimationBindingTable(species, base.steps, base.events, base.v2, base.boneGroups, base.rig);
      } else {
         return parseTable(species, resolve(species, loc, json, () -> model(species)));
      }
   }

   private static JsonObject resolve(String species, ResourceLocation loc, JsonObject json, Supplier<BindingSource.Model> model) {
      List<String> problems = new ArrayList<>();
      JsonObject out = BindingSource.resolve(json, name -> {
         ResourceLocation at = SpeciesAssets.locateFor(loc.getNamespace(), "animation_bindings/templates/" + name + ".json");
         return fetchResource(at).map(r -> parseJson(r, at)).orElse(null);
      }, model, problems);

      for (String problem : problems) {
         LOGGER.warn("[AnimationBinding] {}: {}", species, problem);
      }

      return out;
   }

   @Nullable
   private static BindingSource.Model model(String species) {
      ModelAssets.Compiled compiled = compiled(species);
      return compiled == null ? null : BindingSource.Model.of(compiled.rig());
   }

   @Nullable
   private static ModelAssets.Compiled compiled(String species) {
      try {
         return CompiledBodies.rig(species);
      } catch (Exception var2) {
         return null;
      }
   }

   private static AnimationBindingTable getDefault(String species) {
      ResourceLocation loc = SpeciesAssets.locateFor(SpeciesAssets.hostOfSpecies(species), "animation_bindings/default.json");
      return DEFAULTS.computeIfAbsent(loc, AnimationBindingLoader::parseDefault);
   }

   private static AnimationBindingTable parseDefault(ResourceLocation loc) {
      Optional<Resource> res = fetchResource(loc);
      return res.isEmpty()
         ? new AnimationBindingTable("default", StepsSpec.EMPTY)
         : parseTable("default", resolve("default", loc, parseJson(res.get(), loc), () -> null));
   }

   private static AnimationBindingTable parseTable(String species, JsonObject json) {
      if (json == null) {
         return new AnimationBindingTable(species, StepsSpec.EMPTY);
      } else {
         StepsSpec steps = json.has("steps") ? StepsSpec.parse(json.getAsJsonObject("steps"), AnimSignals::isScalarKey) : StepsSpec.EMPTY;
         EventTable events = json.has("events") ? EventTable.parse(json.getAsJsonObject("events")) : EventTable.EMPTY;
         report(species, json);
         BindingsV2 v2 = BindingsV2.parse(json, AnimSignals::isScalarKey);
         Map<String, BoneMask> groups = json.has("bone_groups") ? BoneMask.parseGroups(json.getAsJsonObject("bone_groups")) : Map.of();
         RigSpec rig = json.has("rig") ? RigSpec.parse(json.getAsJsonObject("rig")) : RigSpec.EMPTY;
         return new AnimationBindingTable(species, steps, events, v2, groups, rig);
      }
   }

   private static Optional<Resource> fetchResource(ResourceLocation loc) {
      try {
         return Minecraft.getInstance().getResourceManager().getResource(loc);
      } catch (Exception var2) {
         return Optional.empty();
      }
   }

   private static JsonObject parseJson(Resource resource, ResourceLocation loc) {
      try {
         JsonObject var3;
         try (InputStreamReader reader = new InputStreamReader(resource.open())) {
            var3 = (JsonObject)GSON.fromJson(reader, JsonObject.class);
         }

         return var3;
      } catch (Exception var7) {
         LOGGER.error("[AnimationBinding] Failed to parse {}: {}", loc, var7.getMessage());
         return null;
      }
   }
}
