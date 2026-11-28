package com.wildminds.liveengine.anim.core.flow;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.wildminds.liveengine.anim.core.molang.Expression;

public record DriveSpec(List<DriveSpec.Medium> mediums) {
   public static final DriveSpec EMPTY = new DriveSpec(List.of());
   private static final Set<String> MEDIUM_KEYS = Set.of("when", "rise", "fall", "smooth", "curve", "tempo", "beat");
   private static final Expression ONE = Expression.parse("1");

   public boolean isEmpty() {
      return this.mediums.isEmpty();
   }

   public static DriveSpec parse(JsonObject json) {
      if (json == null) {
         return EMPTY;
      } else {
         List<DriveSpec.Medium> mediums = new ArrayList<>();

         for (Map.Entry<String, JsonElement> m : json.entrySet()) {
            if (m.getValue().isJsonObject()) {
               JsonObject medium = m.getValue().getAsJsonObject();
               Expression when = expr(medium, "when", ONE);
               double rise = num(medium, "rise", 5.0);
               double fall = num(medium, "fall", 8.0);
               double smooth = num(medium, "smooth", 0.0);
               boolean curve = curve(medium, false);
               Expression tempo = expr(medium, "tempo", ONE);
               Map<String, Double> beat = new LinkedHashMap<>();
               if (medium.has("beat") && medium.get("beat").isJsonObject()) {
                  for (Map.Entry<String, JsonElement> e : medium.getAsJsonObject("beat").entrySet()) {
                     if (e.getValue().isJsonPrimitive()) {
                        beat.put(e.getKey(), e.getValue().getAsDouble());
                     }
                  }
               }

               List<DriveSpec.Group> groups = new ArrayList<>();

               for (Map.Entry<String, JsonElement> g : medium.entrySet()) {
                  if (!MEDIUM_KEYS.contains(g.getKey()) && g.getValue().isJsonObject()) {
                     JsonObject group = g.getValue().getAsJsonObject();
                     double groupRise = num(group, "rise", rise);
                     double groupFall = num(group, "fall", fall);
                     double groupSmooth = num(group, "smooth", smooth);
                     boolean groupCurve = curve(group, curve);
                     Map<String, DriveSpec.Entry> entries = new LinkedHashMap<>();
                     if (group.has("clips") && group.get("clips").isJsonObject()) {
                        for (Map.Entry<String, JsonElement> ex : group.getAsJsonObject("clips").entrySet()) {
                           if (ex.getValue().isJsonObject()) {
                              entries.put(ex.getKey(), entry(ex.getValue().getAsJsonObject(), groupRise, groupFall, groupSmooth, groupCurve));
                           }
                        }
                     }

                     groups.add(new DriveSpec.Group(g.getKey(), expr(group, "when", ONE), groupRise, groupFall, groupSmooth, ordered(entries)));
                  }
               }

               mediums.add(new DriveSpec.Medium(m.getKey(), when, rise, fall, smooth, tempo, Map.copyOf(beat), List.copyOf(groups)));
            }
         }

         return new DriveSpec(List.copyOf(mediums));
      }
   }

   private static Map<String, DriveSpec.Entry> ordered(Map<String, DriveSpec.Entry> entries) {
      List<String> order = new ArrayList<>(entries.keySet());

      for (Map.Entry<String, DriveSpec.Entry> e : entries.entrySet()) {
         String before = e.getValue().before();
         if (before != null && entries.containsKey(before) && !before.equals(e.getKey())) {
            order.remove(e.getKey());
            order.add(order.indexOf(before), e.getKey());
         }
      }

      Map<String, DriveSpec.Entry> out = new LinkedHashMap<>();

      for (String key : order) {
         out.put(key, entries.get(key));
      }

      return out;
   }

   private static DriveSpec.Entry entry(JsonObject e, double rise, double fall, double smooth, boolean curve) {
      String play = e.has("play") && e.get("play").isJsonPrimitive() ? e.get("play").getAsString() : null;
      JsonObject spells = e.has("spells") && e.get("spells").isJsonObject() ? e.getAsJsonObject("spells") : null;
      return new DriveSpec.Entry(
         expr(e, "when", ONE),
         play,
         List.copyOf(strings(e, "pool")),
         flag(e, "silent", false),
         flag(e, "optional", false),
         num(e, "speed", 0.0),
         num(e, "max", 0.0),
         flag(e, "reverse", false),
         flag(e, "hold", false),
         flag(e, "steps", false),
         flag(e, "steps_moving", false),
         flag(e, "clip_steps", false),
         List.copyOf(strings(e, "limbs_off")),
         e.has("on_enter") && e.get("on_enter").isJsonPrimitive() ? e.get("on_enter").getAsString() : null,
         e.has("before") && e.get("before").isJsonPrimitive() ? e.get("before").getAsString() : null,
         num(e, "rise", rise),
         num(e, "fall", fall),
         num(e, "smooth", smooth),
         spells == null ? null : expr(spells, "on", null),
         spells == null ? null : expr(spells, "gap", null),
         spells != null && spells.has("after") && spells.get("after").isJsonPrimitive() ? spells.get("after").getAsString() : null,
         curve(e, curve),
         e.has("gait") && e.get("gait").isJsonPrimitive() ? e.get("gait").getAsString() : null
      );
   }

   private static boolean curve(JsonObject json, boolean fallback) {
      return json.has("curve") && json.get("curve").isJsonPrimitive() ? "s".equals(json.get("curve").getAsString()) : fallback;
   }

   private static double num(JsonObject json, String key, double fallback) {
      return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsDouble() : fallback;
   }

   private static boolean flag(JsonObject json, String key, boolean fallback) {
      return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsBoolean() : fallback;
   }

   private static List<String> strings(JsonObject json, String key) {
      List<String> out = new ArrayList<>();
      if (json.has(key) && json.get(key).isJsonArray()) {
         for (JsonElement e : json.getAsJsonArray(key)) {
            out.add(e.getAsString());
         }
      }

      return out;
   }

   private static Expression expr(JsonObject json, String key, Expression fallback) {
      return json.has(key) && json.get(key).isJsonPrimitive() ? Expression.parse(json.get(key).getAsString()) : fallback;
   }

   public static List<String> problems(JsonObject json) {
      List<String> out = new ArrayList<>();
      if (json == null) {
         return out;
      } else {
         for (DriveSpec.Medium m : parse(json).mediums()) {
            if (!m.when().valid()) {
               out.add(m.name() + ".when: " + m.when().error());
            }

            if (!m.tempo().valid()) {
               out.add(m.name() + ".tempo: " + m.tempo().error());
            }

            for (Map.Entry<String, Double> b : m.beat().entrySet()) {
               if (b.getValue() <= 0.0) {
                  out.add(m.name() + ".beat." + b.getKey() + ": a beat is degrees a second, above zero");
               }
            }

            for (DriveSpec.Group g : m.groups()) {
               if (!g.when().valid()) {
                  out.add(m.name() + "." + g.name() + ".when: " + g.when().error());
               }

               for (Map.Entry<String, DriveSpec.Entry> e : g.entries().entrySet()) {
                  DriveSpec.Entry entry = e.getValue();
                  String at = m.name() + "." + g.name() + ".clips." + e.getKey();
                  if (!entry.when().valid()) {
                     out.add(at + ".when: " + entry.when().error());
                  }

                  if (entry.silent() && (entry.play() != null || !entry.pool().isEmpty())) {
                     out.add(at + ": silent, and names a clip");
                  }

                  if (entry.speed() < 0.0) {
                     out.add(at + ".speed: blocks a tick, not negative");
                  }

                  if (entry.spellOn() == null != (entry.spellGap() == null)) {
                     out.add(at + ".spells: needs on and gap");
                  }

                  if (entry.spellOn() != null && !entry.spellOn().valid()) {
                     out.add(at + ".spells.on: " + entry.spellOn().error());
                  }

                  if (entry.spellGap() != null && !entry.spellGap().valid()) {
                     out.add(at + ".spells.gap: " + entry.spellGap().error());
                  }

                  if (entry.spellAfter() != null && !g.entries().containsKey(entry.spellAfter())) {
                     out.add(at + ".spells.after: no entry " + entry.spellAfter() + " in this list");
                  }
               }
            }
         }

         return out;
      }
   }

   public record Entry(
      Expression when,
      String play,
      List<String> pool,
      boolean silent,
      boolean optional,
      double speed,
      double max,
      boolean reverse,
      boolean hold,
      boolean steps,
      boolean stepsMoving,
      boolean clipSteps,
      List<String> limbsOff,
      String onEnter,
      String before,
      double rise,
      double fall,
      double smooth,
      Expression spellOn,
      Expression spellGap,
      String spellAfter,
      boolean curve,
      String gait
   ) {
      public boolean spells() {
         return this.spellOn != null && this.spellGap != null;
      }

      public List<String> clips(String key) {
         if (this.silent) {
            return List.of();
         } else {
            return !this.pool.isEmpty() ? this.pool : List.of(this.play == null ? key : this.play);
         }
      }
   }

   public record Group(String name, Expression when, double rise, double fall, double smooth, Map<String, DriveSpec.Entry> entries) {
   }

   public record Medium(
      String name, Expression when, double rise, double fall, double smooth, Expression tempo, Map<String, Double> beat, List<DriveSpec.Group> groups
   ) {
   }
}
