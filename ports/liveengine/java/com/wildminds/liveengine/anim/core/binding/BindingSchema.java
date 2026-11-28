package com.wildminds.liveengine.anim.core.binding;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.wildminds.liveengine.anim.core.clip.Easing;

public final class BindingSchema {
   private static final Map<String, BindingSchema.Entry> ENTRIES = new LinkedHashMap<>();
   private static String group = "file";
   private static final Double ZERO = 0.0;
   private static final Double ONE = 1.0;

   private BindingSchema() {
   }

   public static List<BindingSchema.Entry> entries() {
      return Collections.unmodifiableList(new ArrayList<>(ENTRIES.values()));
   }

   public static BindingSchema.Entry find(String path) {
      BindingSchema.Entry exact = ENTRIES.get(path);
      return exact != null ? exact : find(List.of(path.split("\\.", -1)));
   }

   public static BindingSchema.Entry find(List<String> path) {
      BindingSchema.Entry exact = ENTRIES.get(String.join(".", path));
      if (exact != null) {
         return exact;
      } else {
         String[] segs = path.toArray(new String[0]);
         BindingSchema.Entry best = null;
         int bestScore = -1;

         for (BindingSchema.Entry e : ENTRIES.values()) {
            String[] pat = e.path.split("\\.", -1);
            if (pat.length == segs.length) {
               int score = 0;
               boolean ok = true;

               for (int i = 0; i < pat.length && ok; i++) {
                  if (pat[i].equals(segs[i])) {
                     score += 2;
                  } else if (wild(pat[i], segs[i])) {
                     score++;
                  } else {
                     ok = false;
                  }
               }

               if (ok && score > bestScore) {
                  best = e;
                  bestScore = score;
               }
            }
         }

         return best;
      }
   }

   private static boolean wild(String pattern, String seg) {
      if (pattern.equals("*")) {
         return !seg.endsWith("[]");
      } else {
         return pattern.equals("*[]") ? seg.endsWith("[]") : false;
      }
   }

   public static JsonObject toJson() {
      JsonObject out = new JsonObject();
      JsonArray entries = new JsonArray();

      for (BindingSchema.Entry e : ENTRIES.values()) {
         entries.add(e.toJson());
      }

      out.add("entries", entries);
      JsonObject kinds = new JsonObject();
      JsonArray signals = new JsonArray();

      for (SignalTable.Signal s : SignalTable.signals()) {
         signals.add(s.toJson());
      }

      kinds.add("signals", signals);
      out.add("tables", kinds);
      JsonArray easings = new JsonArray();
      Easing.names().forEach(easings::add);
      out.add("easings", easings);
      return out;
   }

   private static void key(String path, BindingSchema.Kind kind, String text) {
      add(path, kind, BindingSchema.Ref.NONE, null, null, null, null, List.of(), text);
   }

   private static void ref(String path, BindingSchema.Kind kind, BindingSchema.Ref ref, String text) {
      add(path, kind, ref, null, null, null, null, List.of(), text);
   }

   private static void num(String path, String unit, Double min, Double max, String fallback, String text) {
      add(path, BindingSchema.Kind.NUMBER, BindingSchema.Ref.NONE, unit, min, max, fallback, List.of(), text);
   }

   private static void row(String path, String unit, Double min, Double max, String fallback, String text) {
      add(path, BindingSchema.Kind.ROW, BindingSchema.Ref.NONE, unit, min, max, fallback, List.of(), text);
   }

   private static void bool(String path, String fallback, String text) {
      add(path, BindingSchema.Kind.BOOL, BindingSchema.Ref.NONE, null, null, null, fallback, List.of(), text);
   }

   private static void choice(String path, String fallback, List<String> choices, String text) {
      add(path, BindingSchema.Kind.ENUM, BindingSchema.Ref.NONE, null, null, null, fallback, choices, text);
   }

   private static void add(
      String path, BindingSchema.Kind kind, BindingSchema.Ref ref, String unit, Double min, Double max, String fallback, List<String> choices, String text
   ) {
      ENTRIES.put(path, new BindingSchema.Entry(path, kind, ref, unit, min, max, fallback, List.copyOf(choices), group, text));
   }

   static {
      ref("extends", BindingSchema.Kind.STRING, BindingSchema.Ref.TEMPLATE, "The template this file is written over");
      key("params", BindingSchema.Kind.MAP, "Named numbers the file's expressions read as $name");
      num("params.*", null, null, null, null, "A named number");
      key("clips", BindingSchema.Kind.MAP, "Clip names this body plays under another name: binding name to file clip");
      ref("clips.*", BindingSchema.Kind.STRING, BindingSchema.Ref.CLIP, "The file clip played for this name");
      key("wall_hit", BindingSchema.Kind.OBJECT, "The push off a wall after a hit");
      num("wall_hit.push_off_ticks", "ticks", ZERO, 100.0, "8", "How long the body pushes off a wall it hit");
      group = "layers";
      key("layers", BindingSchema.Kind.LIST, "The clip layers, bottom first");
      key("layers[]", BindingSchema.Kind.OBJECT, "One clip layer");
      ref("layers[].name", BindingSchema.Kind.STRING, BindingSchema.Ref.LAYER, "The layer's name; its controller has the same name");
      choice(
         "layers[].mode",
         "override",
         List.of("override", "additive", "weighted"),
         "Override replaces the keyed bones, additive adds its clip, weighted blends by the state's weight"
      );
      num("layers[].transition", "ticks", ZERO, 200.0, "0", "Blend time when the layer changes clip");
      ref("layers[].easing", BindingSchema.Kind.STRING, BindingSchema.Ref.EASING, "The blend's curve");
      ref("layers[].mask", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE_GROUP, "The bone group the layer may move");
      group = "controllers";
      key("controllers", BindingSchema.Kind.MAP, "One state machine per layer, by the layer's name");
      key("controllers.*", BindingSchema.Kind.OBJECT, "A layer's state machine");
      ref("controllers.*.initial", BindingSchema.Kind.STRING, BindingSchema.Ref.STATE, "The state the machine starts in");
      key("controllers.*.active_when", BindingSchema.Kind.CONDITION, "The machine runs only while this holds");
      key("controllers.*.any", BindingSchema.Kind.LIST, "Transitions from any state, the first that holds wins");
      key("controllers.*.any[]", BindingSchema.Kind.OBJECT, "One transition");
      ref("controllers.*.any[].to", BindingSchema.Kind.STRING, BindingSchema.Ref.STATE, "The state it goes to");
      key("controllers.*.any[].when", BindingSchema.Kind.CONDITION, "When it goes");
      bool("controllers.*.any[].edge", "false", "Goes only on the tick the condition starts to hold");
      key("controllers.*.states", BindingSchema.Kind.MAP, "The machine's states");
      key("controllers.*.states.*", BindingSchema.Kind.OBJECT, "One state");
      ref("controllers.*.states.*.play", BindingSchema.Kind.STRING, BindingSchema.Ref.CLIP, "The clip the state plays");
      ref("controllers.*.states.*.clip", BindingSchema.Kind.STRING, BindingSchema.Ref.CLIP, "The clip the state plays, by its full name");
      choice("controllers.*.states.*.behavior", "LOOP", List.of("LOOP", "PLAY_ONCE", "HOLD_ON_LAST_FRAME"), "How the clip plays");
      key("controllers.*.states.*.suppress", BindingSchema.Kind.LIST, "Layers kept quiet while this state holds");
      ref("controllers.*.states.*.suppress[]", BindingSchema.Kind.STRING, BindingSchema.Ref.LAYER, "A layer kept quiet");
      ref("controllers.*.states.*.speed_from", BindingSchema.Kind.STRING, BindingSchema.Ref.LAYER, "Plays at the rate of this layer");
      ref("controllers.*.states.*.sync_to", BindingSchema.Kind.STRING, BindingSchema.Ref.LAYER, "Starts again with this layer's clip");
      add(
         "controllers.*.states.*.anim_weight",
         BindingSchema.Kind.EXPR,
         BindingSchema.Ref.NONE,
         null,
         ZERO,
         ONE,
         "1.0",
         List.of(),
         "A weighted layer's target weight"
      );
      num("controllers.*.states.*.weight_in", "per tick", ZERO, ONE, null, "Share of the gap to the weight closed a tick");
      num("controllers.*.states.*.weight_out_ticks", "ticks", ZERO, 200.0, null, "Ticks the weight takes to fade out");
      bool("controllers.*.states.*.weight_on_wake", "false", "The weight starts at its target after a change of transport");
      add(
         "controllers.*.states.*.anim_speed",
         BindingSchema.Kind.EXPR,
         BindingSchema.Ref.NONE,
         "x",
         null,
         null,
         "1.0",
         List.of(),
         "The clip's playback rate; negative plays it backward"
      );
      key("controllers.*.states.*.transitions", BindingSchema.Kind.MAP, "Transitions from this state, by target state");
      key("controllers.*.states.*.transitions.*", BindingSchema.Kind.CONDITION, "When it goes to that state");
      key("controllers.*.states.*.dwell", BindingSchema.Kind.OBJECT, "How long the state holds before its transitions are read");
      num("controllers.*.states.*.dwell.min", "ticks", ZERO, null, null, "Shortest hold");
      num("controllers.*.states.*.dwell.max", "ticks", ZERO, null, null, "Longest hold");
      bool("controllers.*.states.*.exit_on_clip_end", "false", "Leaves when its clip ends");
      num("controllers.*.states.*.cooldown", "ticks", ZERO, null, null, "Ticks before the state may come again");
      bool("controllers.*.states.*.optional", "false", "A missing clip is not a problem");
      key("controllers.*.states.*.pool", BindingSchema.Kind.LIST, "Clips picked at random when the state starts");
      key("controllers.*.states.*.pool[]", BindingSchema.Kind.OBJECT, "One pool entry");
      ref("controllers.*.states.*.pool[].play", BindingSchema.Kind.STRING, BindingSchema.Ref.CLIP, "The entry's clip");
      ref("controllers.*.states.*.pool[].clip", BindingSchema.Kind.STRING, BindingSchema.Ref.CLIP, "The entry's clip, by its full name");
      key("controllers.*.states.*.pool[].when", BindingSchema.Kind.CONDITION, "The entry may be picked only while this holds");
      num("controllers.*.states.*.pool[].weight", null, ZERO, null, "1", "The entry's share of the pick");
      num("controllers.*.states.*.pool[].cooldown", "ticks", ZERO, null, null, "Ticks before the entry may come again");
      bool("controllers.*.states.*.pool[].optional", "false", "A missing clip is not a problem");
      key("controllers.*.states.*.on_enter", BindingSchema.Kind.OBJECT, "An event fired when the state starts");
      ref("controllers.*.states.*.on_enter.event", BindingSchema.Kind.STRING, BindingSchema.Ref.EVENT, "The event's key");
      key("controllers.*.states.*.on_exit", BindingSchema.Kind.OBJECT, "An event fired when the state ends");
      ref("controllers.*.states.*.on_exit.event", BindingSchema.Kind.STRING, BindingSchema.Ref.EVENT, "The event's key");
      bool("controllers.*.states.*.steps", "false", "The standing feet may take paced steps");
      bool("controllers.*.states.*.steps_moving", "false", "The steps run while the body moves");
      key("controllers.*.states.*.limbs_off", BindingSchema.Kind.LIST, "Limbs the reach leaves to the clip");
      ref("controllers.*.states.*.limbs_off[]", BindingSchema.Kind.STRING, BindingSchema.Ref.LIMB, "A limb by its steps.limbs name");
      group = "events";
      key("events", BindingSchema.Kind.MAP, "What a body does on an event: a sound, particles, a clip");
      key("events.*", BindingSchema.Kind.OBJECT, "One event's row");
      ref("events.*.sound", BindingSchema.Kind.STRING, BindingSchema.Ref.SOUND, "The sound: a voice of the species or a sound id");
      ref("events.*.particle", BindingSchema.Kind.STRING, BindingSchema.Ref.PARTICLE, "The particle id");
      add("events.*.particle_count", BindingSchema.Kind.INT, BindingSchema.Ref.NONE, null, ZERO, 200.0, "1", List.of(), "How many particles");
      num("events.*.particle_spread", "blocks", ZERO, 10.0, null, "How far the particles spread");
      num("events.*.particle_rise", "blocks/tick", null, null, null, "How fast the particles rise");
      num("events.*.cooldown", "ticks", ZERO, null, null, "Ticks before the event fires again");
      num("events.*.wash", "ticks", ZERO, null, null, "Ticks the wash of the event lasts");
      bool("events.*.optional", "false", "A missing sound or clip is not a problem");
      ref("events.*.layer", BindingSchema.Kind.STRING, BindingSchema.Ref.LAYER, "The layer the event's clip plays on");
      ref("events.*.play", BindingSchema.Kind.STRING, BindingSchema.Ref.CLIP, "The event's clip");
      ref("events.*.clip", BindingSchema.Kind.STRING, BindingSchema.Ref.CLIP, "The event's clip, by its full name");
      ref("events.*.bone", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The bone the particles come from");
      key("events.*.bones", BindingSchema.Kind.LIST, "Bones the particles come from");
      ref("events.*.bones[]", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "A bone the particles come from");
      num("events.*.linger", "ticks", ZERO, null, null, "Ticks the particles keep coming");
      num("events.*.repeat_every", "ticks", ZERO, null, null, "Ticks between particles while it lingers");
      group = "bone groups";
      key("bone_groups", BindingSchema.Kind.MAP, "Named bone sets a layer mask names");
      key("bone_groups.*", BindingSchema.Kind.OBJECT, "One bone group");
      key("bone_groups.*.allow", BindingSchema.Kind.LIST, "Bone name patterns in the group (* matches any text)");
      key("bone_groups.*.allow[]", BindingSchema.Kind.STRING, "A bone name pattern");
      key("bone_groups.*.exclude", BindingSchema.Kind.LIST, "Bone name patterns left out of the group");
      key("bone_groups.*.exclude[]", BindingSchema.Kind.STRING, "A bone name pattern");
      group = "steps";
      key("steps", BindingSchema.Kind.OBJECT, "The Limb layer: legs, attitude, body motion, gait");
      bool("steps.enabled", "true", "The Limb layer runs");
      key("steps.limbs", BindingSchema.Kind.MAP, "The legs that reach and step, by name");
      key("steps.limbs.*", BindingSchema.Kind.OBJECT, "One leg");
      ref("steps.limbs.*.root", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The hip or shoulder bone");
      ref("steps.limbs.*.mid", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The knee or elbow bone");
      ref("steps.limbs.*.knee", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The third bone of a Z-leg (metatarsals)");
      ref("steps.limbs.*.foot", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The foot bone");
      num("steps.limbs.*.reach_up", "px", null, null, null, "How far the foot may rise to the ground");
      num("steps.limbs.*.reach_down", "px", null, null, null, "How far the foot may drop to the ground");
      num("steps.limbs.*.zone", null, ZERO, null, null, "The foot's step zone; its leash and its lead are shares of it (default the gait's zone)");
      num("steps.limbs.*.reach_in", "blocks", ZERO, null, null, "How far inside its home, toward the body's midline, the foot may stand");
      bool("steps.limbs.*.reach", "true", "The foot reaches for the ground");
      bool("steps.limbs.*.splay", "false", "The leg splays out to reach");
      key("steps.limbs.*.anchors", BindingSchema.Kind.LIST, "Bones that hold the foot's place");
      ref("steps.limbs.*.anchors[]", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "An anchor bone");
      key("steps.limbs.*.plant_high", BindingSchema.Kind.RAW, "Bone turns when the planted foot is high, by bone");
      key("steps.limbs.*.plant_low", BindingSchema.Kind.RAW, "Bone turns when the planted foot is low, by bone");
      key("steps.attitude", BindingSchema.Kind.OBJECT, "The body on its feet: pitch, roll and lean from the ground");
      bool("steps.attitude.enabled", "true", "The attitude runs");
      key("steps.attitude.probes", BindingSchema.Kind.OBJECT, "Where the ground is probed, in blocks from the body's centre");
      num("steps.attitude.probes.forward", "blocks", ZERO, 10.0, null, "Probe ahead");
      num("steps.attitude.probes.back", "blocks", ZERO, 10.0, null, "Probe behind");
      num("steps.attitude.probes.side", "blocks", ZERO, 10.0, null, "Probe to each side");
      num("steps.attitude.band", "deg", ZERO, 90.0, null, "Ground slopes under this are ignored");
      num("steps.attitude.pitch", null, ZERO, ONE, null, "Share of the ground's pitch the body takes");
      bool("steps.attitude.roll", "true", "The body rolls with the ground");
      bool("steps.attitude.translation", "true", "The body moves up and down with the ground");
      num("steps.attitude.lean", null, ZERO, ONE, null, "Share of the ground's slope the body leans by");
      key("steps.body", BindingSchema.Kind.OBJECT, "The body's motion over the gait");
      key("steps.body.style", BindingSchema.Kind.OBJECT, "The gait style the springs are made from");
      add("steps.body.style.chest", BindingSchema.Kind.PAIR, BindingSchema.Ref.NONE, "deg", null, null, null, List.of(), "Chest yaw and roll");
      add("steps.body.style.hips", BindingSchema.Kind.PAIR, BindingSchema.Ref.NONE, "deg", null, null, null, List.of(), "Hips yaw and roll");
      num("steps.body.style.frequency", "Hz", ZERO, 20.0, null, "The springs' frequency");
      add("steps.body.style.damping", BindingSchema.Kind.PAIR, BindingSchema.Ref.NONE, null, ZERO, ONE, null, List.of(), "Chest and hips damping");
      num("steps.body.style.bob", "px", ZERO, null, null, "Up and down with the steps");
      num("steps.body.style.nod", "deg", ZERO, null, null, "Pitch with the steps");
      num("steps.body.style.neck_hold", null, ZERO, ONE, null, "How much the neck holds the head still");
      num("steps.body.style.neck_centre", null, ZERO, ONE, null, "Where along the neck the hold turns");
      num("steps.body.style.slither", null, ZERO, null, null, "The neck's S-curve with the steps");
      add(
         "steps.body.style.slither_lag",
         BindingSchema.Kind.PAIR,
         BindingSchema.Ref.NONE,
         "Hz",
         null,
         null,
         null,
         List.of(),
         "The neck's lag frequency and damping"
      );
      num("steps.body.style.tail_whip", null, ZERO, null, null, "The tail's whip with the steps");
      num("steps.body.style.tail_lag", "Hz", ZERO, null, null, "The tail's lag frequency");
      num("steps.body.style.side", "px", null, null, null, "Sideways shift with the lean");
      key("steps.body.springs", BindingSchema.Kind.MAP, "Hand-made springs over the style's");
      key("steps.body.springs.*", BindingSchema.Kind.OBJECT, "One spring");
      key("steps.body.springs.*.target", BindingSchema.Kind.EXPR, "What the spring follows");
      row("steps.body.springs.*.frequency", "Hz", ZERO, null, null, "The spring's frequency");
      row("steps.body.springs.*.damping", null, ZERO, ONE, null, "The spring's damping");
      num("steps.body.springs.*.limit", null, ZERO, null, null, "The spring's limit");
      key("steps.body.channels", BindingSchema.Kind.MAP, "Bone channels written by spring expressions: bone.rx and the like");
      key("steps.body.channels.*", BindingSchema.Kind.EXPR, "The channel's expression");
      key("steps.turn", BindingSchema.Kind.MAP, "The legs' answer to a turn on the spot, by leg bone");
      key("steps.turn.*", BindingSchema.Kind.RAW, "[side, frequency, damping, limit]");
      key("steps.gait", BindingSchema.Kind.OBJECT, "The step planner");
      key("steps.gaits", BindingSchema.Kind.MAP, "Named gaits over steps.gait, taken by the drive entries that name them");
      key("steps.gaits.*", BindingSchema.Kind.RAW, "A named gait: any steps.gait key, over the binding's own");
      num("steps.gait.reverse_from", "deg", ZERO, 180.0, null, "A steered body walks backward past this angle off its facing");
      num("steps.gait.turn_ticks", "ticks", ZERO, null, null, "Standing, the home's travel over this many ticks is one step");
      num("steps.gait.step_ticks", "ticks", ZERO, null, null, "The most ticks a paced step takes");
      num("steps.gait.step_speed", "blocks/tick", ZERO, null, null, "A paced step's speed along the ground");
      num("steps.gait.stride_ticks", "ticks", ZERO, null, null, "The body's travel over this many ticks is one stride");
      num("steps.gait.stride_share", null, ZERO, ONE, null, "The longest leading half stride, as a share of the limb's horizontal reach");
      num("steps.gait.stride_floor", null, ZERO, ONE, null, "The stride at a creep, as a share");
      num("steps.gait.lift_share", null, ZERO, ONE, null, "A paced step's lift at mid-arc, as a share of the limb's length");
      num("steps.gait.lift_full_share", null, ZERO, null, null, "A step this long, in limb lengths, lifts the whole arc; a shorter one lifts its share");
      num("steps.gait.swing_min_ticks", "ticks", ZERO, null, null, "The fewest ticks any step swings over");
      num("steps.gait.land_speed", null, ZERO, ONE, null, "0 sets a foot down softly, 1 lifts it early and drops it onto the ground");
      num("steps.gait.impact", null, ZERO, null, null, "A full step's touchdown pulse, read as gait.*_impact");
      num("steps.gait.impact_ticks", "ticks", ZERO, null, null, "Ticks a touchdown pulse takes to die away");
      num("steps.gait.clip_lift", "blocks", ZERO, null, null, "How high a clip must lift a foot to take it over; 0 never");
      num("steps.gait.lead_share", null, ZERO, null, null, "The most a paced step lands ahead of its home, in step zones");
      num("steps.gait.lead_ticks", "ticks", ZERO, null, null, "A paced step lands ahead by the home's velocity over this many ticks");
      num("steps.gait.leash_share", null, ZERO, null, null, "A standing foot's leash, in step zones");
      num("steps.gait.pace_share", "x", ZERO, null, null, "A paced step's pace is at least this many times the home's speed");
      num("steps.gait.release_ticks", "ticks", ZERO, null, null, "Ticks over which a released pin bleeds into the clip's placement");
      num("steps.gait.trigger_ticks", "ticks", ZERO, null, null, "The trigger radius grows by the body's travel over this many ticks");
      num("steps.gait.landing_rate", null, ZERO, ONE, null, "How fast a landing foot settles");
      num("steps.gait.zone", null, ZERO, null, null, "The step zone of a limb that writes none");
      group = "rig";
      key("rig", BindingSchema.Kind.OBJECT, "The procedural rig");
      key("rig.passes", BindingSchema.Kind.LIST, "The passes, in order");
      ref("rig.passes[]", BindingSchema.Kind.STRING, BindingSchema.Ref.PASS, "A pass");
      key("rig.prefixes", BindingSchema.Kind.LIST, "One prefix per head: chains name their bones without it");
      key("rig.prefixes[]", BindingSchema.Kind.STRING, "A head's prefix");
      key("rig.tracked", BindingSchema.Kind.MAP, "Points the game reads, by name: the mouth");
      ref("rig.tracked.*", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The bone of that point, or muzzle: the breath's muzzle anchor");
      key("rig.chains", BindingSchema.Kind.MAP, "The bone chains, by name: neck, head, tail, spine, wings, root");
      key("rig.chains.*", BindingSchema.Kind.LIST, "The chain's bones, base first");
      ref("rig.chains.*[]", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "A bone of the chain");
      key("rig.parts", BindingSchema.Kind.LIST, "The hitbox parts");
      key("rig.parts[]", BindingSchema.Kind.OBJECT, "One part");
      ref("rig.parts[].bone", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The bone the part follows");
      key("rig.parts[].name", BindingSchema.Kind.STRING, "The part's name");
      num("rig.parts[].width", "blocks", ZERO, 10.0, null, "The part's width");
      num("rig.parts[].height", "blocks", ZERO, 10.0, null, "The part's height");
      num("rig.parts[].stretch", null, ZERO, 4.0, "1", "How far the part stretches along its bone");
      num("rig.parts[].damage", "x", ZERO, 10.0, "1", "Damage taken through the part");
      bool("rig.parts[].head", "false", "The part is the head");
      bool("rig.parts[].walkable", "false", "A rider may stand on the part");
      key("rig.parts[].resist", BindingSchema.Kind.MAP, "Damage taken through the part, by damage type tag");
      num("rig.parts[].resist.*", "x", ZERO, 10.0, null, "Damage taken from that tag");
      ref("rig.parts[].toward", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The bone the part points to");
      key("rig.parts[].rest", BindingSchema.Kind.RAW, "Made from the model at load: the part's place at rest");
      key("rig.carry", BindingSchema.Kind.OBJECT, "Where a carried item sits");
      ref("rig.carry.bone", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The bone that carries");
      add("rig.carry.offset", BindingSchema.Kind.VEC3, BindingSchema.Ref.NONE, "px", null, null, null, List.of(), "The item's place on the bone");
      add("rig.carry.rotation", BindingSchema.Kind.VEC3, BindingSchema.Ref.NONE, "deg", null, null, null, List.of(), "The item's turn");
      num("rig.carry.scale", "x", ZERO, 10.0, "1", "The item's scale");
      key("rig.grip", BindingSchema.Kind.OBJECT, "The grip: what the body takes in its grippers");
      key("rig.grip.grippers", BindingSchema.Kind.LIST, "The grippers");
      key("rig.grip.grippers[]", BindingSchema.Kind.OBJECT, "One gripper");
      key("rig.grip.grippers[].limb", BindingSchema.Kind.LIST, "The gripper's bones, root first");
      ref("rig.grip.grippers[].limb[]", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "A bone of the gripper");
      ref("rig.grip.grippers[].bone", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "A one-bone gripper");
      add("rig.grip.grippers[].at", BindingSchema.Kind.VEC3, BindingSchema.Ref.NONE, "blocks", null, null, null, List.of(), "The gripper's point on the body");
      num("rig.grip.grippers[].reach", "blocks", ZERO, 10.0, null, "How far the gripper reaches");
      add("rig.grip.hold", BindingSchema.Kind.VEC3, BindingSchema.Ref.NONE, "blocks", null, null, null, List.of(), "Where the held body hangs");
      key("rig.grip.limits", BindingSchema.Kind.OBJECT, "How far the held body swings");
      num("rig.grip.limits.forward", "deg", ZERO, 180.0, null, "Forward");
      num("rig.grip.limits.back", "deg", ZERO, 180.0, null, "Back");
      num("rig.grip.limits.side", "deg", ZERO, 180.0, null, "Sideways");
      num("rig.grip.band", "blocks", ZERO, null, null, "The grip's band");
      key("rig.grip.media", BindingSchema.Kind.LIST, "Where the body may grip");
      add("rig.grip.media[]", BindingSchema.Kind.ENUM, BindingSchema.Ref.NONE, null, null, null, null, List.of("ground", "air", "water"), "A medium");
      key("rig.swim", BindingSchema.Kind.OBJECT, "The swim: a preset and this body's changes to it");
      ref("rig.swim.preset", BindingSchema.Kind.STRING, BindingSchema.Ref.PRESET, "The swim preset");
      key("rig.swim.float", BindingSchema.Kind.LIST, "Points that float");
      key("rig.swim.float[]", BindingSchema.Kind.OBJECT, "One float point");
      ref("rig.swim.float[].bone", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The bone that turns to float");
      ref("rig.swim.float[].point", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "The bone whose place floats");
      num("rig.swim.float[].depth", "px", null, null, null, "The point's depth under the surface");
      bool("rig.swim.float[].move", "false", "The bone moves, not only turns");
      num("rig.swim.float[].max", "deg", ZERO, 180.0, null, "The largest turn");
      choice("rig.swim.float[].axis", "x", List.of("x", "y", "z"), "The axis it turns about");
      choice("rig.swim.float[].wing", null, List.of("left", "right"), "The wing it belongs to");
      key("rig.swim.rate", BindingSchema.Kind.RAW, "The wave's rate");
      key("rig.swim.amplitude", BindingSchema.Kind.RAW, "The wave's amplitude");
      key("rig.swim.roles", BindingSchema.Kind.RAW, "The waves by body role");
      key("rig.swim.role_roots", BindingSchema.Kind.RAW, "The bones each role starts from");
      key("rig.swim.legs", BindingSchema.Kind.RAW, "The legs' paddle, tuck and splay");
      key("rig.swim.wings", BindingSchema.Kind.RAW, "The wings' open, turn and fold");
      key("rig.swim.bone_scale", BindingSchema.Kind.RAW, "Wave scale by bone");
      key("rig.swim.still", BindingSchema.Kind.RAW, "Bones the wave leaves still");
      key("rig.swim.under", BindingSchema.Kind.RAW, "The wave under water");
      num("rig.swim.scale", "x", ZERO, null, "1", "The whole wave's scale");
      key("rig.axial", BindingSchema.Kind.MAP, "The axial stage: one section per chain, and its own blocks");
      key("rig.axial.*", BindingSchema.Kind.OBJECT, "One chain's physics and limits");
      row("rig.axial.*.stiffness", null, ZERO, ONE, null, "The share of the gap to the target closed a tick");
      row("rig.axial.*.damping", null, ZERO, ONE, null, "The speed lost a tick");
      row("rig.axial.*.bend", "deg", ZERO, 180.0, null, "The lag cap: how far a joint lags its target");
      row("rig.axial.*.cone", "deg", ZERO, 180.0, null, "The hard cone around the posed direction (2 x bend if absent)");
      row("rig.axial.*.radius", "blocks", ZERO, 4.0, null, "Contact size, base to tip");
      num("rig.axial.*.tip", "blocks", ZERO, 10.0, null, "Length past the last bone");
      row("rig.axial.*.friction", null, ZERO, ONE, null, "Speed lost along the ground in contact");
      num("rig.axial.*.asleep_stiffness", "x", ZERO, null, null, "Stiffness factor while asleep");
      add(
         "rig.axial.*.flow",
         BindingSchema.Kind.PAIR,
         BindingSchema.Ref.NONE,
         null,
         ZERO,
         null,
         null,
         List.of(),
         "In flight, the stiffness airspeed adds: [hold, speed]"
      );
      bool("rig.axial.*.head_led", "false", "The head leads the neck");
      num("rig.axial.*.buoyancy", "x", ZERO, null, null, "Lift in water");
      add("rig.axial.*.water_drag", BindingSchema.Kind.PAIR, BindingSchema.Ref.NONE, null, ZERO, null, null, List.of(), "Water drag: [along, across]");
      row("rig.axial.*.water_follow", null, ZERO, ONE, null, "How far each joint follows the water");
      num("rig.axial.*.world_reach", "x", ZERO, null, null, "Opt-in: a block pushing sideways opens the cone this much");
      num("rig.axial.*.weight", "x", ZERO, null, "1", "How heavily gravity pulls the chain down against its stiffness");
      row("rig.axial.*.twist_stiffness", null, ZERO, ONE, null, "Opt-in: roll lag along the chain");
      row("rig.axial.*.twist", "deg", ZERO, 180.0, null, "Opt-in: the roll limit");
      key("rig.axial.*.drive", BindingSchema.Kind.OBJECT, "Opt-in: turn drive gains per medium");
      num("rig.axial.*.drive.ground", "x", ZERO, null, null, "On the ground");
      num("rig.axial.*.drive.air", "x", ZERO, null, null, "In the air");
      num("rig.axial.*.drive.water", "x", ZERO, null, null, "In water");
      add(
         "rig.axial.*.air",
         BindingSchema.Kind.PAIR,
         BindingSchema.Ref.NONE,
         null,
         ZERO,
         null,
         null,
         List.of(),
         "Opt-in: airflow drag in flight: [along, across]"
      );
      key("rig.axial.*.lift", BindingSchema.Kind.OBJECT, "A head-led neck's lift over a block ahead");
      num("rig.axial.*.lift.share", null, ZERO, ONE, "0.75", "Share of the lift");
      num("rig.axial.*.lift.max", "deg", ZERO, 180.0, "90", "The largest lift");
      num("rig.axial.*.lift.lead_ticks", "ticks", ZERO, null, "8", "Ticks ahead it looks");
      num("rig.axial.*.lift.clear", "blocks", ZERO, null, "0.1", "Clearance over the block");
      num("rig.axial.*.lift.rise", null, ZERO, ONE, "0.75", "Rise rate");
      num("rig.axial.*.lift.fall", null, ZERO, ONE, "0.3", "Fall rate");
      num("rig.axial.*.lift.ease", "ticks", ZERO, null, "5", "Ease");
      key("rig.axial.*.groups", BindingSchema.Kind.LIST, "Turn drive groups (in rig.axial.drives)");
      key("rig.axial.*.groups[]", BindingSchema.Kind.OBJECT, "One drive group");
      bool("rig.axial.*.groups[].lead", "false", "The group leads a turn; else it lags");
      key("rig.axial.*.groups[].bones", BindingSchema.Kind.LIST, "The group's bones");
      ref("rig.axial.*.groups[].bones[]", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "A bone");
      add("rig.axial.*.groups[].strength", BindingSchema.Kind.PAIR, BindingSchema.Ref.NONE, null, ZERO, null, null, List.of(), "Drive strength, base to tip");
      add("rig.axial.*.groups[].decay", BindingSchema.Kind.PAIR, BindingSchema.Ref.NONE, null, ZERO, ONE, null, List.of(), "Drive decay, base to tip");
      add(
         "rig.axial.*.groups[].max_bend",
         BindingSchema.Kind.PAIR,
         BindingSchema.Ref.NONE,
         "deg",
         ZERO,
         null,
         null,
         List.of(),
         "Largest drive bend, base to tip"
      );
      key("rig.axial.*.groups[].rows", BindingSchema.Kind.MAP, "Per bone: [strength, decay, max_bend]");
      add("rig.axial.*.groups[].rows.*", BindingSchema.Kind.VEC3, BindingSchema.Ref.NONE, null, null, null, null, List.of(), "[strength, decay, max_bend]");
      key("rig.axial.look", BindingSchema.Kind.OBJECT, "How the gaze is shared over the neck and head");
      row("rig.axial.look.distribution", null, ZERO, ONE, null, "Each neck joint's share of the gaze");
      num("rig.axial.look.head_reach", "x", ZERO, null, "1", "The head's reach");
      key("rig.axial.head", BindingSchema.Kind.OBJECT, "The head's counter-roll and spring");
      key("rig.axial.head.counter_roll", BindingSchema.Kind.OBJECT, "Counter-roll per medium");
      num("rig.axial.head.counter_roll.ground", null, ZERO, ONE, "1", "On the ground");
      num("rig.axial.head.counter_roll.air", null, ZERO, ONE, "0", "In the air");
      num("rig.axial.head.counter_roll.water", null, ZERO, ONE, "0", "In water");
      row("rig.axial.head.bounce", null, ZERO, null, null, "The head's spring in the world, [frequency, damping]; absent is none");
      num("rig.axial.head.reach", "deg", ZERO, 180.0, "25", "How far off the target the head may be");
      key("rig.axial.drives", BindingSchema.Kind.OBJECT, "The turn drives");
      key("rig.axial.spine", BindingSchema.Kind.OBJECT, "The trunk as a branch, when it writes stiffness, bend or cone");
      key("rig.wings", BindingSchema.Kind.OBJECT, "The wings, in a binding without a drive");
      ref("rig.wings.dive_layer", BindingSchema.Kind.STRING, BindingSchema.Ref.LAYER, "The layer whose weight is the dive");
      key("rig.drive", BindingSchema.Kind.OBJECT, "The drive: the movement clips by medium, blended on continuous weights, the base the layers play over");
      key("rig.drive.*", BindingSchema.Kind.OBJECT, "One medium: ground, air, water");
      key("rig.drive.*.when", BindingSchema.Kind.EXPR, "The medium's gate, 0 to 1: its transport");
      num("rig.drive.*.rise", "ticks", ZERO, null, "5", "Ticks a weight takes to rise from 0 to 1");
      num("rig.drive.*.fall", "ticks", ZERO, null, "8", "Ticks a weight takes to fall from 1 to 0");
      num(
         "rig.drive.*.smooth",
         "ticks",
         ZERO,
         null,
         "0",
         "A lag on every weight under its rise and fall: a signal that steps once a tick does not step the pose"
      );
      key(
         "rig.drive.*.curve",
         BindingSchema.Kind.STRING,
         "s: every weight of the medium eases on an S, leaving and reaching its share at no speed (no corner when a clip blends in); else the rise and fall caps and the lag"
      );
      key("rig.drive.*.*.curve", BindingSchema.Kind.STRING, "The list's curve, over the medium's");
      key("rig.drive.*.*.clips.*.curve", BindingSchema.Kind.STRING, "This clip's curve, over the list's");
      key("rig.drive.*.tempo", BindingSchema.Kind.EXPR, "A factor on the beat rate");
      key("rig.drive.*.beat", BindingSchema.Kind.MAP, "The beating clips: each one's rate, degrees a second, on the shared beat");
      num("rig.drive.*.beat.*", "deg/s", ZERO, null, null, "The clip's beat rate");
      key("rig.drive.*.*", BindingSchema.Kind.OBJECT, "One list, laid over the lists before it by its share");
      key("rig.drive.*.*.when", BindingSchema.Kind.EXPR, "The list's gate over its clips, 0 to 1; a silent entry keeps its own rule");
      num("rig.drive.*.*.rise", "ticks", ZERO, null, null, "The list's rise, over the medium's");
      num("rig.drive.*.*.fall", "ticks", ZERO, null, null, "The list's fall, over the medium's");
      num("rig.drive.*.*.smooth", "ticks", ZERO, null, null, "The list's lag, over the medium's");
      key("rig.drive.*.*.clips", BindingSchema.Kind.MAP, "The list's clips, in cascade order: each takes its share of what is left");
      key("rig.drive.*.*.clips.*", BindingSchema.Kind.OBJECT, "One clip's rule");
      key("rig.drive.*.*.clips.*.when", BindingSchema.Kind.EXPR, "The clip's target share, 0 to 1");
      ref("rig.drive.*.*.clips.*.play", BindingSchema.Kind.STRING, BindingSchema.Ref.CLIP, "The clip played, when it is not the key");
      key("rig.drive.*.*.clips.*.pool", BindingSchema.Kind.LIST, "Clips one is drawn from each time the entry wakes");
      ref("rig.drive.*.*.clips.*.pool[]", BindingSchema.Kind.STRING, BindingSchema.Ref.CLIP, "A clip of the pool");
      bool("rig.drive.*.*.clips.*.silent", "false", "Plays no clip: the entry only holds a share and speaks for the legs");
      bool("rig.drive.*.*.clips.*.optional", "false", "The clip may be absent from the body's art");
      num("rig.drive.*.*.clips.*.speed", "blocks/tick", ZERO, null, null, "The clip walks: one playback at this speed over the ground");
      num("rig.drive.*.*.clips.*.max", "x", ZERO, null, null, "The most of its own rate a walking clip plays at");
      bool("rig.drive.*.*.clips.*.reverse", "false", "Played backward");
      bool("rig.drive.*.*.clips.*.hold", "false", "Holds its last frame once played through");
      bool("rig.drive.*.*.clips.*.steps", "false", "The standing feet may take paced steps while this entry holds");
      bool("rig.drive.*.*.clips.*.steps_moving", "false", "The steps run while the body moves");
      key("rig.drive.*.*.clips.*.gait", BindingSchema.Kind.STRING, "The named gait (steps.gaits) the feet take while this entry holds");
      bool("rig.drive.*.*.clips.*.clip_steps", "false", "A foot this clip puts down is a world point until the clip lifts it");
      key("rig.drive.*.*.clips.*.limbs_off", BindingSchema.Kind.LIST, "Limbs the clip has while this entry holds");
      key("rig.drive.*.*.clips.*.limbs_off[]", BindingSchema.Kind.STRING, "A limb");
      key("rig.drive.*.*.clips.*.on_enter", BindingSchema.Kind.STRING, "The event fired when the entry wakes");
      key("rig.drive.*.*.clips.*.before", BindingSchema.Kind.STRING, "The entry this one goes before in the cascade");
      num("rig.drive.*.*.clips.*.rise", "ticks", ZERO, null, null, "This clip's rise, over the list's");
      num("rig.drive.*.*.clips.*.fall", "ticks", ZERO, null, null, "This clip's fall, over the list's");
      num("rig.drive.*.*.clips.*.smooth", "ticks", ZERO, null, null, "This clip's lag, over the list's");
      key("rig.drive.*.*.clips.*.spells", BindingSchema.Kind.OBJECT, "The clip comes and goes: it plays its rule for a spell, then waits");
      key("rig.drive.*.*.clips.*.spells.on", BindingSchema.Kind.EXPR, "Ticks a spell lasts");
      key(
         "rig.drive.*.*.clips.*.spells.gap",
         BindingSchema.Kind.EXPR,
         "The mean ticks between spells, read every frame: a wait is half to one and a half of it, and drains faster as the gap shrinks"
      );
      key(
         "rig.drive.*.*.clips.*.spells.after",
         BindingSchema.Kind.STRING,
         "An entry of the same list: this one's spell starts as that one's run ends (its rule falls to 0 after it played)"
      );
      key("rig.size", BindingSchema.Kind.OBJECT, "Growth");
      num("rig.size.multiplier", "x", ZERO, 10.0, "1", "The body's scale");
      key("rig.eyes", BindingSchema.Kind.OBJECT, "The eyes");
      key("rig.eyes.pupils", BindingSchema.Kind.LIST, "The pupil bones");
      ref("rig.eyes.pupils[]", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "A pupil bone");
      num("rig.eyes.range", "deg", ZERO, 180.0, "30", "How far the eyes look");
      num("rig.eyes.travel", "px", ZERO, null, "1", "How far a pupil moves");
      add("rig.eyes.narrow", BindingSchema.Kind.PAIR, BindingSchema.Ref.NONE, "x", ZERO, null, null, List.of(), "Pupil scale narrowed: [width, length]");
      add("rig.eyes.wide", BindingSchema.Kind.PAIR, BindingSchema.Ref.NONE, "x", ZERO, null, null, List.of(), "Pupil scale wide: [width, length]");
      key("rig.vfx", BindingSchema.Kind.OBJECT, "Ambient effects");
      bool("rig.vfx.cold_breath", "true", "Breath puffs in the cold");
      bool("rig.vfx.flight_wake", "true", "A wake in flight");
      bool("rig.vfx.wing_trails", "true", "Wing tip trails");
      bool("rig.vfx.sleep_bubbles", "true", "Bubbles while asleep");
      bool("rig.vfx.swim_bubbles", "true", "Bubbles while swimming");
      bool("rig.vfx.run_dust", "true", "Dust while running");
      key("rig.bones", BindingSchema.Kind.OBJECT, "Bones the library's readers need");
      key("rig.bones.head", BindingSchema.Kind.LIST, "The head bones");
      ref("rig.bones.head[]", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "A head bone");
      key("rig.bones.nose", BindingSchema.Kind.LIST, "The nose bones");
      ref("rig.bones.nose[]", BindingSchema.Kind.STRING, BindingSchema.Ref.BONE, "A nose bone");
   }

   public record Entry(
      String path,
      BindingSchema.Kind kind,
      BindingSchema.Ref ref,
      String unit,
      Double min,
      Double max,
      String fallback,
      List<String> choices,
      String group,
      String text
   ) {
      public JsonObject toJson() {
         JsonObject o = new JsonObject();
         o.addProperty("path", this.path);
         o.addProperty("kind", this.kind.name().toLowerCase());
         if (this.ref != BindingSchema.Ref.NONE) {
            o.addProperty("ref", this.ref.name().toLowerCase());
         }

         if (this.unit != null) {
            o.addProperty("unit", this.unit);
         }

         if (this.min != null) {
            o.addProperty("min", this.min);
         }

         if (this.max != null) {
            o.addProperty("max", this.max);
         }

         if (this.fallback != null) {
            o.addProperty("default", this.fallback);
         }

         if (!this.choices.isEmpty()) {
            JsonArray a = new JsonArray();
            this.choices.forEach(a::add);
            o.add("choices", a);
         }

         if (this.group != null) {
            o.addProperty("group", this.group);
         }

         o.addProperty("text", this.text);
         return o;
      }
   }

   public static enum Kind {
      OBJECT,
      MAP,
      LIST,
      NUMBER,
      INT,
      BOOL,
      STRING,
      ENUM,
      EXPR,
      ROW,
      VEC3,
      PAIR,
      CONDITION,
      RAW;
   }

   public static enum Ref {
      NONE,
      BONE,
      CLIP,
      LAYER,
      STATE,
      SIGNAL,
      EASING,
      EVENT,
      SOUND,
      PARTICLE,
      BONE_GROUP,
      PASS,
      LIMB,
      PRESET,
      TEMPLATE,
      CHAIN;
   }
}
