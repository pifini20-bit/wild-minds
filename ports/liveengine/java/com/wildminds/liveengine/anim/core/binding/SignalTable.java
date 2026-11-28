package com.wildminds.liveengine.anim.core.binding;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SignalTable {
   public static final List<String> TRANSPORT = List.of("GROUNDED", "AIRBORNE", "AQUATIC", "CLIMBING");
   public static final List<String> ATTACK = List.of("NONE", "CHARGE_START", "CHARGE_LOOP", "FIRING_PROJ", "WINDUP", "BREATHING", "BITING");
   public static final List<String> GRIP = List.of("NONE", "REACHING", "HOLDING");
   public static final List<String> STANCE = List.of("NONE", "SOFT_REPEL", "POSTURE", "ADVANCE", "RETREAT");
   public static final List<String> TURN = List.of("NONE", "LEFT", "RIGHT");
   public static final List<String> ACTIVITY = List.of(
      "NONE",
      "beg",
      "bring",
      "buck",
      "command",
      "enmity",
      "explore",
      "forage",
      "friend",
      "loaf",
      "noise",
      "pack",
      "perch",
      "pilfer",
      "play",
      "prey",
      "rest",
      "rival",
      "space",
      "spar",
      "stuck",
      "threat",
      "wander",
      "warn",
      "rescue"
   );
   public static final List<String> POSES = List.of(
      "sprinting",
      "stalking",
      "alert",
      "eating",
      "sleeping",
      "posturing",
      "startled",
      "inviting",
      "bucking",
      "gliding",
      "wall_hit",
      "loafing",
      "perched",
      "playful",
      "fleeing"
   );
   private static final List<SignalTable.Signal> SIGNALS = new ArrayList<>();

   private SignalTable() {
   }

   public static List<SignalTable.Signal> signals() {
      return Collections.unmodifiableList(SIGNALS);
   }

   public static SignalTable.Signal find(String name) {
      for (SignalTable.Signal s : SIGNALS) {
         if (s.name.equals(name)) {
            return s;
         }
      }

      return null;
   }

   private static void choice(String name, List<String> choices, String text) {
      SIGNALS.add(new SignalTable.Signal(name, SignalTable.Kind.ENUM, choices, null, text));
   }

   private static void bool(String name, String text) {
      SIGNALS.add(new SignalTable.Signal(name, SignalTable.Kind.BOOL, List.of(), null, text));
   }

   private static void scalar(String name, String unit, String text) {
      SIGNALS.add(new SignalTable.Signal(name, SignalTable.Kind.SCALAR, List.of(), unit, text));
   }

   static {
      choice("transport", TRANSPORT, "Where the body is: on the ground, in the air, in water, on a face");
      bool("is_sitting", "Sitting");
      bool("is_incapacitated", "Crippled: down and still");
      bool("is_charging_takeoff", "Crouched for a takeoff");
      bool("is_fin_split", "The fins are split");
      bool("is_hovering", "Hovering");
      bool("is_climbing", "Climbing in the air");
      choice("attack", ATTACK, "The attack under way");
      choice("grip", GRIP, "What the grip is doing");
      bool("isLowHealth", "Low on health");
      bool("isMeleeSwinging", "A melee swing is under way");
      bool("isMeleeFallback", "The melee cycle is past its first attack");
      bool("isSprinting", "Sprinting");
      bool("isStationary", "Standing still");
      bool("isBraking", "Braking in the air");
      bool("isBoosting", "Boosting in the air");
      bool("isAccelerating", "Speeding up in the air");
      bool("isDiveBreaking", "Pulling out of a dive");
      bool("isAbilityActive", "The secondary ability is open");
      bool("is_dodge_rolling", "A dodge's roll is on its way round");

      for (String pose : POSES) {
         bool("fauna_" + pose, "The " + pose.replace('_', ' ') + " pose");
      }

      bool("isMoving", "Moving over the ground");
      scalar("horiz_speed", "blocks/tick", "Speed over the ground");
      scalar("heading_off", "deg", "How far the travel is off the facing");
      bool("is_steered", "A rider steers");
      bool("steps_reverse", "A steered body walks backward");
      scalar("vert_speed", "blocks/tick", "Vertical speed");
      scalar("world_vel_y", "blocks/tick", "Vertical speed in the world");
      scalar("total_speed", "blocks/tick", "Speed in all directions");
      scalar("normalized_y", null, "The vertical share of the motion, -1 to 1");
      scalar("local_vel_x", "blocks/tick", "Speed sideways in the body's frame");
      scalar("local_vel_y", "blocks/tick", "Speed up in the body's frame");
      scalar("local_vel_z", "blocks/tick", "Speed forward in the body's frame");
      scalar("gait_phase", null, "The gait's phase, 0 to 1");
      scalar("pitch", "deg", "The flight pitch");
      scalar("roll", "deg", "The flight roll");
      scalar("roll_abs", "deg", "The flight roll, unsigned");
      scalar("food_level", null, "Hunger");
      scalar("wariness", null, "Wariness, 0 to 1");
      bool("isBegging", "Begging");
      bool("isEating", "Eating");
      choice("activity", ACTIVITY, "The drive holding the body");
      choice("stance", STANCE, "The outward stance toward anything in sight");
      bool("isRefusing", "Refusing, a short pulse");

      for (String trait : List.of("aggression", "bravery", "dominance", "energy", "nervousness", "sympathy")) {
         scalar("temper_" + trait, null, "The " + trait + " trait, 0 to 1");
      }

      scalar("yaw_rate", "deg/tick", "The turn rate on the spot");
      choice("turn_dir", TURN, "The turn's direction on the spot");
      bool("on_ground", "On the ground");
      bool("in_water", "In water");
      bool("is_in_air", "In the air");
      scalar("fall_distance", "blocks", "How far it has fallen");
      scalar("health_frac", null, "Health, 0 to 1");
      scalar("throttle", null, "The flight throttle, 0 to 2: above 1 is overdrive");
      scalar("wind_gust", "blocks/s", "How much the air's push on a flying body changed from its one-second mean");
      scalar("wind_cross", "blocks/s", "The air's push across a flying body, either way");
      scalar("pitch_rate", "deg/tick", "The pitch rate in the body's own frame: a pull, level or banked; a roll alone is 0");
      scalar("wind", null, "The wind's strength at the body, 0 in still air, above 1 in a storm");
      scalar("look_yaw", "deg", "The look's yaw off the body");
      scalar("look_pitch", "deg", "The look's pitch");
      bool("has_look_target", "Something to look at");
   }

   public static enum Kind {
      ENUM,
      BOOL,
      SCALAR;
   }

   public record Signal(String name, SignalTable.Kind kind, List<String> choices, String unit, String text) {
      public JsonObject toJson() {
         JsonObject o = new JsonObject();
         o.addProperty("name", this.name);
         o.addProperty("kind", this.kind.name().toLowerCase());
         if (!this.choices.isEmpty()) {
            JsonArray a = new JsonArray();
            this.choices.forEach(a::add);
            o.add("choices", a);
         }

         if (this.unit != null) {
            o.addProperty("unit", this.unit);
         }

         o.addProperty("text", this.text);
         return o;
      }
   }
}
