package com.wildminds.liveengine.anim.core.model.convert;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.clip.ClipReader;
import com.wildminds.liveengine.anim.core.clip.ClipSource;
import com.wildminds.liveengine.anim.core.model.membrane.MembranePanel;
import com.wildminds.liveengine.anim.core.model.source.ModelSource;
import com.wildminds.liveengine.anim.core.model.source.RigSource;
import com.wildminds.liveengine.anim.core.rig.CubeUv;
import com.wildminds.liveengine.anim.core.rig.RigCube;
import com.wildminds.liveengine.anim.core.rig.RigCubes;
import com.wildminds.liveengine.anim.core.rig.RigReader;

public final class BedrockConverter {
   public static final int BODY = 0;
   public static final int MEMBRANE = 1;

   private BedrockConverter() {
   }

   public static BedrockConverter.Converted convert(String id, JsonObject geoFile, JsonObject animations, JsonObject membranes, Map<String, JsonObject> worn) {
      List<String> problems = new ArrayList<>();
      BedrockConverter.Geo geo = geo(geoFile, id, problems);
      List<RigSource.BoneSource> bones = new ArrayList<>();
      Map<String, List<String>> children = children(geo);

      for (BedrockConverter.GeoBone b : geo.bones().values()) {
         List<String> kids = children.getOrDefault(b.name(), List.of());
         boolean handle = b.name().endsWith("_rot")
            && (b.cubes() == null || b.cubes().isEmpty())
            && kids.size() == 1
            && kids.get(0).equals(b.name().substring(0, b.name().length() - 4));
         bones.add(new RigSource.BoneSource(b.name(), b.parent(), b.pivot(), b.rotation(), handle));
      }

      List<ModelSource.CubeSource> cubes = new ArrayList<>();

      for (BedrockConverter.GeoBone b : geo.bones().values()) {
         cubes.addAll(cubes(b, 0, null));
      }

      List<ModelSource.MembraneSource> panels = new ArrayList<>();
      if (membranes != null) {
         for (MembranePanel p : MembranePanels.read(membranes)) {
            panels.add(
               new ModelSource.MembraneSource(
                  p.corner(),
                  null,
                  p.uvTop(),
                  p.uvBottom(),
                  p.localDorsal(),
                  p.dorsalAnchor(),
                  p.restRatio(),
                  p.foldRef(),
                  p.creasePeak(),
                  p.uStart(),
                  p.uEnd(),
                  MembranePanels.extendsEdge(p),
                  1
               )
            );
         }
      }

      Map<String, BedrockConverter.GeoBone> added = new LinkedHashMap<>();
      Map<String, ModelSource> wornModels = new LinkedHashMap<>();

      for (Entry<String, JsonObject> entry : worn.entrySet()) {
         BedrockConverter.Geo w = geo(entry.getValue(), entry.getKey(), problems);
         Map<String, List<String>> wornChildren = children(w);
         List<ModelSource.CubeSource> wornCubes = new ArrayList<>();

         for (BedrockConverter.GeoBone top : w.bones().values()) {
            if (top.parent() == null || !w.bones().containsKey(top.parent())) {
               if (!geo.bones().containsKey(top.name())) {
                  problems.add(entry.getKey() + ": " + top.name() + " hangs from no bone of " + id + "; left out");
               } else {
                  graft(geo, w, wornChildren, top, added, bones, wornCubes, entry.getKey(), problems);
               }
            }
         }

         wornModels.put(
            entry.getKey(),
            new ModelSource(
               entry.getKey(), id, w.textureWidth(), w.textureHeight(), List.copyOf(wornCubes), List.of(), List.of(new ModelSource.MaterialSource(2, 0, 0))
            )
         );
      }

      List<ClipSource> clips = List.of();
      if (animations != null) {
         ClipReader.SourceFile read = ClipReader.sources(animations);
         clips = read.clips();
         problems.addAll(read.problems());
      }

      RigSource rig = new RigSource(id, null, List.copyOf(bones), List.of(), List.of(), List.of(), clips);
      List<ModelSource.MaterialSource> materials = List.of(new ModelSource.MaterialSource(2, 0, 0), new ModelSource.MaterialSource(4, 0, 0));
      ModelSource model = new ModelSource(id, id, geo.textureWidth(), geo.textureHeight(), List.copyOf(cubes), List.copyOf(panels), materials);
      return new BedrockConverter.Converted(rig, model, wornModels, List.copyOf(problems));
   }

   private static void graft(
      BedrockConverter.Geo body,
      BedrockConverter.Geo worn,
      Map<String, List<String>> wornChildren,
      BedrockConverter.GeoBone shared,
      Map<String, BedrockConverter.GeoBone> added,
      List<RigSource.BoneSource> bones,
      List<ModelSource.CubeSource> cubes,
      String wornId,
      List<String> problems
   ) {
      cubes.addAll(cubes(shared, 0, null));

      for (String childName : wornChildren.getOrDefault(shared.name(), List.of())) {
         BedrockConverter.GeoBone child = worn.bones().get(childName);
         if (body.bones().containsKey(childName)) {
            graft(body, worn, wornChildren, child, added, bones, cubes, wornId, problems);
         } else {
            attach(worn, wornChildren, child, added, bones, cubes, wornId, problems);
         }
      }
   }

   private static void attach(
      BedrockConverter.Geo worn,
      Map<String, List<String>> wornChildren,
      BedrockConverter.GeoBone bone,
      Map<String, BedrockConverter.GeoBone> added,
      List<RigSource.BoneSource> bones,
      List<ModelSource.CubeSource> cubes,
      String wornId,
      List<String> problems
   ) {
      BedrockConverter.GeoBone present = added.get(bone.name());
      if (present == null) {
         added.put(bone.name(), bone);
         bones.add(new RigSource.BoneSource(bone.name(), bone.parent(), bone.pivot(), bone.rotation(), false));
         cubes.addAll(cubes(bone, 0, null));
      } else if (sameFrame(present, bone)) {
         cubes.addAll(cubes(bone, 0, null));
      } else {
         problems.add(wornId + ": " + bone.name() + " is already on the rig in another place; its cubes are refitted");
         cubes.addAll(cubes(bone, 0, refit(bone, present)));
      }

      for (String childName : wornChildren.getOrDefault(bone.name(), List.of())) {
         attach(worn, wornChildren, worn.bones().get(childName), added, bones, cubes, wornId, problems);
      }
   }

   private static boolean sameFrame(BedrockConverter.GeoBone a, BedrockConverter.GeoBone b) {
      return Arrays.equals(a.pivot(), b.pivot()) && Arrays.equals(a.rotation(), b.rotation());
   }

   private static Matrix4f refit(BedrockConverter.GeoBone from, BedrockConverter.GeoBone to) {
      return frame(to).invert().mul(frame(from));
   }

   private static Matrix4f frame(BedrockConverter.GeoBone bone) {
      float px = (float)(-bone.pivot()[0]) / 16.0F;
      float py = (float)bone.pivot()[1] / 16.0F;
      float pz = (float)bone.pivot()[2] / 16.0F;
      return new Matrix4f()
         .translate(px, py, pz)
         .rotateZYX((float)Math.toRadians(bone.rotation()[2]), (float)Math.toRadians(-bone.rotation()[1]), (float)Math.toRadians(-bone.rotation()[0]))
         .translate(-px, -py, -pz);
   }

   private static List<ModelSource.CubeSource> cubes(BedrockConverter.GeoBone bone, int material, Matrix4f refit) {
      List<ModelSource.CubeSource> out = new ArrayList<>();
      if (bone.cubes() == null) {
         return out;
      } else {
         for (JsonElement e : bone.cubes()) {
            JsonObject cube = e.getAsJsonObject();
            double inflate = cube.has("inflate") ? cube.get("inflate").getAsDouble() / 16.0 : (bone.inflate() == null ? 0.0 : bone.inflate() / 16.0);
            boolean mirror = cube.has("mirror") && cube.get("mirror").getAsBoolean();
            CubeUv uv = RigReader.uv(cube.has("uv") ? cube.get("uv") : null);
            double[] origin = triple(cube, "origin");
            double[] size = triple(cube, "size");
            double[] pivot = triple(cube, "pivot");
            double[] rotation = triple(cube, "rotation");
            ModelSource.CornerSource[] corners = refit == null ? null : refitCorners(origin, size, pivot, rotation, inflate, mirror, uv, refit);
            out.add(new ModelSource.CubeSource(bone.name(), origin, size, pivot, rotation, inflate, mirror, uv, material, corners, 1));
         }

         return out;
      }
   }

   private static ModelSource.CornerSource[] refitCorners(
      double[] origin, double[] size, double[] pivot, double[] rotation, double inflate, boolean mirror, CubeUv uv, Matrix4f refit
   ) {
      RigCube cube = RigReader.bake(origin, size, pivot, rotation, inflate, mirror, uv, null, 1, 1);
      Matrix4f turn = RigCubes.turn(cube);
      Matrix4f unturn = new Matrix4f(turn).invert();
      double x = -(origin[0] + size[0]) / 16.0;
      double y = origin[1] / 16.0;
      double z = origin[2] / 16.0;
      double sx = size[0] / 16.0;
      double sy = size[1] / 16.0;
      double sz = size[2] / 16.0;
      ModelSource.CornerSource[] out = new ModelSource.CornerSource[8];
      Vector3f p = new Vector3f();

      for (int k = 0; k < 8; k++) {
         float bx = (float)((k & 1) != 0 ? x + sx + inflate : x - inflate);
         float by = (float)((k & 2) != 0 ? y + sy + inflate : y - inflate);
         float bz = (float)((k & 4) != 0 ? z + sz + inflate : z - inflate);
         turn.transformPosition(p.set(bx, by, bz));
         refit.transformPosition(p);
         unturn.transformPosition(p);
         double[] offset = new double[]{-(p.x - bx) * 16.0, (p.y - by) * 16.0, (p.z - bz) * 16.0};
         out[k ^ 1] = new ModelSource.CornerSource(offset, null);
      }

      return out;
   }

   private static Map<String, List<String>> children(BedrockConverter.Geo geo) {
      Map<String, List<String>> out = new HashMap<>();

      for (BedrockConverter.GeoBone b : geo.bones().values()) {
         if (b.parent() != null && geo.bones().containsKey(b.parent())) {
            out.computeIfAbsent(b.parent(), p -> new ArrayList<>()).add(b.name());
         }
      }

      return out;
   }

   private static BedrockConverter.Geo geo(JsonObject file, String id, List<String> problems) {
      JsonArray geometries = file.has("minecraft:geometry") && file.get("minecraft:geometry").isJsonArray() ? file.getAsJsonArray("minecraft:geometry") : null;
      if (geometries != null && !geometries.isEmpty()) {
         JsonObject geometry = geometries.get(0).getAsJsonObject();
         JsonObject description = geometry.has("description") ? geometry.getAsJsonObject("description") : new JsonObject();
         int width = description.has("texture_width") ? description.get("texture_width").getAsInt() : 0;
         int height = description.has("texture_height") ? description.get("texture_height").getAsInt() : 0;
         Map<String, BedrockConverter.GeoBone> bones = new LinkedHashMap<>();
         if (geometry.has("bones")) {
            for (JsonElement e : geometry.getAsJsonArray("bones")) {
               JsonObject b = e.getAsJsonObject();
               String name = b.has("name") ? b.get("name").getAsString() : "";
               if (bones.containsKey(name)) {
                  problems.add(id + ": bone " + name + " is named twice; the first is kept");
               } else {
                  String parent = b.has("parent") && b.get("parent").isJsonPrimitive() ? b.get("parent").getAsString() : null;
                  if (parent != null && parent.isBlank()) {
                     parent = null;
                  }

                  Double inflate = b.has("inflate") ? b.get("inflate").getAsDouble() : null;
                  bones.put(
                     name,
                     new BedrockConverter.GeoBone(
                        name,
                        parent,
                        triple(b, "pivot"),
                        triple(b, "rotation"),
                        inflate,
                        b.has("cubes") && b.get("cubes").isJsonArray() ? b.getAsJsonArray("cubes") : null
                     )
                  );
               }
            }
         }

         return new BedrockConverter.Geo(width, height, bones);
      } else {
         throw new IllegalArgumentException(id + ": not a geo file");
      }
   }

   private static double[] triple(JsonObject json, String key) {
      double[] out = new double[3];
      if (json.has(key) && json.get(key).isJsonArray()) {
         JsonArray a = json.getAsJsonArray(key);

         for (int i = 0; i < 3 && i < a.size(); i++) {
            out[i] = a.get(i).getAsDouble();
         }
      }

      return out;
   }

   public record Converted(RigSource rig, ModelSource model, Map<String, ModelSource> worn, List<String> problems) {
   }

   private record Geo(int textureWidth, int textureHeight, Map<String, BedrockConverter.GeoBone> bones) {
   }

   private record GeoBone(String name, String parent, double[] pivot, double[] rotation, Double inflate, JsonArray cubes) {
   }
}
