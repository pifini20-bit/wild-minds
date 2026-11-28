package com.wildminds.liveengine.anim.core.model.source;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.ClipReader;
import com.wildminds.liveengine.anim.core.clip.ClipSource;
import com.wildminds.liveengine.anim.core.molang.Molang;
import com.wildminds.liveengine.anim.core.molang.Node;
import com.wildminds.liveengine.anim.core.rig.CubeUv;

public final class SourceJson {
   private SourceJson() {
   }

   public static JsonObject rig(RigSource rig) {
      JsonObject out = new JsonObject();
      out.addProperty("id", rig.id());
      if (rig.base() != null) {
         out.addProperty("base", rig.base());
      }

      JsonArray bones = new JsonArray();

      for (RigSource.BoneSource b : rig.bones()) {
         JsonObject o = new JsonObject();
         o.addProperty("name", b.name());
         if (b.parent() != null) {
            o.addProperty("parent", b.parent());
         }

         o.add("pivot", doubles(b.pivot()));
         o.add("rotation", doubles(b.rotation()));
         if (b.handle()) {
            o.addProperty("handle", true);
         }

         bones.add(o);
      }

      out.add("bones", bones);
      JsonArray removed = new JsonArray();

      for (RigSource.Removal r : rig.removed()) {
         JsonObject ox = new JsonObject();
         ox.addProperty("bone", r.bone());
         ox.addProperty("collapse", r.collapse());
         removed.add(ox);
      }

      out.add("removed", removed);
      JsonArray helpers = new JsonArray();

      for (RigSource.HelperSource h : rig.helpers()) {
         JsonObject ox = new JsonObject();
         ox.addProperty("bone", h.bone());
         ox.addProperty("kind", h.kind());
         ox.addProperty("factor", h.factor());
         helpers.add(ox);
      }

      out.add("helpers", helpers);
      JsonArray sockets = new JsonArray();

      for (RigSource.SocketSource s : rig.sockets()) {
         JsonObject ox = new JsonObject();
         ox.addProperty("name", s.name());
         ox.addProperty("bone", s.bone());
         ox.add("position", doubles(s.position()));
         ox.add("rotation", doubles(s.rotation()));
         sockets.add(ox);
      }

      out.add("sockets", sockets);
      JsonArray clips = new JsonArray();

      for (ClipSource c : rig.clips()) {
         clips.add(clip(c));
      }

      out.add("clips", clips);
      return out;
   }

   public static RigSource rig(JsonObject json) {
      List<RigSource.BoneSource> bones = new ArrayList<>();

      for (JsonElement e : array(json, "bones")) {
         JsonObject o = e.getAsJsonObject();
         bones.add(
            new RigSource.BoneSource(
               o.get("name").getAsString(), text(o, "parent"), doubles(o, "pivot"), doubles(o, "rotation"), o.has("handle") && o.get("handle").getAsBoolean()
            )
         );
      }

      List<RigSource.Removal> removed = new ArrayList<>();

      for (JsonElement e : array(json, "removed")) {
         JsonObject o = e.getAsJsonObject();
         removed.add(new RigSource.Removal(o.get("bone").getAsString(), o.has("collapse") && o.get("collapse").getAsBoolean()));
      }

      List<RigSource.HelperSource> helpers = new ArrayList<>();

      for (JsonElement e : array(json, "helpers")) {
         JsonObject o = e.getAsJsonObject();
         helpers.add(
            new RigSource.HelperSource(
               o.get("bone").getAsString(), o.has("kind") ? o.get("kind").getAsInt() : 0, o.has("factor") ? o.get("factor").getAsFloat() : 0.5F
            )
         );
      }

      List<RigSource.SocketSource> sockets = new ArrayList<>();

      for (JsonElement e : array(json, "sockets")) {
         JsonObject o = e.getAsJsonObject();
         sockets.add(new RigSource.SocketSource(o.get("name").getAsString(), o.get("bone").getAsString(), doubles(o, "position"), doubles(o, "rotation")));
      }

      List<ClipSource> clips = new ArrayList<>();

      for (JsonElement e : array(json, "clips")) {
         clips.add(clip(e.getAsJsonObject()));
      }

      if (json.has("bedrockAnimations") && json.get("bedrockAnimations").isJsonObject()) {
         clips.addAll(ClipReader.sources(json.getAsJsonObject("bedrockAnimations")).clips());
      }

      return new RigSource(json.get("id").getAsString(), text(json, "base"), bones, removed, helpers, sockets, clips);
   }

   private static JsonObject clip(ClipSource c) {
      JsonObject o = new JsonObject();
      o.addProperty("name", c.name());
      if (!Double.isNaN(c.length())) {
         o.addProperty("length", c.length());
      }

      o.addProperty("loop", c.loop().name());
      JsonArray sounds = new JsonArray();

      for (Clip.Sound s : c.sounds()) {
         JsonObject so = new JsonObject();
         so.addProperty("tick", s.tick());
         so.addProperty("effect", s.effect());
         sounds.add(so);
      }

      o.add("sounds", sounds);
      JsonArray tracks = new JsonArray();

      for (ClipSource.TrackSource t : c.tracks()) {
         JsonObject to = new JsonObject();
         to.addProperty("bone", t.bone());
         to.add("rotation", keys(t.rotation()));
         to.add("position", keys(t.position()));
         to.add("scale", keys(t.scale()));
         tracks.add(to);
      }

      o.add("tracks", tracks);
      return o;
   }

   private static ClipSource clip(JsonObject o) {
      List<Clip.Sound> sounds = new ArrayList<>();

      for (JsonElement e : array(o, "sounds")) {
         JsonObject so = e.getAsJsonObject();
         sounds.add(new Clip.Sound(so.get("tick").getAsDouble(), so.get("effect").getAsString()));
      }

      List<ClipSource.TrackSource> tracks = new ArrayList<>();

      for (JsonElement e : array(o, "tracks")) {
         JsonObject to = e.getAsJsonObject();
         tracks.add(
            new ClipSource.TrackSource(to.get("bone").getAsString(), keys(array(to, "rotation")), keys(array(to, "position")), keys(array(to, "scale")))
         );
      }

      return new ClipSource(
         o.get("name").getAsString(),
         o.has("length") ? o.get("length").getAsDouble() : Double.NaN,
         o.has("loop") ? Clip.Loop.valueOf(o.get("loop").getAsString()) : Clip.Loop.PLAY_ONCE,
         tracks,
         sounds
      );
   }

   private static JsonArray keys(List<ClipSource.Key> keys) {
      JsonArray out = new JsonArray();

      for (ClipSource.Key k : keys) {
         JsonObject o = new JsonObject();
         o.addProperty("time", k.time());
         JsonArray v = new JsonArray();
         v.add(value(k.x()));
         v.add(value(k.y()));
         v.add(value(k.z()));
         o.add("value", v);
         if (k.easing() != null) {
            o.addProperty("easing", k.easing());
         }

         if (k.args().length > 0) {
            o.add("args", doubles(k.args()));
         }

         out.add(o);
      }

      return out;
   }

   private static List<ClipSource.Key> keys(JsonArray array) {
      List<ClipSource.Key> out = new ArrayList<>();

      for (JsonElement e : array) {
         JsonObject o = e.getAsJsonObject();
         JsonArray v = o.getAsJsonArray("value");
         out.add(
            new ClipSource.Key(
               o.get("time").getAsDouble(),
               value(v.get(0)),
               value(v.get(1)),
               value(v.get(2)),
               text(o, "easing"),
               o.has("args") ? doubles(o, "args") : new double[0]
            )
         );
      }

      return out;
   }

   private static JsonElement value(Node node) {
      return node instanceof Node.Num num ? new JsonPrimitive(num.value()) : new JsonPrimitive(Node.print(node));
   }

   private static Node value(JsonElement e) {
      return (Node)(e.getAsJsonPrimitive().isNumber() ? new Node.Num(e.getAsDouble()) : Molang.parseNode(e.getAsString()));
   }

   public static JsonObject model(ModelSource model) {
      JsonObject out = new JsonObject();
      out.addProperty("id", model.id());
      out.addProperty("rig", model.rig());
      out.addProperty("textureWidth", model.textureWidth());
      out.addProperty("textureHeight", model.textureHeight());
      JsonArray cubes = new JsonArray();

      for (ModelSource.CubeSource c : model.cubes()) {
         JsonObject o = new JsonObject();
         o.addProperty("bone", c.bone());
         o.add("origin", doubles(c.origin()));
         o.add("size", doubles(c.size()));
         o.add("pivot", doubles(c.pivot()));
         o.add("rotation", doubles(c.rotation()));
         o.addProperty("inflate", c.inflate());
         if (c.mirror()) {
            o.addProperty("mirror", true);
         }

         o.add("uv", uv(c.uv()));
         o.addProperty("material", c.material());
         if (c.subdivision() > 1) {
            o.addProperty("subdivision", c.subdivision());
         }

         if (c.corners() != null) {
            JsonArray corners = new JsonArray();

            for (ModelSource.CornerSource k : c.corners()) {
               if (k == null) {
                  corners.add(JsonNull.INSTANCE);
               } else {
                  JsonObject ko = new JsonObject();
                  if (k.offset() != null) {
                     ko.add("offset", doubles(k.offset()));
                  }

                  if (k.follow() != null) {
                     ko.addProperty("follow", k.follow().bone());
                     if (k.follow().helper() != -1) {
                        ko.addProperty("helper", k.follow().helper());
                     }
                  }

                  corners.add(ko);
               }
            }

            o.add("corners", corners);
         }

         cubes.add(o);
      }

      out.add("cubes", cubes);
      JsonArray membranes = new JsonArray();

      for (ModelSource.MembraneSource m : model.membranes()) {
         JsonObject ox = new JsonObject();
         JsonArray corners = new JsonArray();

         for (String c : m.corners()) {
            corners.add(c);
         }

         ox.add("corners", corners);
         if (m.offsets() != null) {
            JsonArray offsets = new JsonArray();

            for (double[] off : m.offsets()) {
               offsets.add((JsonElement)(off == null ? JsonNull.INSTANCE : doubles(off)));
            }

            ox.add("offsets", offsets);
         }

         ox.add("top", quad(m.uvTop()));
         ox.add("bottom", quad(m.uvBottom()));
         JsonArray dorsal = new JsonArray();

         for (float f : m.dorsal()) {
            dorsal.add(f);
         }

         ox.add("dorsal", dorsal);
         ox.addProperty("dorsalAnchor", m.dorsalAnchor());
         ox.addProperty("restRatio", m.restRatio());
         if (m.foldRef() != null) {
            JsonArray fold = new JsonArray();

            for (String f : m.foldRef()) {
               fold.add(f);
            }

            ox.add("foldRef", fold);
         }

         ox.addProperty("creasePeak", m.creasePeak());
         ox.addProperty("uStart", m.uStart());
         ox.addProperty("uEnd", m.uEnd());
         if (m.edgeExtension()) {
            ox.addProperty("edgeExtension", true);
         }

         ox.addProperty("material", m.material());
         membranes.add(ox);
      }

      out.add("membranes", membranes);
      JsonArray materials = new JsonArray();

      for (ModelSource.MaterialSource m : model.materials()) {
         JsonObject ox = new JsonObject();
         ox.addProperty("kind", m.kind());
         ox.addProperty("texture", m.textureSlot());
         ox.addProperty("tint", m.tintSlot());
         materials.add(ox);
      }

      out.add("materials", materials);
      return out;
   }

   public static ModelSource model(JsonObject json) {
      List<ModelSource.CubeSource> cubes = new ArrayList<>();

      for (JsonElement e : array(json, "cubes")) {
         JsonObject o = e.getAsJsonObject();
         ModelSource.CornerSource[] corners = null;
         if (o.has("corners")) {
            JsonArray a = o.getAsJsonArray("corners");
            corners = new ModelSource.CornerSource[8];

            for (int k = 0; k < 8 && k < a.size(); k++) {
               if (!a.get(k).isJsonNull()) {
                  JsonObject ko = a.get(k).getAsJsonObject();
                  ModelSource.Follow follow = ko.has("follow")
                     ? new ModelSource.Follow(ko.get("follow").getAsString(), ko.has("helper") ? ko.get("helper").getAsInt() : -1)
                     : null;
                  corners[k] = new ModelSource.CornerSource(ko.has("offset") ? doubles(ko, "offset") : null, follow);
               }
            }
         }

         cubes.add(
            new ModelSource.CubeSource(
               o.get("bone").getAsString(),
               doubles(o, "origin"),
               doubles(o, "size"),
               doubles(o, "pivot"),
               doubles(o, "rotation"),
               o.has("inflate") ? o.get("inflate").getAsDouble() : 0.0,
               o.has("mirror") && o.get("mirror").getAsBoolean(),
               uv(o.getAsJsonObject("uv")),
               o.has("material") ? o.get("material").getAsInt() : 0,
               corners,
               o.has("subdivision") ? o.get("subdivision").getAsInt() : 1
            )
         );
      }

      List<ModelSource.MembraneSource> membranes = new ArrayList<>();

      for (JsonElement e : array(json, "membranes")) {
         JsonObject o = e.getAsJsonObject();
         JsonArray c = o.getAsJsonArray("corners");
         String[] corners = new String[c.size()];

         for (int kx = 0; kx < corners.length; kx++) {
            corners[kx] = c.get(kx).getAsString();
         }

         double[][] offsets = null;
         if (o.has("offsets")) {
            JsonArray a = o.getAsJsonArray("offsets");
            offsets = new double[a.size()][];

            for (int kx = 0; kx < offsets.length; kx++) {
               offsets[kx] = a.get(kx).isJsonNull() ? null : doubles(a.get(kx).getAsJsonArray());
            }
         }

         JsonArray d = o.getAsJsonArray("dorsal");
         String[] fold = null;
         if (o.has("foldRef")) {
            JsonArray f = o.getAsJsonArray("foldRef");
            fold = new String[f.size()];

            for (int kx = 0; kx < fold.length; kx++) {
               fold[kx] = f.get(kx).getAsString();
            }
         }

         membranes.add(
            new ModelSource.MembraneSource(
               corners,
               offsets,
               quad(o.getAsJsonArray("top")),
               quad(o.getAsJsonArray("bottom")),
               new float[]{d.get(0).getAsFloat(), d.get(1).getAsFloat(), d.get(2).getAsFloat()},
               text(o, "dorsalAnchor"),
               o.has("restRatio") ? o.get("restRatio").getAsFloat() : 1.0F,
               fold,
               o.has("creasePeak") ? o.get("creasePeak").getAsInt() : 0,
               o.has("uStart") ? o.get("uStart").getAsFloat() : 0.0F,
               o.has("uEnd") ? o.get("uEnd").getAsFloat() : 1.0F,
               o.has("edgeExtension") && o.get("edgeExtension").getAsBoolean(),
               o.has("material") ? o.get("material").getAsInt() : 0
            )
         );
      }

      List<ModelSource.MaterialSource> materials = new ArrayList<>();

      for (JsonElement e : array(json, "materials")) {
         JsonObject o = e.getAsJsonObject();
         materials.add(
            new ModelSource.MaterialSource(
               o.get("kind").getAsInt(), o.has("texture") ? o.get("texture").getAsInt() : 0, o.has("tint") ? o.get("tint").getAsInt() : 0
            )
         );
      }

      return new ModelSource(
         json.get("id").getAsString(),
         json.get("rig").getAsString(),
         json.get("textureWidth").getAsInt(),
         json.get("textureHeight").getAsInt(),
         cubes,
         membranes,
         materials
      );
   }

   private static JsonObject uv(CubeUv uv) {
      JsonObject o = new JsonObject();
      if (uv.box()) {
         o.add("box", doubles(new double[]{uv.u(), uv.v()}));
         return o;
      } else {
         JsonArray faces = new JsonArray();

         for (CubeUv.Face f : uv.faces()) {
            if (f == null) {
               faces.add(JsonNull.INSTANCE);
            } else {
               JsonObject fo = new JsonObject();
               if (!f.drawn()) {
                  fo.addProperty("drawn", false);
               }

               fo.add("uv", doubles(new double[]{f.u(), f.v()}));
               fo.add("size", doubles(new double[]{f.width(), f.height()}));
               if (f.rotation() != 0) {
                  fo.addProperty("rotation", f.rotation());
               }

               faces.add(fo);
            }
         }

         o.add("faces", faces);
         return o;
      }
   }

   private static CubeUv uv(JsonObject o) {
      if (o != null && !o.has("box")) {
         JsonArray a = o.getAsJsonArray("faces");
         CubeUv.Face[] faces = new CubeUv.Face[6];

         for (int f = 0; f < 6 && f < a.size(); f++) {
            if (!a.get(f).isJsonNull()) {
               JsonObject fo = a.get(f).getAsJsonObject();
               double[] at = doubles(fo, "uv");
               double[] size = doubles(fo, "size");
               faces[f] = new CubeUv.Face(
                  !fo.has("drawn") || fo.get("drawn").getAsBoolean(), at[0], at[1], size[0], size[1], fo.has("rotation") ? fo.get("rotation").getAsInt() : 0
               );
            }
         }

         return CubeUv.perFace(faces);
      } else {
         double[] at = o == null ? new double[2] : doubles(o, "box");
         return CubeUv.box(at[0], at[1]);
      }
   }

   private static JsonArray quad(float[][] quad) {
      JsonArray out = new JsonArray();

      for (float[] corner : quad) {
         JsonArray c = new JsonArray();
         c.add(corner[0]);
         c.add(corner[1]);
         out.add(c);
      }

      return out;
   }

   private static float[][] quad(JsonArray a) {
      float[][] out = new float[4][2];

      for (int k = 0; k < 4; k++) {
         out[k][0] = a.get(k).getAsJsonArray().get(0).getAsFloat();
         out[k][1] = a.get(k).getAsJsonArray().get(1).getAsFloat();
      }

      return out;
   }

   private static JsonArray doubles(double[] values) {
      JsonArray out = new JsonArray();

      for (double v : values) {
         out.add(v);
      }

      return out;
   }

   private static double[] doubles(JsonObject o, String key) {
      return o.has(key) ? doubles(o.getAsJsonArray(key)) : new double[3];
   }

   private static double[] doubles(JsonArray a) {
      double[] out = new double[a.size()];

      for (int i = 0; i < out.length; i++) {
         out[i] = a.get(i).getAsDouble();
      }

      return out;
   }

   private static JsonArray array(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonArray() ? o.getAsJsonArray(key) : new JsonArray();
   }

   private static String text(JsonObject o, String key) {
      return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : null;
   }
}
