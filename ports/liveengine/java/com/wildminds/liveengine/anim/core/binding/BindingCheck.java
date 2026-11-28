package com.wildminds.liveengine.anim.core.binding;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map.Entry;
import com.wildminds.liveengine.anim.core.clip.Easing;

public final class BindingCheck {
   public static final List<String> PASSES = List.of(
      "size", "attitude", "extract", "body_bank", "swim", "pin_in", "leg_turn", "look", "eyes", "body", "axial", "wings", "limbs", "grip", "pin_out", "hitbox"
   );
   private final BindingCheck.Names names;
   private final List<BindingCheck.Problem> problems = new ArrayList<>();
   private final Set<String> layers = new HashSet<>();
   private final Set<String> groups = new HashSet<>();
   private final Set<String> limbs = new HashSet<>();
   private final List<String> prefixes = new ArrayList<>(List.of(""));
   private JsonObject clipRenames = new JsonObject();
   private Set<String> states = Set.of();

   private BindingCheck(BindingCheck.Names names) {
      this.names = names;
   }

   public static List<BindingCheck.Problem> check(JsonObject binding, BindingCheck.Names names) {
      BindingCheck c = new BindingCheck(names == null ? new BindingCheck.Names(null, null, null) : names);
      c.collect(binding);
      c.walk(binding, List.of());
      return c.problems;
   }

   public static JsonArray toJson(List<BindingCheck.Problem> problems) {
      JsonArray a = new JsonArray();

      for (BindingCheck.Problem p : problems) {
         a.add(p.toJson());
      }

      return a;
   }

   private void collect(JsonObject b) {
      if (b.has("layers") && b.get("layers").isJsonArray()) {
         for (JsonElement l : b.getAsJsonArray("layers")) {
            if (l.isJsonObject() && l.getAsJsonObject().has("name")) {
               this.layers.add(l.getAsJsonObject().get("name").getAsString());
            }
         }
      }

      if (b.has("bone_groups") && b.get("bone_groups").isJsonObject()) {
         this.groups.addAll(b.getAsJsonObject("bone_groups").keySet());
      }

      this.groups.add("grip_limbs");
      JsonObject steps = obj(b, "steps");
      JsonObject lx = steps == null ? null : obj(steps, "limbs");
      if (lx != null) {
         this.limbs.addAll(lx.keySet());
      }

      JsonObject clips = obj(b, "clips");
      if (clips != null) {
         this.clipRenames = clips;
      }

      JsonObject rig = obj(b, "rig");
      if (rig != null && rig.has("prefixes") && rig.get("prefixes").isJsonArray()) {
         for (JsonElement p : rig.getAsJsonArray("prefixes")) {
            if (!this.prefixes.contains(p.getAsString())) {
               this.prefixes.add(p.getAsString());
            }
         }
      }
   }

   private void walk(JsonElement value, List<String> path) {
      if (!path.isEmpty()) {
         BindingSchema.Entry e = BindingSchema.find(path);
         if (e == null) {
            this.problems.add(new BindingCheck.Problem(path, "no such key", true));
            return;
         }

         if (value.isJsonNull()) {
            return;
         }

         if (!this.fits(e, value, path)) {
            return;
         }

         if (e.kind() == BindingSchema.Kind.CONDITION) {
            if (value.isJsonObject()) {
               this.condition(value.getAsJsonObject(), path);
            }

            return;
         }

         this.ref(e, value, path);
         if (e.kind() != BindingSchema.Kind.OBJECT && e.kind() != BindingSchema.Kind.MAP && e.kind() != BindingSchema.Kind.LIST) {
            return;
         }
      }

      if (value.isJsonObject()) {
         if (path.size() == 2 && path.get(0).equals("controllers")) {
            JsonObject s = obj(value.getAsJsonObject(), "states");
            this.states = s == null ? Set.of() : s.keySet();
         }

         for (Entry<String, JsonElement> m : value.getAsJsonObject().entrySet()) {
            this.walk(m.getValue(), with(path, m.getKey()));
         }
      } else if (value.isJsonArray()) {
         for (JsonElement item : value.getAsJsonArray()) {
            this.walk(item, item(path));
         }
      }
   }

   private static List<String> with(List<String> path, String key) {
      List<String> out = new ArrayList<>(path.size() + 1);
      out.addAll(path);
      out.add(key);
      return out;
   }

   private static List<String> item(List<String> path) {
      List<String> out = new ArrayList<>(path);
      out.set(out.size() - 1, out.get(out.size() - 1) + "[]");
      return out;
   }

   private boolean fits(BindingSchema.Entry e, JsonElement v, List<String> path) {
      boolean ok = switch (e.kind()) {
         case OBJECT, MAP, CONDITION -> v.isJsonObject();
         case LIST -> v.isJsonArray();
         case NUMBER, INT -> number(v);
         case BOOL -> v.isJsonPrimitive() && v.getAsJsonPrimitive().isBoolean();
         case STRING -> v.isJsonPrimitive() && v.getAsJsonPrimitive().isString();
         case ENUM -> v.isJsonPrimitive() && e.choices().stream().anyMatch(c -> c.equalsIgnoreCase(v.getAsString()));
         case EXPR -> v.isJsonPrimitive();
         case ROW -> number(v) || numbers(v, 1, Integer.MAX_VALUE);
         case VEC3 -> numbers(v, 3, 3);
         case PAIR -> number(v) || numbers(v, 1, 2);
         case RAW -> true;
      };
      if (!ok) {
         this.problems
            .add(new BindingCheck.Problem(path, e.kind() == BindingSchema.Kind.ENUM ? "one of " + e.choices() : "wants " + e.kind().name().toLowerCase(), true));
         return false;
      } else {
         if (e.min() != null || e.max() != null) {
            for (double d : values(v)) {
               if (e.min() != null && d < e.min() || e.max() != null && d > e.max()) {
                  this.problems
                     .add(
                        new BindingCheck.Problem(path, d + " is outside " + (e.min() == null ? "" : e.min()) + ".." + (e.max() == null ? "" : e.max()), false)
                     );
                  break;
               }
            }
         }

         return true;
      }
   }

   private void ref(BindingSchema.Entry e, JsonElement v, List<String> path) {
      if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) {
         String name = v.getAsString();

         String miss = switch (e.ref()) {
            case LAYER -> this.layers.contains(name) ? null : "no layer named " + name;
            case BONE_GROUP -> this.groups.contains(name) ? null : "no bone group named " + name;
            case LIMB -> this.limbs.contains(name) ? null : "no limb named " + name;
            case STATE -> !this.states.isEmpty() && !this.states.contains(name) ? "no state named " + name : null;
            case PASS -> PASSES.contains(name) ? null : "no pass named " + name;
            case EASING -> Easing.named(name) != null ? null : "no easing named " + name;
            case BONE -> this.names.bones() != null && !name.isEmpty() && !this.bone(name) && !muzzle(path, name) ? "no bone named " + name : null;
            case CLIP -> this.names.clips() != null && !this.clip(name) ? "no clip named " + name : null;
            case PRESET -> this.names.presets() != null && !this.names.presets().contains(name) ? "no swim preset named " + name : null;
            default -> null;
         };
         if (miss != null) {
            this.problems.add(new BindingCheck.Problem(path, miss, !this.optional(path) && (e.ref() != BindingSchema.Ref.BONE || !anyBody(path))));
         }
      }
   }

   private boolean bone(String name) {
      for (String prefix : this.prefixes) {
         if (this.names.bones().contains(prefix + name)) {
            return true;
         }
      }

      return false;
   }

   private static boolean anyBody(List<String> path) {
      return path.contains("groups[]");
   }

   private static boolean muzzle(List<String> path, String name) {
      return name.equals("muzzle") && path.size() > 1 && path.get(1).equals("tracked");
   }

   private boolean clip(String name) {
      String file = this.clipRenames.has(name) ? this.clipRenames.get(name).getAsString() : name;

      for (String c : this.names.clips()) {
         if (c.equals(file) || c.endsWith("." + file)) {
            return true;
         }
      }

      return false;
   }

   private boolean optional(List<String> path) {
      return path.contains("pool[]") || path.get(0).equals("events") || path.contains("states");
   }

   private void condition(JsonObject when, List<String> path) {
      for (Entry<String, JsonElement> m : when.entrySet()) {
         String key = m.getKey();
         JsonElement v = m.getValue();
         List<String> at = with(path, key);
         if (key.equals("not") && v.isJsonObject()) {
            this.condition(v.getAsJsonObject(), at);
         } else {
            SignalTable.Signal s = SignalTable.find(key.endsWith("In") && SignalTable.find(key) == null ? key.substring(0, key.length() - 2) : key);
            if (s == null) {
               this.problems
                  .add(new BindingCheck.Problem(at, key.indexOf(58) >= 0 ? "a host signal: not checked" : "no signal named " + key, key.indexOf(58) < 0));
            } else {
               switch (s.kind()) {
                  case BOOL:
                     if (!v.isJsonPrimitive() || !v.getAsJsonPrimitive().isBoolean()) {
                        this.problems.add(new BindingCheck.Problem(at, "wants true or false", true));
                     }
                     break;
                  case ENUM:
                     List<String> given = new ArrayList<>();
                     if (v.isJsonArray()) {
                        v.getAsJsonArray().forEach(x -> given.add(x.getAsString()));
                     } else if (v.isJsonPrimitive()) {
                        given.add(v.getAsString());
                     } else {
                        this.problems.add(new BindingCheck.Problem(at, "wants a value or a list of values", true));
                     }

                     for (String g : given) {
                        if (!s.choices().contains(g)) {
                           this.problems.add(new BindingCheck.Problem(at, g + " is not one of " + s.choices(), !key.equals("activity")));
                        }
                     }
                     break;
                  case SCALAR:
                     if (!number(v) && (!v.isJsonPrimitive() || !v.getAsString().startsWith("$"))) {
                        if (!v.isJsonObject()) {
                           this.problems.add(new BindingCheck.Problem(at, "wants a number (at least) or {\"<\": n} and the like", true));
                        } else {
                           for (Entry<String, JsonElement> op : v.getAsJsonObject().entrySet()) {
                              if (!Set.of("<", ">", "<=", ">=", "==", "lt", "gt", "lte", "gte", "eq", "min", "max", "between").contains(op.getKey())) {
                                 this.problems.add(new BindingCheck.Problem(with(at, op.getKey()), "no such comparison", true));
                              }
                           }
                        }
                     }
               }
            }
         }
      }
   }

   private static boolean number(JsonElement v) {
      return v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber();
   }

   private static boolean numbers(JsonElement v, int min, int max) {
      if (!v.isJsonArray()) {
         return false;
      } else {
         JsonArray a = v.getAsJsonArray();
         if (a.size() >= min && a.size() <= max) {
            for (JsonElement x : a) {
               if (!number(x)) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   private static List<Double> values(JsonElement v) {
      List<Double> out = new ArrayList<>();
      if (number(v)) {
         out.add(v.getAsDouble());
      } else if (v.isJsonArray()) {
         for (JsonElement x : v.getAsJsonArray()) {
            if (number(x)) {
               out.add(x.getAsDouble());
            }
         }
      }

      return out;
   }

   private static JsonObject obj(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonObject() ? o.getAsJsonObject(key) : null;
   }

   public record Names(Set<String> bones, Set<String> clips, Set<String> presets) {
   }

   public record Problem(List<String> keys, String text, boolean error) {
      public String path() {
         return String.join(".", this.keys);
      }

      public JsonObject toJson() {
         JsonObject o = new JsonObject();
         o.addProperty("path", this.path());
         JsonArray k = new JsonArray();
         this.keys.forEach(k::add);
         o.add("keys", k);
         o.addProperty("text", this.text);
         o.addProperty("error", this.error);
         return o;
      }
   }
}
