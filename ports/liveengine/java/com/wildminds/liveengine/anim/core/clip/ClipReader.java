package com.wildminds.liveengine.anim.core.clip;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.wildminds.liveengine.anim.core.molang.Molang;
import com.wildminds.liveengine.anim.core.molang.Node;

public final class ClipReader {
   private ClipReader() {
   }

   public static ClipReader.ClipFile read(Reader reader) {
      return read(JsonParser.parseReader(reader).getAsJsonObject());
   }

   public static ClipReader.ClipFile read(JsonObject file) {
      ClipReader.SourceFile sources = sources(file);
      return build(sources.clips(), sources.problems());
   }

   public static ClipReader.ClipFile build(List<ClipSource> sources, List<String> problems) {
      Map<String, Clip> clips = new LinkedHashMap<>();
      List<String> all = new ArrayList<>(problems);

      for (ClipSource source : sources) {
         try {
            clips.put(source.name(), build(source));
         } catch (RuntimeException var7) {
            all.add("animation " + source.name() + " is unreadable: " + var7.getMessage());
         }
      }

      return new ClipReader.ClipFile(Map.copyOf(clips), List.copyOf(all));
   }

   public static ClipReader.SourceFile sources(JsonObject file) {
      List<ClipSource> clips = new ArrayList<>();
      List<String> problems = new ArrayList<>();
      JsonObject animations = file.has("animations") && file.get("animations").isJsonObject() ? file.getAsJsonObject("animations") : new JsonObject();

      for (Map.Entry<String, JsonElement> entry : animations.entrySet()) {
         if (!entry.getValue().isJsonObject()) {
            problems.add("animation " + entry.getKey() + " is not an object");
         } else {
            try {
               clips.add(source(entry.getKey(), entry.getValue().getAsJsonObject(), problems));
            } catch (RuntimeException var7) {
               problems.add("animation " + entry.getKey() + " is unreadable: " + var7.getMessage());
            }
         }
      }

      return new ClipReader.SourceFile(List.copyOf(clips), List.copyOf(problems));
   }

   private static ClipSource source(String name, JsonObject json, List<String> problems) {
      JsonObject bones = json.has("bones") && json.get("bones").isJsonObject() ? json.getAsJsonObject("bones") : new JsonObject();
      List<ClipSource.TrackSource> tracks = new ArrayList<>();

      for (Map.Entry<String, JsonElement> bone : bones.entrySet()) {
         JsonObject channels = bone.getValue().getAsJsonObject();
         tracks.add(
            new ClipSource.TrackSource(
               bone.getKey(),
               keys(keyframes(channels.get("rotation"), problems), problems),
               keys(keyframes(channels.get("position"), problems), problems),
               keys(keyframes(channels.get("scale"), problems), problems)
            )
         );
      }

      double length = json.has("animation_length") ? json.get("animation_length").getAsDouble() : Double.NaN;
      List<Clip.Sound> sounds = new ArrayList<>();
      if (json.has("sound_effects") && json.get("sound_effects").isJsonObject()) {
         for (Map.Entry<String, JsonElement> sound : json.getAsJsonObject("sound_effects").entrySet()) {
            JsonElement effect = sound.getValue().isJsonObject() ? sound.getValue().getAsJsonObject().get("effect") : null;
            sounds.add(new Clip.Sound(Double.parseDouble(sound.getKey()) * 20.0, effect == null ? "" : effect.getAsString()));
         }
      }

      return new ClipSource(name, length, loop(json.get("loop")), List.copyOf(tracks), List.copyOf(sounds));
   }

   public static Clip build(ClipSource source) {
      List<Track> tracks = new ArrayList<>();
      double longest = 0.0;

      for (ClipSource.TrackSource bone : source.tracks()) {
         Channel[] all = new Channel[9];
         stack(bone.rotation(), true, all, 0);
         stack(bone.position(), false, all, 3);
         stack(bone.scale(), false, all, 6);
         Track track = new Track(bone.bone(), all);
         tracks.add(track);
         longest = Math.max(longest, track.length());
      }

      double length = !Double.isNaN(source.length()) ? source.length() * 20.0 : (longest == 0.0 ? Double.MAX_VALUE : longest);
      return new Clip(source.name(), length, source.loop(), tracks.toArray(new Track[0]), source.sounds().toArray(new Clip.Sound[0]));
   }

   private static Clip.Loop loop(JsonElement json) {
      if (json != null && json.isJsonPrimitive()) {
         JsonPrimitive p = json.getAsJsonPrimitive();
         if (p.isBoolean()) {
            return p.getAsBoolean() ? Clip.Loop.LOOP : Clip.Loop.PLAY_ONCE;
         } else {
            String var2 = p.getAsString();

            return switch (var2) {
               case "true", "loop" -> Clip.Loop.LOOP;
               case "hold_on_last_frame" -> Clip.Loop.HOLD_ON_LAST_FRAME;
               default -> Clip.Loop.PLAY_ONCE;
            };
         }
      } else {
         return Clip.Loop.PLAY_ONCE;
      }
   }

   private static List<ClipReader.Entry> keyframes(JsonElement element, List<String> problems) {
      List<ClipReader.Entry> list = new ArrayList<>();
      if (element == null) {
         return list;
      } else {
         if (element instanceof JsonPrimitive primitive) {
            JsonArray array = new JsonArray(3);
            array.add(primitive);
            array.add(primitive);
            array.add(primitive);
            element = array;
         }

         if (!element.isJsonArray() && (!element.isJsonObject() || !element.getAsJsonObject().has("vector"))) {
            if (!element.isJsonObject()) {
               return list;
            } else {
               for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                  double time = timestamp(entry.getKey());
                  if (time == 0.0 && !list.isEmpty()) {
                     problems.add("a second keyframe at time 0 (" + entry.getKey() + ") is skipped");
                  } else if (entry.getValue() instanceof JsonObject frame && !frame.has("vector")) {
                     bedrock(time, frame, list);
                  } else {
                     list.add(new ClipReader.Entry(time, entry.getValue()));
                  }
               }

               return list;
            }
         } else {
            list.add(new ClipReader.Entry(0.0, element));
            return list;
         }
      }
   }

   private static void bedrock(double time, JsonObject frame, List<ClipReader.Entry> list) {
      boolean added = false;
      if (frame.has("pre")) {
         JsonElement pre = frame.get("pre");
         list.add(new ClipReader.Entry(time == 0.0 ? time : time - 0.001, pre.isJsonArray() ? pre : pre.getAsJsonObject().get("vector")));
         added = true;
      }

      if (frame.has("post")) {
         JsonElement post = frame.get("post");
         JsonElement values = post.isJsonArray() ? post : post.getAsJsonObject().get("vector");
         if (frame.has("lerp_mode")) {
            JsonObject eased = new JsonObject();
            eased.add("vector", values);
            eased.add("easing", frame.get("lerp_mode"));
            list.add(new ClipReader.Entry(time, eased));
         } else {
            list.add(new ClipReader.Entry(time, values));
         }
      } else if (!added) {
         throw new IllegalArgumentException("a keyframe with no pre or post: " + frame);
      }
   }

   private static double timestamp(String key) {
      try {
         return Double.parseDouble(key);
      } catch (NumberFormatException var2) {
         return 0.0;
      }
   }

   private static List<ClipSource.Key> keys(List<ClipReader.Entry> entries, List<String> problems) {
      List<ClipSource.Key> keys = new ArrayList<>(entries.size());

      for (ClipReader.Entry entry : entries) {
         JsonElement element = entry.value();
         JsonArray vector = element.isJsonArray() ? element.getAsJsonArray() : element.getAsJsonObject().getAsJsonArray("vector");
         JsonObject object = element.isJsonObject() ? element.getAsJsonObject() : null;
         Node x = value(vector.get(0), problems);
         Node y = value(vector.get(1), problems);
         Node z = value(vector.get(2), problems);
         String easing = object != null && object.has("easing") && object.get("easing").isJsonPrimitive() ? object.get("easing").getAsString() : null;
         double[] args = new double[0];
         if (object != null && object.has("easingArgs") && object.get("easingArgs").isJsonArray()) {
            JsonArray a = object.getAsJsonArray("easingArgs");
            args = new double[a.size()];

            for (int i = 0; i < args.length; i++) {
               args[i] = a.get(i).getAsDouble();
            }
         }

         keys.add(new ClipSource.Key(entry.time(), x, y, z, easing, args));
      }

      return List.copyOf(keys);
   }

   private static void stack(List<ClipSource.Key> keys, boolean rotation, Channel[] into, int at) {
      List<Keyframe> x = new ArrayList<>();
      List<Keyframe> y = new ArrayList<>();
      List<Keyframe> z = new ArrayList<>();
      Molang.Value px = null;
      Molang.Value py = null;
      Molang.Value pz = null;
      double previous = 0.0;
      boolean first = true;

      for (ClipSource.Key key : keys) {
         double delta = key.time() - (first ? 0.0 : previous);
         Molang.Value vx = value(key.x(), rotation, true);
         Molang.Value vy = value(key.y(), rotation, true);
         Molang.Value vz = value(key.z(), rotation, false);
         Easing easing = key.easing() != null ? Easing.namedOrLinear(key.easing()) : Easing.LINEAR;
         double[] args = key.args();
         x.add(new Keyframe(delta * 20.0, first ? vx : px, vx, easing, args));
         y.add(new Keyframe(delta * 20.0, first ? vy : py, vy, easing, args));
         z.add(new Keyframe(delta * 20.0, first ? vz : pz, vz, easing, args));
         px = vx;
         py = vy;
         pz = vz;
         previous = key.time();
         first = false;
      }

      into[at] = x.isEmpty() ? Channel.EMPTY : new Channel(x);
      into[at + 1] = y.isEmpty() ? Channel.EMPTY : new Channel(y);
      into[at + 2] = z.isEmpty() ? Channel.EMPTY : new Channel(z);
   }

   private static Node value(JsonElement json, List<String> problems) {
      if (json == null || !json.isJsonPrimitive()) {
         return new Node.Num(0.0);
      } else if (json.getAsJsonPrimitive().isNumber()) {
         return new Node.Num(json.getAsDouble());
      } else {
         try {
            return Molang.parseNode(json.getAsString());
         } catch (RuntimeException var3) {
            problems.add("expression '" + json.getAsString() + "' reads 0: " + var3.getMessage());
            return new Node.Num(0.0);
         }
      }
   }

   private static Molang.Value value(Node node, boolean rotation, boolean mirrored) {
      Molang.Value raw = Molang.compile(node);
      if (!rotation) {
         return raw;
      } else if (raw.constant()) {
         return Molang.constant(Math.toRadians(mirrored ? -raw.get() : raw.get()));
      } else {
         return mirrored ? () -> Math.toRadians(-raw.get()) : () -> Math.toRadians(raw.get());
      }
   }

   public record ClipFile(Map<String, Clip> clips, List<String> problems) {
      public Clip clip(String name) {
         return this.clips.get(name);
      }
   }

   private record Entry(double time, JsonElement value) {
   }

   public record SourceFile(List<ClipSource> clips, List<String> problems) {
   }
}
