package com.wildminds.liveengine.anim.core.axial;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

public final class AxialSpec {
   public static final double DAMPING = 0.25;
   public static final double[] STIFFNESS = new double[]{0.1, 0.01};
   public static final double[] BEND = new double[]{20.0, 45.0};
   public static final double[] RADIUS = new double[]{0.5, 0.1};
   public static final double ASLEEP_STIFFNESS = 0.2;
   public static final double FRICTION = 0.9;
   public static final double[] FLOW = new double[]{0.9, 0.0};
   public static final double BUOYANCY = 1.05;
   public static final double[] WATER_DRAG = new double[]{0.1, 0.45};
   public static final double CONE_FACTOR = 2.0;
   public static final double SPINE_STIFFNESS = 1.0;
   public static final double SPINE_BEND = 15.0;
   public static final double SPINE_RADIUS = 0.4;
   public static final double SPINE_TWIST = 10.0;
   public static final AxialSpec EMPTY = new AxialSpec(Map.of(), null, AxialSpec.Look.DEFAULT, List.of(), List.of());
   private static final Set<String> SECTION_KEYS = Set.of(
      "stiffness",
      "damping",
      "bend",
      "cone",
      "radius",
      "asleep_stiffness",
      "friction",
      "flow",
      "tip",
      "head_led",
      "buoyancy",
      "water_drag",
      "water_follow",
      "world_reach",
      "twist_stiffness",
      "twist",
      "drive",
      "air",
      "lift",
      "weight"
   );
   private static final Set<String> LIFT_KEYS = Set.of("share", "max", "lead_ticks", "clear", "rise", "fall", "ease");
   private static final Set<String> HEAD_KEYS = Set.of("counter_roll", "bounce", "reach");
   private static final Set<String> LOOK_KEYS = Set.of("distribution", "head_reach");
   private static final Set<String> GROUP_KEYS = Set.of("lead", "bones", "rows", "strength", "decay", "max_bend");
   private final Map<String, AxialSpec.Section> sections;
   private final AxialSpec.Head head;
   private final AxialSpec.Look look;
   private final List<AxialSpec.DriveGroup> drives;
   private final List<String> problems;

   private AxialSpec(
      Map<String, AxialSpec.Section> sections, AxialSpec.Head head, AxialSpec.Look look, List<AxialSpec.DriveGroup> drives, List<String> problems
   ) {
      this.sections = Collections.unmodifiableMap(new LinkedHashMap<>(sections));
      this.head = head;
      this.look = look;
      this.drives = List.copyOf(drives);
      this.problems = List.copyOf(problems);
   }

   public AxialSpec.Section section(String name) {
      return this.sections.getOrDefault(name, AxialSpec.Section.EMPTY);
   }

   public Map<String, AxialSpec.Section> chains() {
      Map<String, AxialSpec.Section> out = new LinkedHashMap<>();
      this.sections.forEach((name, s) -> {
         if (!name.equals("spine") && s.physical()) {
            out.put(name, s);
         }
      });
      return out;
   }

   public AxialSpec.Head head() {
      return this.head;
   }

   public AxialSpec.Look look() {
      return this.look;
   }

   public List<AxialSpec.DriveGroup> drives() {
      return this.drives;
   }

   public List<String> problems() {
      return this.problems;
   }

   public static AxialSpec parse(JsonObject json) {
      if (json == null) {
         return EMPTY;
      } else {
         Map<String, AxialSpec.Section> sections = new LinkedHashMap<>();
         AxialSpec.Head head = null;
         AxialSpec.Look look = AxialSpec.Look.DEFAULT;
         List<AxialSpec.DriveGroup> drives = new ArrayList<>();
         List<String> problems = new ArrayList<>();

         for (Entry<String, JsonElement> entry : json.entrySet()) {
            String name = entry.getKey();
            if (!entry.getValue().isJsonObject()) {
               problems.add(name + " is not an object");
            } else {
               JsonObject o = entry.getValue().getAsJsonObject();
               if (name.equals("head")) {
                  for (String key : o.keySet()) {
                     if (!HEAD_KEYS.contains(key)) {
                        problems.add("head." + key + " is not a key");
                     }
                  }

                  AxialSpec.Gains roll = gains(o, "counter_roll", AxialSpec.Head.DEFAULT.counterRoll(), problems, "head.counter_roll");
                  double[] bounce = rows(o, "bounce");
                  double frequency = bounce != null && bounce.length >= 1 ? bounce[0] : AxialSpec.Head.DEFAULT.frequency();
                  double damping = bounce != null && bounce.length >= 2 ? bounce[1] : AxialSpec.Head.DEFAULT.damping();
                  head = new AxialSpec.Head(roll, frequency, damping, number(o, "reach", AxialSpec.Head.DEFAULT.reach()));
               } else if (name.equals("look")) {
                  for (String keyx : o.keySet()) {
                     if (!LOOK_KEYS.contains(keyx)) {
                        problems.add("look." + keyx + " is not a key");
                     }
                  }

                  float reach = o.has("head_reach") && o.get("head_reach").isJsonPrimitive() ? o.get("head_reach").getAsFloat() : 1.0F;
                  List<Float> weights = new ArrayList<>();
                  if (o.has("distribution") && o.get("distribution").isJsonArray()) {
                     for (JsonElement w : o.getAsJsonArray("distribution")) {
                        if (w.isJsonPrimitive()) {
                           weights.add(w.getAsFloat());
                        }
                     }
                  }

                  if (!weights.isEmpty() || reach != 1.0F) {
                     float[] wx = new float[weights.size()];

                     for (int i = 0; i < wx.length; i++) {
                        wx[i] = weights.get(i);
                     }

                     look = new AxialSpec.Look(wx, reach);
                  }
               } else if (name.equals("drives")) {
                  drives.addAll(groups(o, problems));
               } else {
                  for (String keyxx : o.keySet()) {
                     if (!SECTION_KEYS.contains(keyxx)) {
                        problems.add(name + "." + keyxx + " is not a key");
                     }
                  }

                  double[] air = rows(o, "air");
                  if (air != null && air.length != 2) {
                     problems.add(name + ".air is not [along, across]");
                  }

                  double[] waterDrag = rows(o, "water_drag");
                  if (waterDrag != null && waterDrag.length > 2) {
                     problems.add(name + ".water_drag is not [along, across]");
                  }

                  sections.put(
                     name,
                     new AxialSpec.Section(
                        rows(o, "stiffness"),
                        boxed(o, "damping"),
                        rows(o, "bend"),
                        rows(o, "cone"),
                        rows(o, "radius"),
                        boxed(o, "asleep_stiffness"),
                        boxed(o, "friction"),
                        rows(o, "flow"),
                        boxed(o, "tip"),
                        o.has("head_led") ? o.get("head_led").getAsBoolean() : null,
                        boxed(o, "buoyancy"),
                        waterDrag,
                        rows(o, "water_follow"),
                        rows(o, "world_reach"),
                        rows(o, "twist_stiffness"),
                        rows(o, "twist"),
                        o.has("drive") ? gains(o, "drive", AxialSpec.Gains.ALL, problems, name + ".drive") : null,
                        air,
                        lift(o, name, problems),
                        boxed(o, "weight")
                     )
                  );
               }
            }
         }

         return new AxialSpec(sections, head, look, drives, problems);
      }
   }

   private static List<AxialSpec.DriveGroup> groups(JsonObject o, List<String> problems) {
      List<AxialSpec.DriveGroup> out = new ArrayList<>();

      for (String key : o.keySet()) {
         if (!key.equals("groups")) {
            problems.add("drives." + key + " is not a key");
         }
      }

      if (o.has("groups") && o.get("groups").isJsonArray()) {
         for (JsonElement element : o.getAsJsonArray("groups")) {
            if (element.isJsonObject()) {
               JsonObject g = element.getAsJsonObject();

               for (String keyx : g.keySet()) {
                  if (!GROUP_KEYS.contains(keyx)) {
                     problems.add("drives group." + keyx + " is not a key");
                  }
               }

               List<String> bones = new ArrayList<>();
               if (g.has("bones") && g.get("bones").isJsonArray()) {
                  for (JsonElement bone : g.getAsJsonArray("bones")) {
                     bones.add(bone.getAsString());
                  }
               }

               Map<String, AxialSpec.DriveRow> rows = new LinkedHashMap<>();
               if (g.has("rows") && g.get("rows").isJsonObject()) {
                  for (Entry<String, JsonElement> row : g.getAsJsonObject("rows").entrySet()) {
                     double[] v = row.getValue().isJsonArray() ? array(row.getValue().getAsJsonArray()) : null;
                     if (v != null && v.length >= 3) {
                        rows.put(row.getKey(), new AxialSpec.DriveRow(v[0], v[1], v[2]));
                     } else {
                        problems.add("drives row " + row.getKey() + " is not [strength, decay, max_bend]");
                     }
                  }
               }

               out.add(
                  new AxialSpec.DriveGroup(
                     g.has("lead") && g.get("lead").getAsBoolean(),
                     List.copyOf(bones),
                     Map.copyOf(rows),
                     rows(g, "strength"),
                     rows(g, "decay"),
                     rows(g, "max_bend")
                  )
               );
            }
         }

         return out;
      } else {
         return out;
      }
   }

   private static AxialSpec.Lift lift(JsonObject o, String name, List<String> problems) {
      if (!o.has("lift")) {
         return null;
      } else if (!o.get("lift").isJsonObject()) {
         problems.add(name + ".lift is not an object");
         return null;
      } else {
         JsonObject l = o.getAsJsonObject("lift");

         for (String key : l.keySet()) {
            if (!LIFT_KEYS.contains(key)) {
               problems.add(name + ".lift." + key + " is not a key");
            }
         }

         AxialSpec.Lift d = AxialSpec.Lift.DEFAULT;
         return new AxialSpec.Lift(
            number(l, "share", d.share()),
            number(l, "max", d.maxDeg()),
            number(l, "lead_ticks", d.leadTicks()),
            number(l, "clear", d.clear()),
            number(l, "rise", d.rise()),
            number(l, "fall", d.fall()),
            number(l, "ease", d.ease())
         );
      }
   }

   private static AxialSpec.Gains gains(JsonObject o, String key, AxialSpec.Gains fallback, List<String> problems, String where) {
      if (!o.has(key)) {
         return fallback;
      } else {
         JsonElement e = o.get(key);
         if (e.isJsonPrimitive()) {
            double g = e.getAsDouble();
            return new AxialSpec.Gains(g, g, g);
         } else if (!e.isJsonObject()) {
            problems.add(where + " is not a number or an object");
            return fallback;
         } else {
            JsonObject g = e.getAsJsonObject();

            for (String m : g.keySet()) {
               if (!m.equals("ground") && !m.equals("air") && !m.equals("water")) {
                  problems.add(where + "." + m + " is not a medium");
               }
            }

            return new AxialSpec.Gains(number(g, "ground", fallback.ground()), number(g, "air", fallback.air()), number(g, "water", fallback.water()));
         }
      }
   }

   private static double number(JsonObject o, String key, double fallback) {
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsDouble() : fallback;
   }

   private static Double boxed(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsDouble() : null;
   }

   private static double[] rows(JsonObject o, String key) {
      if (!o.has(key)) {
         return null;
      } else {
         JsonElement e = o.get(key);
         if (e.isJsonPrimitive()) {
            return new double[]{e.getAsDouble()};
         } else if (!e.isJsonArray()) {
            return null;
         } else {
            double[] out = array(e.getAsJsonArray());
            return out.length == 0 ? null : out;
         }
      }
   }

   private static double[] array(JsonArray a) {
      double[] out = new double[a.size()];

      for (int i = 0; i < out.length; i++) {
         out[i] = a.get(i).getAsDouble();
      }

      return out;
   }

   public record DriveGroup(boolean lead, List<String> bones, Map<String, AxialSpec.DriveRow> rows, double[] strength, double[] decay, double[] max) {
      public AxialSpec.DriveRow rowFor(String bone) {
         AxialSpec.DriveRow explicit = this.rows.get(bone);
         if (explicit != null) {
            return explicit;
         } else if (this.strength != null && this.decay != null && this.max != null) {
            int i = this.bones.indexOf(bone);
            return i < 0
               ? null
               : new AxialSpec.DriveRow(
                  AxialSpec.Section.row(this.strength, i, this.bones.size(), 0.0),
                  AxialSpec.Section.row(this.decay, i, this.bones.size(), 0.0),
                  AxialSpec.Section.row(this.max, i, this.bones.size(), 0.0)
               );
         } else {
            return null;
         }
      }
   }

   public record DriveRow(double strength, double decay, double max) {
   }

   public record Gains(double ground, double air, double water) {
      public static final AxialSpec.Gains ALL = new AxialSpec.Gains(1.0, 1.0, 1.0);
   }

   public record Head(AxialSpec.Gains counterRoll, double frequency, double damping, double reach) {
      public static final AxialSpec.Head DEFAULT = new AxialSpec.Head(new AxialSpec.Gains(1.0, 0.0, 0.0), 0.0, 1.0, 25.0);
   }

   public record Lift(double share, double maxDeg, double leadTicks, double clear, double rise, double fall, double ease) {
      public static final AxialSpec.Lift DEFAULT = new AxialSpec.Lift(0.75, 90.0, 8.0, 0.1, 0.75, 0.3, 5.0);
   }

   public record Look(float[] weights, float headReach) {
      private static final float[] SHIPPED = new float[]{0.25F, 0.3F, 0.35F, 0.4F, 0.45F, 0.5F};
      public static final AxialSpec.Look DEFAULT = new AxialSpec.Look(SHIPPED, 1.0F);

      public Look(float[] weights, float headReach) {
         weights = weights != null && weights.length != 0 ? (float[])weights.clone() : SHIPPED;
         headReach = Float.isFinite(headReach) ? Math.max(0.0F, Math.min(1.0F, headReach)) : 1.0F;
         this.weights = weights;
         this.headReach = headReach;
      }

      public float weight(int index) {
         return this.weights[Math.min(index, this.weights.length - 1)];
      }

      public int neckSlots() {
         return Math.max(0, this.weights.length - 1);
      }
   }

   public record Section(
      double[] stiffness,
      Double damping,
      double[] bend,
      double[] cone,
      double[] radius,
      Double asleepStiffness,
      Double friction,
      double[] flow,
      Double tip,
      Boolean headLed,
      Double buoyancy,
      double[] waterDrag,
      double[] waterFollow,
      double[] worldReach,
      double[] twistStiffness,
      double[] twist,
      AxialSpec.Gains drive,
      double[] air,
      AxialSpec.Lift lift,
      Double weight
   ) {
      public static final AxialSpec.Section EMPTY = new AxialSpec.Section(
         null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null
      );

      public static double row(double[] rows, int i, int count, double fallback) {
         if (rows != null && rows.length != 0) {
            if (rows.length == 1) {
               return rows[0];
            } else if (rows.length == 2) {
               double t = count <= 1 ? 0.0 : (double)i / (count - 1);
               return rows[0] + (rows[1] - rows[0]) * t;
            } else {
               return rows[Math.min(i, rows.length - 1)];
            }
         } else {
            return fallback;
         }
      }

      public boolean physical() {
         return this.stiffness != null || this.bend != null || this.cone != null || this.headLed != null || this.tip != null;
      }
   }
}
