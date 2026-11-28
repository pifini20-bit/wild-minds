package com.wildminds.liveengine.spawn;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.genetics.GeneticsPreset;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.platform.registry.Regs;

public record SpawnRule(
   ResourceLocation id,
   EntityType<?> type,
   String host,
   int weight,
   int groupMin,
   int groupMax,
   int worldCap,
   boolean worldTide,
   int radiusCap,
   int radiusMax,
   Placement placement,
   List<SpawnCondition> conditions,
   List<SpawnRule.Special> specials,
   GeneticsPreset genetics,
   @Nullable ResourceLocation variant,
   @Nullable SpawnRule.Beacon beacon
) {
   private static final Logger LOGGER = Logs.get("SpawnRules");
   private static final Set<String> SPAWN_KEYS = Set.of(
      "entity", "weight", "group", "world_cap", "radius_cap", "placement", "genetics", "variant", "conditions"
   );
   private static final Set<String> ROOT_KEYS = Set.of("where", "when", "special", "deviants", "beacon");
   private static final Set<String> DEVIANT_KEYS = Set.of("where", "when", "special");

   public String typeId() {
      return Regs.entityTypeKey(this.type).toString();
   }

   public int worldCapNow(long seed, long gameTime, SpawnSettings.Abundance abundance) {
      if (this.worldCap >= 0 && this.worldTide) {
         double tide = AbundanceField.kindTide(seed, this.typeId(), gameTime, abundance);
         return Math.min(this.worldCap, (int)Math.floor(tide * (this.worldCap + 1)));
      } else {
         return this.worldCap;
      }
   }

   public float chance() {
      return Math.min(1.0F, this.weight / 100.0F);
   }

   public List<SpawnRule.Special> held(SpawnContext context) {
      List<SpawnRule.Special> out = new ArrayList<>();

      for (SpawnRule.Special special : this.specials) {
         if (special.condition().test(context)) {
            out.add(special);
         }
      }

      return out;
   }

   public SpawnRule resolve(List<SpawnRule.Special> held) {
      if (held.isEmpty()) {
         return this;
      } else {
         int weight = this.weight;
         int groupMin = this.groupMin;
         int groupMax = this.groupMax;
         int worldCap = this.worldCap;
         boolean worldTide = this.worldTide;
         int radiusCap = this.radiusCap;
         int radiusMax = this.radiusMax;
         GeneticsPreset genetics = this.genetics;
         ResourceLocation variant = this.variant;

         for (SpawnRule.Special special : held) {
            weight += special.weight();
            SpawnRule.Overrides set = special.set();
            if (set.groupMin() != null) {
               groupMin = set.groupMin();
            }

            if (set.groupMax() != null) {
               groupMax = set.groupMax();
            }

            if (set.worldCap() != null) {
               worldCap = set.worldCap();
               worldTide = set.worldTide();
            }

            if (set.radiusCap() != null) {
               radiusCap = set.radiusCap();
            }

            if (set.radiusMax() != null) {
               radiusMax = set.radiusMax();
            }

            if (set.genetics() != null) {
               genetics = set.genetics();
            }

            if (set.variant() != null) {
               variant = set.variant();
            }
         }

         return new SpawnRule(
            this.id,
            this.type,
            this.host,
            weight,
            groupMin,
            groupMax,
            worldCap,
            worldTide,
            radiusCap,
            radiusMax,
            this.placement,
            this.conditions,
            this.specials,
            genetics,
            variant,
            this.beacon
         );
      }
   }

   public static List<SpawnRule> parseFile(ResourceLocation id, JsonObject json, Consumer<String> problem) {
      for (String key : json.keySet()) {
         if (!key.startsWith("__") && !SPAWN_KEYS.contains(key) && !ROOT_KEYS.contains(key)) {
            if (key.equals("rules") || key.equals("habitats") || key.equals("chance")) {
               throw new IllegalArgumentException("\"" + key + "\" is not a key: a species is where, when, special and deviants, and weight is its one number");
            }

            LOGGER.warn("[SpawnRules] {}: unknown key '{}' ignored", id, key);
         }
      }

      if (!json.has("entity")) {
         throw new IllegalArgumentException("no \"entity\"");
      } else {
         List<SpawnRule> out = new ArrayList<>();
         List<JsonElement> when = list(json, "when");
         List<SpawnRule.Special> specials = specials(id, json, problem, "special");
         readPlaces(id, json, json, when, specials, out, problem, "");
         if (json.has("beacon")) {
            JsonObject b = json.getAsJsonObject("beacon");

            try {
               out.add(parseBeacon(idOf(id, "beacon"), json, b, when, specials));
            } catch (RuntimeException var12) {
               problem.accept("beacon: " + var12.getMessage());
            }
         }

         if (json.has("deviants")) {
            if (!json.get("deviants").isJsonObject()) {
               throw new IllegalArgumentException("\"deviants\" must be an object of named deviants");
            }

            for (Entry<String, JsonElement> entry : json.getAsJsonObject("deviants").entrySet()) {
               String name = entry.getKey();
               if (!name.startsWith("__")) {
                  if (entry.getValue().isJsonObject() && entry.getValue().getAsJsonObject().has("variant")) {
                     JsonObject deviant = entry.getValue().getAsJsonObject();

                     for (String keyx : deviant.keySet()) {
                        if (!keyx.startsWith("__") && !SPAWN_KEYS.contains(keyx) && !DEVIANT_KEYS.contains(keyx)) {
                           LOGGER.warn("[SpawnRules] {}: deviants.{}: unknown key '{}' ignored", new Object[]{id, name, keyx});
                        }
                     }

                     JsonObject base = withDefaults(json, deviant);
                     readPlaces(
                        id, base, deviant, list(deviant, "when"), specials(id, deviant, problem, "deviants." + name + ".special"), out, problem, name + "/"
                     );
                  } else {
                     problem.accept("deviants." + name + ": an object that names its \"variant\"");
                  }
               }
            }
         }

         if (out.isEmpty()) {
            throw new IllegalArgumentException("no spawn of the file reads");
         } else {
            return out;
         }
      }
   }

   private static void readPlaces(
      ResourceLocation id,
      JsonObject defaults,
      JsonObject owner,
      List<JsonElement> when,
      List<SpawnRule.Special> specials,
      List<SpawnRule> out,
      Consumer<String> problem,
      String prefix
   ) {
      if (!owner.has("where")) {
         String name = prefix.isEmpty() ? "" : prefix.substring(0, prefix.length() - 1);

         try {
            out.add(parse(name.isEmpty() ? id : idOf(id, name), merged(defaults, null, when), specials));
         } catch (RuntimeException var12) {
            problem.accept((name.isEmpty() ? "the spawn" : "deviants." + name) + ": " + var12.getMessage());
         }
      } else if (!owner.get("where").isJsonObject()) {
         problem.accept(prefix + "where: an object of named places");
      } else {
         for (Entry<String, JsonElement> entry : owner.getAsJsonObject("where").entrySet()) {
            String name = entry.getKey();
            if (!name.startsWith("__")) {
               if (!entry.getValue().isJsonObject()) {
                  problem.accept("where." + prefix + name + ": an object");
               } else {
                  try {
                     out.add(parse(idOf(id, prefix + name), merged(defaults, entry.getValue().getAsJsonObject(), when), specials));
                  } catch (RuntimeException var13) {
                     problem.accept((prefix.isEmpty() ? "where." : "deviants." + prefix + "where.") + name + ": " + var13.getMessage());
                  }
               }
            }
         }
      }
   }

   private static SpawnRule parseBeacon(ResourceLocation beaconId, JsonObject root, JsonObject b, List<JsonElement> when, List<SpawnRule.Special> specials) {
      SpawnRule.Beacon beacon = new SpawnRule.Beacon(
         b.has("radius") ? b.get("radius").getAsInt() : 24,
         b.has("every_ticks") ? b.get("every_ticks").getAsInt() : 6000,
         b.has("max_kin") ? b.get("max_kin").getAsInt() : 6
      );
      if (beacon.radius() >= 1 && beacon.radius() <= 64 && beacon.everyTicks() >= 1 && beacon.maxKin() >= 1) {
         JsonObject own = new JsonObject();

         for (Entry<String, JsonElement> e : b.entrySet()) {
            if (SPAWN_KEYS.contains(e.getKey())) {
               own.add(e.getKey(), e.getValue());
            }
         }

         SpawnRule spawn = parse(beaconId, merged(root, own, when), specials);
         return new SpawnRule(
            spawn.id(),
            spawn.type(),
            spawn.host(),
            spawn.weight(),
            spawn.groupMin(),
            spawn.groupMax(),
            spawn.worldCap(),
            spawn.worldTide(),
            spawn.radiusCap(),
            spawn.radiusMax(),
            spawn.placement(),
            spawn.conditions(),
            spawn.specials(),
            spawn.genetics(),
            spawn.variant(),
            beacon
         );
      } else {
         throw new IllegalArgumentException("1 <= radius <= 64, every_ticks >= 1, max_kin >= 1");
      }
   }

   private static List<SpawnRule.Special> specials(ResourceLocation id, JsonObject owner, Consumer<String> problem, String what) {
      List<SpawnRule.Special> out = new ArrayList<>();
      if (!owner.has("special")) {
         return out;
      } else if (!owner.get("special").isJsonArray()) {
         throw new IllegalArgumentException("\"special\" must be a list");
      } else {
         int i = 0;

         for (JsonElement e : owner.getAsJsonArray("special")) {
            try {
               out.add(SpawnRule.Special.parse(id, e));
            } catch (RuntimeException var9) {
               problem.accept(what + "[" + i + "]: " + var9.getMessage());
            }

            i++;
         }

         return List.copyOf(out);
      }
   }

   private static List<JsonElement> list(JsonObject owner, String key) {
      List<JsonElement> out = new ArrayList<>();
      if (!owner.has(key)) {
         return out;
      } else if (!owner.get(key).isJsonArray()) {
         throw new IllegalArgumentException("\"" + key + "\" must be a list of conditions");
      } else {
         for (JsonElement e : owner.getAsJsonArray(key)) {
            out.add(e);
         }

         return out;
      }
   }

   private static ResourceLocation idOf(ResourceLocation file, String name) {
      ResourceLocation out = ResourceLocation.tryParse(file.getNamespace() + ":" + file.getPath() + "/" + name);
      if (out == null) {
         throw new IllegalArgumentException("'" + name + "' is not a name of [a-z0-9_.-/]");
      } else {
         return out;
      }
   }

   private static JsonObject withDefaults(JsonObject root, JsonObject deviant) {
      JsonObject out = new JsonObject();

      for (Entry<String, JsonElement> e : root.entrySet()) {
         if (SPAWN_KEYS.contains(e.getKey())) {
            out.add(e.getKey(), e.getValue());
         }
      }

      for (Entry<String, JsonElement> ex : deviant.entrySet()) {
         if (SPAWN_KEYS.contains(ex.getKey())) {
            out.add(ex.getKey(), ex.getValue());
         }
      }

      return out;
   }

   static JsonObject merged(JsonObject defaults, @Nullable JsonObject place, List<JsonElement> when) {
      JsonObject out = new JsonObject();

      for (Entry<String, JsonElement> e : defaults.entrySet()) {
         if (SPAWN_KEYS.contains(e.getKey()) && !e.getKey().equals("conditions")) {
            out.add(e.getKey(), e.getValue());
         }
      }

      if (place != null) {
         for (Entry<String, JsonElement> ex : place.entrySet()) {
            if (!ex.getKey().startsWith("__") && !ex.getKey().equals("conditions")) {
               if (!SPAWN_KEYS.contains(ex.getKey())) {
                  throw new IllegalArgumentException("unknown key '" + ex.getKey() + "' (a place takes " + SPAWN_KEYS + ")");
               }

               out.add(ex.getKey(), ex.getValue());
            }
         }
      }

      JsonArray conditions = new JsonArray();

      for (JsonElement c : when) {
         conditions.add(c);
      }

      if (place != null && place.has("conditions")) {
         conditions.addAll(place.getAsJsonArray("conditions"));
      }

      out.add("conditions", conditions);
      return out;
   }

   private static int[] groupOf(JsonObject group) {
      int min = group.has("min") ? group.get("min").getAsInt() : 1;
      int max = group.has("max") ? group.get("max").getAsInt() : min;
      if (min >= 1 && max >= min) {
         return new int[]{min, max};
      } else {
         throw new IllegalArgumentException("group: 1 <= min <= max");
      }
   }

   private static SpawnRule.WorldCap worldCapOf(JsonElement value) {
      if (value.isJsonPrimitive()) {
         return new SpawnRule.WorldCap(value.getAsInt(), false);
      } else if (value.isJsonObject() && value.getAsJsonObject().has("max")) {
         JsonObject o = value.getAsJsonObject();
         int max = o.get("max").getAsInt();
         if (max < 0) {
            throw new IllegalArgumentException("world_cap: max >= 0");
         } else {
            return new SpawnRule.WorldCap(max, o.has("tide") && o.get("tide").getAsBoolean());
         }
      } else {
         throw new IllegalArgumentException("world_cap: a number, or {\"max\": n, \"tide\": true}");
      }
   }

   private static int[] radiusCapOf(JsonObject cap) {
      int radius = cap.get("radius").getAsInt();
      int max = cap.get("max").getAsInt();
      if (radius >= 1 && max >= 0) {
         return new int[]{radius, max};
      } else {
         throw new IllegalArgumentException("radius_cap: radius >= 1, max >= 0");
      }
   }

   private static ResourceLocation variantOf(ResourceLocation id, String name) {
      ResourceLocation out = ResourceLocation.tryParse(name.contains(":") ? name : id.getNamespace() + ":" + name);
      if (out == null) {
         throw new IllegalArgumentException("variant: not an id: " + name);
      } else {
         return out;
      }
   }

   public static SpawnRule parse(ResourceLocation id, JsonObject json, List<SpawnRule.Special> specials) {
      if (!json.has("entity")) {
         throw new IllegalArgumentException("no \"entity\"");
      } else {
         String word = json.get("entity").getAsString();
         ResourceLocation typeId = ResourceLocation.tryParse(word.contains(":") ? word : id.getNamespace() + ":" + word);
         if (typeId != null && Regs.hasEntityType(typeId)) {
            EntityType<?> type = Regs.entityType(typeId);
            int weight = json.has("weight") ? json.get("weight").getAsInt() : 10;
            if (weight < 1) {
               throw new IllegalArgumentException("weight below 1");
            } else {
               int[] group = json.has("group") ? groupOf(json.getAsJsonObject("group")) : new int[]{1, 1};
               SpawnRule.WorldCap world = json.has("world_cap") ? worldCapOf(json.get("world_cap")) : new SpawnRule.WorldCap(-1, false);
               int[] cap = json.has("radius_cap") ? radiusCapOf(json.getAsJsonObject("radius_cap")) : new int[]{0, 0};
               Placement placement = Placement.GROUND;
               if (json.has("placement")) {
                  placement = Placement.parse(json.get("placement").getAsString());
                  if (placement == null) {
                     throw new IllegalArgumentException("placement: ground, air, cave or fluid");
                  }
               }

               List<SpawnCondition> conditions = new ArrayList<>();
               if (json.has("conditions")) {
                  for (JsonElement c : json.getAsJsonArray("conditions")) {
                     conditions.add(SpawnCondition.parse(c));
                  }
               }

               GeneticsPreset genetics = json.has("genetics") ? GeneticsPreset.parse(json.getAsJsonObject("genetics")) : GeneticsPreset.NONE;
               ResourceLocation variant = json.has("variant") ? variantOf(id, json.get("variant").getAsString()) : null;
               return new SpawnRule(
                  id,
                  type,
                  SpeciesAssets.hostOf(type),
                  weight,
                  group[0],
                  group[1],
                  world.max(),
                  world.tide(),
                  cap[0],
                  cap[1],
                  placement,
                  List.copyOf(conditions),
                  List.copyOf(specials),
                  genetics,
                  variant,
                  null
               );
            }
         } else {
            throw new IllegalArgumentException("no entity type " + word);
         }
      }
   }

   public static SpawnRule parse(ResourceLocation id, JsonObject json) {
      return parse(id, json, List.of());
   }

   public record Beacon(int radius, int everyTicks, int maxKin) {
   }

   public record Overrides(
      @Nullable Integer groupMin,
      @Nullable Integer groupMax,
      @Nullable Integer worldCap,
      boolean worldTide,
      @Nullable Integer radiusCap,
      @Nullable Integer radiusMax,
      @Nullable GeneticsPreset genetics,
      @Nullable ResourceLocation variant
   ) {
      public static final SpawnRule.Overrides NONE = new SpawnRule.Overrides(null, null, null, false, null, null, null, null);
      private static final Set<String> KEYS = Set.of("group", "world_cap", "radius_cap", "genetics", "variant");

      static SpawnRule.Overrides parse(ResourceLocation id, JsonObject set) {
         for (String key : set.keySet()) {
            if (!key.startsWith("__") && !KEYS.contains(key)) {
               throw new IllegalArgumentException("set." + key + ": a special sets " + KEYS + " only");
            }
         }

         Integer groupMin = null;
         Integer groupMax = null;
         if (set.has("group")) {
            int[] group = SpawnRule.groupOf(set.getAsJsonObject("group"));
            groupMin = group[0];
            groupMax = group[1];
         }

         Integer radiusCap = null;
         Integer radiusMax = null;
         if (set.has("radius_cap")) {
            int[] cap = SpawnRule.radiusCapOf(set.getAsJsonObject("radius_cap"));
            radiusCap = cap[0];
            radiusMax = cap[1];
         }

         SpawnRule.WorldCap world = set.has("world_cap") ? SpawnRule.worldCapOf(set.get("world_cap")) : null;
         return new SpawnRule.Overrides(
            groupMin,
            groupMax,
            world == null ? null : world.max(),
            world != null && world.tide(),
            radiusCap,
            radiusMax,
            set.has("genetics") ? GeneticsPreset.parse(set.getAsJsonObject("genetics")) : null,
            set.has("variant") ? SpawnRule.variantOf(id, set.get("variant").getAsString()) : null
         );
      }
   }

   public record Special(SpawnCondition condition, int weight, SpawnRule.Overrides set) {
      static SpawnRule.Special parse(ResourceLocation id, JsonElement element) {
         if (!element.isJsonObject()) {
            throw new IllegalArgumentException("a special is an object: " + element);
         } else {
            JsonObject object = element.getAsJsonObject();
            JsonObject bare = new JsonObject();

            for (Entry<String, JsonElement> e : object.entrySet()) {
               String key = e.getKey();
               if (!key.equals("weight") && !key.equals("set") && !key.startsWith("__")) {
                  bare.add(key, e.getValue());
               }
            }

            SpawnCondition condition = SpawnCondition.parse(bare);
            int weight = object.has("weight") ? object.get("weight").getAsInt() : 0;
            if (weight < 0) {
               throw new IllegalArgumentException(condition.name() + ": a special's weight is 0 or more");
            } else {
               SpawnRule.Overrides set = object.has("set") ? SpawnRule.Overrides.parse(id, object.getAsJsonObject("set")) : SpawnRule.Overrides.NONE;
               if (weight == 0 && set.equals(SpawnRule.Overrides.NONE)) {
                  throw new IllegalArgumentException(condition.name() + ": a special adds weight, or sets something, or both");
               } else {
                  return new SpawnRule.Special(condition, weight, set);
               }
            }
         }
      }
   }

   private record WorldCap(int max, boolean tide) {
   }
}
