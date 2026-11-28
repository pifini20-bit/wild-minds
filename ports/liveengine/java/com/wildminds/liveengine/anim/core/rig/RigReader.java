package com.wildminds.liveengine.anim.core.rig;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

public final class RigReader {
   static final String[] FACES = new String[]{"west", "east", "north", "south", "up", "down"};
   private static final float[][] NORMALS = new float[][]{
      {-1.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 0.0F}, {0.0F, 0.0F, -1.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, 1.0F, 0.0F}, {0.0F, -1.0F, 0.0F}
   };
   private static final int[] WEST = new int[]{6, 2, 0, 4};
   private static final int[] EAST = new int[]{3, 7, 5, 1};
   private static final int[] NORTH = new int[]{2, 3, 1, 0};
   private static final int[] SOUTH = new int[]{7, 6, 4, 5};
   private static final int[] UP = new int[]{6, 7, 3, 2};
   private static final int[] DOWN = new int[]{0, 1, 5, 4};

   private RigReader() {
   }

   public static Rig read(Reader reader) {
      return read(JsonParser.parseReader(reader).getAsJsonObject());
   }

   public static Rig read(JsonObject file) {
      JsonArray geometries = file.has("minecraft:geometry") && file.get("minecraft:geometry").isJsonArray() ? file.getAsJsonArray("minecraft:geometry") : null;
      if (geometries != null && !geometries.isEmpty()) {
         JsonObject geometry = geometries.get(0).getAsJsonObject();
         JsonObject description = object(geometry, "description");
         String identifier = description == null ? "" : string(description, "identifier", "");
         int textureWidth = description == null ? 0 : (int)number(description, "texture_width", 0.0);
         int textureHeight = description == null ? 0 : (int)number(description, "texture_height", 0.0);
         List<String> problems = new ArrayList<>();
         Map<String, JsonObject> written = new LinkedHashMap<>();
         if (geometry.has("bones") && geometry.get("bones").isJsonArray()) {
            for (JsonElement e : geometry.getAsJsonArray("bones")) {
               JsonObject bone = e.getAsJsonObject();
               String name = string(bone, "name", "");
               if (written.containsKey(name)) {
                  problems.add("bone " + name + " is named twice; the first is kept");
               } else {
                  written.put(name, bone);
               }
            }
         }

         Map<String, List<String>> children = new HashMap<>();
         List<String> roots = new ArrayList<>();

         for (Entry<String, JsonObject> entry : written.entrySet()) {
            String parent = string(entry.getValue(), "parent", "");
            if (parent.isBlank()) {
               roots.add(entry.getKey());
            } else if (!written.containsKey(parent)) {
               problems.add("bone " + entry.getKey() + " names a missing parent " + parent + "; it is a root");
               roots.add(entry.getKey());
            } else {
               children.computeIfAbsent(parent, p -> new ArrayList<>()).add(entry.getKey());
            }
         }

         List<String> order = new ArrayList<>();
         List<Integer> parents = new ArrayList<>();

         for (String root : roots) {
            walk(root, -1, children, order, parents);
         }

         Set<String> reached = new HashSet<>(order);

         for (String name : written.keySet()) {
            if (!reached.contains(name)) {
               problems.add("bone " + name + " hangs in a loop of parents; it is left out");
            }
         }

         Map<String, Integer> index = new HashMap<>();

         for (int i = 0; i < order.size(); i++) {
            index.put(order.get(i), i);
         }

         List<RigBone> bones = new ArrayList<>(order.size());

         for (int i = 0; i < order.size(); i++) {
            String namex = order.get(i);
            JsonObject bone = written.get(namex);
            double[] pivot = triple(bone, "pivot");
            double[] rotation = triple(bone, "rotation");
            Double inflate = bone.has("inflate") ? bone.get("inflate").getAsDouble() : null;
            List<RigCube> cubes = new ArrayList<>();
            if (bone.has("cubes") && bone.get("cubes").isJsonArray()) {
               for (JsonElement c : bone.getAsJsonArray("cubes")) {
                  cubes.add(cube(c.getAsJsonObject(), inflate, textureWidth, textureHeight));
               }
            }

            List<String> kids = children.getOrDefault(namex, List.of());
            int[] kidIndices = kids.stream().mapToInt(index::get).toArray();
            boolean helper = namex.endsWith("_rot") && cubes.isEmpty() && kids.size() == 1 && kids.get(0).equals(namex.substring(0, namex.length() - 4));
            bones.add(
               new RigBone(
                  i,
                  namex,
                  parents.get(i),
                  (float)(-pivot[0]),
                  (float)pivot[1],
                  (float)pivot[2],
                  (float)Math.toRadians(-rotation[0]),
                  (float)Math.toRadians(-rotation[1]),
                  (float)Math.toRadians(rotation[2]),
                  List.copyOf(cubes),
                  kidIndices,
                  helper
               )
            );
         }

         return Rig.of(identifier, textureWidth, textureHeight, bones, problems);
      } else {
         throw new IllegalArgumentException("not a geo file: no minecraft:geometry");
      }
   }

   private static void walk(String name, int parent, Map<String, List<String>> children, List<String> order, List<Integer> parents) {
      int self = order.size();
      order.add(name);
      parents.add(parent);

      for (String child : children.getOrDefault(name, List.of())) {
         walk(child, self, children, order, parents);
      }
   }

   private static RigCube cube(JsonObject cube, Double boneInflate, int textureWidth, int textureHeight) {
      double inflate = cube.has("inflate") ? cube.get("inflate").getAsDouble() / 16.0 : (boneInflate == null ? 0.0 : boneInflate / 16.0);
      boolean mirror = cube.has("mirror") && cube.get("mirror").getAsBoolean();
      JsonElement uv = cube.has("uv") ? cube.get("uv") : null;
      return bake(
         triple(cube, "origin"),
         triple(cube, "size"),
         triple(cube, "pivot"),
         triple(cube, "rotation"),
         inflate,
         mirror,
         uv(uv),
         uv == null ? null : uv.deepCopy(),
         textureWidth,
         textureHeight
      );
   }

   public static CubeUv uv(JsonElement uv) {
      if (uv != null && uv.isJsonObject()) {
         CubeUv.Face[] faces = new CubeUv.Face[6];

         for (int f = 0; f < 6; f++) {
            JsonElement face = uv.getAsJsonObject().get(FACES[f]);
            if (face != null && !face.isJsonNull()) {
               if (!face.isJsonObject()) {
                  faces[f] = new CubeUv.Face(false, 0.0, 0.0, 0.0, 0.0, 0);
               } else {
                  JsonObject faceUv = face.getAsJsonObject();
                  double[] at = pair(faceUv, "uv");
                  double[] span = pair(faceUv, "uv_size");
                  int degrees = faceUv.has("uv_rotation") ? faceUv.get("uv_rotation").getAsInt() : 0;
                  faces[f] = new CubeUv.Face(true, at[0], at[1], span[0], span[1], degrees);
               }
            }
         }

         return CubeUv.perFace(faces);
      } else {
         double u0 = 0.0;
         double v0 = 0.0;
         if (uv != null && uv.isJsonArray() && uv.getAsJsonArray().size() >= 2) {
            u0 = uv.getAsJsonArray().get(0).getAsDouble();
            v0 = uv.getAsJsonArray().get(1).getAsDouble();
         }

         return CubeUv.box(u0, v0);
      }
   }

   public static RigCube bake(
      double[] origin,
      double[] size,
      double[] pivot,
      double[] rotation,
      double inflate,
      boolean mirror,
      CubeUv uv,
      JsonElement raw,
      int textureWidth,
      int textureHeight
   ) {
      double x = -(origin[0] + size[0]) / 16.0;
      double y = origin[1] / 16.0;
      double z = origin[2] / 16.0;
      return new RigCube(
         (float)x,
         (float)y,
         (float)z,
         (float)size[0],
         (float)size[1],
         (float)size[2],
         (float)(-pivot[0]),
         (float)pivot[1],
         (float)pivot[2],
         (float)Math.toRadians(-rotation[0]),
         (float)Math.toRadians(-rotation[1]),
         (float)Math.toRadians(rotation[2]),
         (float)inflate,
         mirror,
         raw,
         corners(x, y, z, size[0] * 0.0625, size[1] * 0.0625, size[2] * 0.0625, inflate, mirror, uv),
         quads(x, y, z, size, inflate, mirror, uv, textureWidth, textureHeight)
      );
   }

   private static RigQuad[] quads(double x, double y, double z, double[] size, double inflate, boolean mirror, CubeUv uv, int textureWidth, int textureHeight) {
      boolean box = uv.box();
      double sx = size[0] * 0.0625;
      double sy = size[1] * 0.0625;
      double sz = size[2] * 0.0625;
      RigQuad[] quads = new RigQuad[6];

      for (int f = 0; f < 6; f++) {
         int rotation = 0;
         float u;
         float v;
         float uSize;
         float vSize;
         if (box) {
            double u0 = uv.u();
            double v0 = uv.v();
            double bx = Math.floor(size[0]);
            double by = Math.floor(size[1]);
            double bz = Math.floor(size[2]);

            double[] at = switch (f) {
               case 0 -> new double[]{u0 + bz + bx, v0 + bz, bz, by};
               case 1 -> new double[]{u0, v0 + bz, bz, by};
               case 2 -> new double[]{u0 + bz, v0 + bz, bx, by};
               case 3 -> new double[]{u0 + bz + bx + bz, v0 + bz, bx, by};
               case 4 -> new double[]{u0 + bz, v0, bx, bz};
               default -> new double[]{u0 + bz + bx, v0 + bz, bx, -bz};
            };
            u = (float)at[0];
            v = (float)at[1];
            uSize = (float)at[2];
            vSize = (float)at[3];
         } else {
            CubeUv.Face face = uv.faces()[f];
            if (face == null || !face.drawn()) {
               continue;
            }

            u = (float)face.u();
            v = (float)face.v();
            uSize = (float)face.width();
            vSize = (float)face.height();
            rotation = Math.floorMod(face.rotation(), 360) / 90;
         }

         int[] corners = faceCorners(f, mirror, box);
         float[] positions = new float[12];

         for (int i = 0; i < 4; i++) {
            int corner = corners[i];
            positions[i * 3] = (float)((corner & 1) != 0 ? x + sx + inflate : x - inflate);
            positions[i * 3 + 1] = (float)((corner & 2) != 0 ? y + sy + inflate : y - inflate);
            positions[i * 3 + 2] = (float)((corner & 4) != 0 ? z + sz + inflate : z - inflate);
         }

         if (!degenerate(positions)) {
            float uWidth = (u + uSize) / textureWidth;
            float vHeight = (v + vSize) / textureHeight;
            u /= textureWidth;
            v /= textureHeight;
            float nx = NORMALS[f][0];
            if (!mirror) {
               float swap = uWidth;
               uWidth = u;
               u = swap;
            } else {
               nx = -nx;
            }
            float[] uvs = switch (rotation) {
               case 1 -> new float[]{uWidth, v, uWidth, vHeight, u, vHeight, u, v};
               case 2 -> new float[]{uWidth, vHeight, u, vHeight, u, v, uWidth, v};
               case 3 -> new float[]{u, vHeight, u, v, uWidth, v, uWidth, vHeight};
               default -> new float[]{u, v, uWidth, v, uWidth, vHeight, u, vHeight};
            };
            quads[f] = new RigQuad(positions, uvs, nx, NORMALS[f][1], NORMALS[f][2]);
         }
      }

      return quads;
   }

   private static boolean degenerate(float[] p) {
      float d1x = p[6] - p[0];
      float d1y = p[7] - p[1];
      float d1z = p[8] - p[2];
      float d2x = p[9] - p[3];
      float d2y = p[10] - p[4];
      float d2z = p[11] - p[5];
      float cx = d1y * d2z - d1z * d2y;
      float cy = d1z * d2x - d1x * d2z;
      float cz = d1x * d2y - d1y * d2x;
      return cx * cx + cy * cy + cz * cz < 1.0E-20F;
   }

   private static double[] pair(JsonObject json, String key) {
      double[] out = new double[2];
      if (json.has(key) && json.get(key).isJsonArray()) {
         JsonArray a = json.getAsJsonArray(key);

         for (int i = 0; i < 2 && i < a.size(); i++) {
            out[i] = a.get(i).getAsDouble();
         }
      }

      return out;
   }

   private static float[] corners(double x, double y, double z, double sx, double sy, double sz, double inflate, boolean mirror, CubeUv uv) {
      boolean box = uv.box();
      List<int[]> faces = new ArrayList<>();

      for (int f = 0; f < 6; f++) {
         if (box || uv.faces()[f] != null) {
            faces.add(faceCorners(f, mirror, box));
         }
      }

      float[] out = new float[faces.size() * 12];
      int at = 0;

      for (int[] face : faces) {
         for (int corner : face) {
            out[at++] = (float)((corner & 1) != 0 ? x + sx + inflate : x - inflate);
            out[at++] = (float)((corner & 2) != 0 ? y + sy + inflate : y - inflate);
            out[at++] = (float)((corner & 4) != 0 ? z + sz + inflate : z - inflate);
         }
      }

      return out;
   }

   public static int[] faceCorners(int face, boolean mirror, boolean boxUv) {
      return switch (face) {
         case 0 -> mirror ? EAST : WEST;
         case 1 -> mirror ? WEST : EAST;
         case 2 -> NORTH;
         case 3 -> SOUTH;
         case 4 -> mirror && !boxUv ? DOWN : UP;
         default -> mirror && !boxUv ? UP : DOWN;
      };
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

   private static JsonObject object(JsonObject json, String key) {
      return json.has(key) && json.get(key).isJsonObject() ? json.getAsJsonObject(key) : null;
   }

   private static String string(JsonObject json, String key, String fallback) {
      return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : fallback;
   }

   private static double number(JsonObject json, String key, double fallback) {
      return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsDouble() : fallback;
   }
}
