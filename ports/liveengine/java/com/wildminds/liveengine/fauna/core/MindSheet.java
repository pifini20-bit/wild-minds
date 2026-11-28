package com.wildminds.liveengine.fauna.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.fauna.api.SpeciesProfile;
import com.wildminds.liveengine.fauna.identity.Temper;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.platform.Logs;

public final class MindSheet {
   private static final Logger LOGGER = Logs.get("MindSheet");
   public static final String PATH = "fauna/mind.json";
   private static final int INPUTS = 12;
   private static final String[] STATS = new String[]{"con", "ath", "agi", "prw", "pot", "vig"};
   private static final int CALLER = -2;
   private static final Set<String> READINGS = Set.of("courage", "boldness", "appetite", "eagerness", "crowd_response", "guardedness", "comfort", "receptivity");
   private static final Map<String, String> declaredBy = new HashMap<>();
   private static final List<MindValue> values = new ArrayList<>();
   private static final Map<String, MindValue> byKey = new HashMap<>();
   private static Map<String, MindSheet.Entry> central = Map.of();
   private static final Map<SpeciesProfile, Map<String, MindSheet.Entry>> profiles = new IdentityHashMap<>();
   private static final Map<SpeciesProfile, MindSheet.Entry[]> resolved = new IdentityHashMap<>();
   private static int version;
   @Nullable
   private static volatile MindSheet.Scope scope;

   private MindSheet() {
   }

   static synchronized MindValue line(String key, String by, double lo, double hi) {
      MindValue known = byKey.get(key);
      if (known != null) {
         return known;
      } else {
         int input = input(by);
         MindSheet.Entry line = new MindSheet.Entry(lo, hi, input < 0 ? -2 : input);
         MindValue value = new MindValue(key, values.size(), () -> lo, line);
         value.central = central.get(key);
         values.add(value);
         byKey.put(key, value);
         declaredBy.put(key, by);
         return value;
      }
   }

   public static synchronized String declaredBy(String key) {
      return declaredBy.get(key);
   }

   static synchronized MindValue register(String key, DoubleSupplier fallback) {
      MindValue known = byKey.get(key);
      if (known != null) {
         return known;
      } else {
         MindValue value = new MindValue(key, values.size(), fallback);
         value.central = central.get(key);
         values.add(value);
         byKey.put(key, value);
         return value;
      }
   }

   public static void enter(SpeciesProfile species, Temper temper, @Nullable float[] stats) {
      MindSheet.Scope next = new MindSheet.Scope();
      next.entries = entries(species);

      for (Trait trait : Trait.values()) {
         next.inputs[trait.ordinal()] = temper.get(trait);
      }

      for (int i = 0; i < STATS.length; i++) {
         next.inputs[Trait.values().length + i] = stats != null && i < stats.length ? stats[i] / 100.0F : 0.5F;
      }

      scope = next;
   }

   public static void exit() {
      scope = null;
   }

   static double read(MindValue value) {
      if (value.isDerived()) {
         return value.formula();
      } else {
         MindSheet.Scope here = scope;
         boolean mine = here != null && here.thread == Thread.currentThread();
         MindSheet.Entry entry = mine && value.index < here.entries.length ? here.entries[value.index] : value.current();
         if (entry.by() < 0) {
            return entry.by() == -2 ? (entry.lo() + entry.hi()) / 2.0 : entry.lo();
         } else {
            double input = mine ? here.inputs[entry.by()] : 0.5;
            return entry.lo() + (entry.hi() - entry.lo()) * input;
         }
      }
   }

   static double readAt(MindValue value, double given) {
      if (value.isDerived()) {
         return value.formula();
      } else {
         MindSheet.Scope here = scope;
         boolean mine = here != null && here.thread == Thread.currentThread();
         MindSheet.Entry entry = mine && value.index < here.entries.length ? here.entries[value.index] : value.current();
         return entry.by() == -1 ? entry.lo() : entry.lo() + (entry.hi() - entry.lo()) * Math.max(0.0, Math.min(1.0, given));
      }
   }

   static double end(MindValue value, boolean high) {
      MindSheet.Scope here = scope;
      boolean mine = here != null && here.thread == Thread.currentThread();
      MindSheet.Entry entry = mine && value.index < here.entries.length ? here.entries[value.index] : value.current();
      return high ? entry.hi() : entry.lo();
   }

   private static synchronized MindSheet.Entry[] entries(SpeciesProfile species) {
      MindSheet.Entry[] cached = resolved.get(species);
      if (cached != null && cached.length == values.size()) {
         return cached;
      } else {
         Map<String, MindSheet.Entry> own = profiles.getOrDefault(species, Map.of());
         int count = values.size();
         MindSheet.Entry[] out = new MindSheet.Entry[count];

         for (int i = 0; i < count; i++) {
            MindValue value = values.get(i);
            MindSheet.Entry entry = own.get(value.key);
            out[i] = entry != null ? entry : value.current();
         }

         resolved.put(species, out);
         return out;
      }
   }

   public static synchronized void profile(SpeciesProfile species, @Nullable JsonObject mind, String id) {
      if (mind != null) {
         Map<String, MindSheet.Entry> own = new HashMap<>();
         flatten("", mind, own, id);
         profiles.put(species, own);
         resolved.remove(species);
      }
   }

   public static synchronized void clearProfiles() {
      profiles.clear();
      resolved.clear();
   }

   private static synchronized void install(Map<String, MindSheet.Entry> sheet) {
      central = Map.copyOf(sheet);

      for (MindValue value : values) {
         value.central = sheet.get(value.key);
      }

      resolved.clear();
      version++;
   }

   public static synchronized String line() {
      return "values " + values.size() + " | set by the sheet " + central.size() + " | species blocks " + profiles.size() + " | version " + version;
   }

   private static void flatten(String prefix, JsonObject object, Map<String, MindSheet.Entry> out, String source) {
      for (Map.Entry<String, JsonElement> member : object.entrySet()) {
         String key = prefix.isEmpty() ? member.getKey() : prefix + "." + member.getKey();
         JsonElement element = member.getValue();
         if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            out.put(key, MindSheet.Entry.of(element.getAsDouble()));
         } else if (element.isJsonObject() && element.getAsJsonObject().has("lo")) {
            MindSheet.Entry line = line(element.getAsJsonObject(), key, source);
            if (line != null) {
               out.put(key, line);
            }
         } else if (element.isJsonObject()) {
            flatten(key, element.getAsJsonObject(), out, source);
         } else {
            LOGGER.warn("[Mind] {}: {} is not a number or a line; it keeps its default", source, key);
         }
      }
   }

   @Nullable
   private static MindSheet.Entry line(JsonObject object, String key, String source) {
      double lo = object.get("lo").getAsDouble();
      double hi = object.has("hi") ? object.get("hi").getAsDouble() : lo;
      if (!object.has("by")) {
         return new MindSheet.Entry(lo, hi, -2);
      } else {
         String name = object.get("by").getAsString();
         if (READINGS.contains(name.toLowerCase(Locale.ROOT))) {
            return new MindSheet.Entry(lo, hi, -2);
         } else {
            int by = input(name);
            if (by < 0) {
               LOGGER.warn("[Mind] {}: {} reads an unknown input; it keeps its default", source, key);
               return null;
            } else {
               return new MindSheet.Entry(lo, hi, by);
            }
         }
      }
   }

   private static int input(String name) {
      String key = name.toLowerCase(Locale.ROOT);
      if (key.startsWith("stat:")) {
         String stat = key.substring(5);

         for (int i = 0; i < STATS.length; i++) {
            if (STATS[i].equals(stat)) {
               return Trait.values().length + i;
            }
         }

         return -1;
      } else {
         for (Trait trait : Trait.values()) {
            if (trait.key().equals(key)) {
               return trait.ordinal();
            }
         }

         return -1;
      }
   }

   record Entry(double lo, double hi, int by) {
      static MindSheet.Entry of(double value) {
         return new MindSheet.Entry(value, value, -1);
      }
   }

   public static class Loader extends SimplePreparableReloadListener<Map<String, MindSheet.Entry>> {
      protected Map<String, MindSheet.Entry> prepare(ResourceManager manager, ProfilerFiller profiler) {
         Map<String, MindSheet.Entry> merged = new HashMap<>();

         for (String namespace : SpeciesAssets.namespaces()) {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(namespace, "fauna/mind.json");
            Resource resource = (Resource)manager.getResource(location).orElse(null);
            if (resource != null) {
               try (Reader reader = resource.openAsReader()) {
                  MindSheet.flatten("", JsonParser.parseReader(reader).getAsJsonObject(), merged, location.toString());
               } catch (RuntimeException | IOException var13) {
                  MindSheet.LOGGER.error("[Mind] could not read {}; its keys keep their defaults", location, var13);
               }
            }
         }

         return merged;
      }

      protected void apply(Map<String, MindSheet.Entry> merged, ResourceManager manager, ProfilerFiller profiler) {
         MindSheet.install(merged);
         MindSheet.LOGGER.info("[Mind] {}", MindSheet.line());
      }
   }

   private static final class Scope {
      final Thread thread = Thread.currentThread();
      MindSheet.Entry[] entries;
      final float[] inputs = new float[12];
   }
}
