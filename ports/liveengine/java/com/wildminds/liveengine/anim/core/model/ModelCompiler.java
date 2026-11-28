package com.wildminds.liveengine.anim.core.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import com.wildminds.liveengine.anim.core.model.codec.ModelTables;
import com.wildminds.liveengine.anim.core.model.codec.SplitMix;
import com.wildminds.liveengine.anim.core.model.membrane.MembranePanel;
import com.wildminds.liveengine.anim.core.model.membrane.MembraneSeams;
import com.wildminds.liveengine.anim.core.model.source.ModelSource;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;
import com.wildminds.liveengine.anim.core.rig.RigCube;
import com.wildminds.liveengine.anim.core.rig.RigCubes;
import com.wildminds.liveengine.anim.core.rig.RigHelper;
import com.wildminds.liveengine.anim.core.rig.RigQuad;
import com.wildminds.liveengine.anim.core.rig.RigReader;
import com.wildminds.liveengine.anim.core.rig.RigSocket;

final class ModelCompiler {
   private static final Quaternionf NO_TURN = new Quaternionf();
   private static final long MARK_SALT = 7881706628363153252L;

   private ModelCompiler() {
   }

   static ModelTables tables(ModelSource source, Rig rig, long seed, int mark, CompileReport report) {
      int width = source.textureWidth();
      int height = source.textureHeight();
      if (width <= 0 || height <= 0) {
         report.error("the model has no texture size");
      }

      List<ModelCompiler.Work> cubes = new ArrayList<>();
      Map<Integer, List<RigCube>> baked = new HashMap<>();

      for (int i = 0; i < source.cubes().size(); i++) {
         ModelSource.CubeSource c = source.cubes().get(i);
         int bone = rig.indexOf(c.bone());
         if (bone < 0) {
            report.error("cube " + i + " is on " + c.bone() + ", not a bone of the rig");
         } else {
            RigCube cube = RigReader.bake(c.origin(), c.size(), c.pivot(), c.rotation(), c.inflate(), c.mirror(), c.uv(), null, width, height);
            baked.computeIfAbsent(bone, b -> new ArrayList<>()).add(cube);
            ModelCompiler.Work w = cube(c, cube, bone, rig, i, report);
            if (w != null) {
               cubes.add(w);
            }
         }
      }

      List<Model.Profile> profiles = new ArrayList<>();
      membranes(source, rig, cubes, profiles, report);
      float[] extents = extents(rig, baked);

      for (int ix = 0; ix < cubes.size(); ix++) {
         cubes.get(ix).order = SplitMix.next(seed, ix);
      }

      cubes.sort((a, b) -> {
         if (a.range != b.range) {
            return Integer.compare(a.range, b.range);
         } else {
            return a.size != b.size ? Float.compare(b.size, a.size) : Long.compare(a.order, b.order);
         }
      });
      float[] pivots = ModelTables.followPivots(rig);
      Map<List<Integer>, Integer> welded = new HashMap<>();
      List<int[]> corners = new ArrayList<>();
      int[] cubeCorner = new int[cubes.size() * 8];

      for (int c = 0; c < cubes.size(); c++) {
         ModelCompiler.Work w = cubes.get(c);

         for (int k = 0; k < 8; k++) {
            int f = w.follow[k];
            int qx = ModelTables.corner(w.points[k * 3] - pivots[f * 3]);
            int qy = ModelTables.corner(w.points[k * 3 + 1] - pivots[f * 3 + 1]);
            int qz = ModelTables.corner(w.points[k * 3 + 2] - pivots[f * 3 + 2]);
            List<Integer> key = List.of(f, qx, qy, qz);
            Integer at = welded.get(key);
            if (at == null) {
               at = corners.size();
               welded.put(key, at);
               corners.add(new int[]{f, qx, qy, qz});
            }

            cubeCorner[c * 8 + k] = at;
         }
      }

      markCorners(corners, seed, mark);
      int n = corners.size();
      int[] follow = new int[n];
      int[] offset = new int[n * 3];
      float[] bounds = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

      for (int ix = 0; ix < n; ix++) {
         int[] c = corners.get(ix);
         follow[ix] = c[0];

         for (int a = 0; a < 3; a++) {
            offset[ix * 3 + a] = c[1 + a];
            float p = ModelTables.corner(pivots[c[0] * 3 + a], c[1 + a]);
            bounds[a] = Math.min(bounds[a], p);
            bounds[3 + a] = Math.max(bounds[3 + a], p);
         }
      }

      if (n == 0) {
         Arrays.fill(bounds, 0.0F);
      }

      int count = cubes.size();
      byte[] flags = new byte[count];
      byte[] mask = new byte[count];
      byte[] material = new byte[count];
      byte[] range = new byte[count];
      byte[] subdivision = new byte[count];
      int[] uv = new int[count * 48];
      short[] normal = new short[count * 18];
      int[] perRange = new int[4];
      Model.Profile[] sortedProfiles = new Model.Profile[profiles.size()];

      for (int c = 0; c < count; c++) {
         ModelCompiler.Work w = cubes.get(c);
         flags[c] = (byte)w.flags;
         mask[c] = (byte)w.mask;
         material[c] = (byte)w.material;
         range[c] = (byte)w.range;
         subdivision[c] = (byte)w.subdivision;

         for (int ix = 0; ix < 48; ix++) {
            uv[c * 48 + ix] = ModelTables.uv(w.uv[ix]);
         }

         for (int ix = 0; ix < 18; ix++) {
            normal[c * 18 + ix] = ModelTables.normal(w.normal[ix]);
         }

         perRange[w.range]++;
         if (w.profile >= 0) {
            Model.Profile p = profiles.get(w.profile);
            sortedProfiles[w.profile] = new Model.Profile(
               c,
               p.anchor(),
               p.dorsalX(),
               p.dorsalY(),
               p.dorsalZ(),
               p.creasePeak(),
               p.uStart(),
               p.uEnd(),
               p.pinU0(),
               p.pinU1(),
               p.peakScale(),
               p.foldRef(),
               p.restRatio(),
               p.edgeExtension(),
               p.phase()
            );
         }
      }

      List<Model.Material> materials = new ArrayList<>();

      for (ModelSource.MaterialSource m : source.materials()) {
         materials.add(new Model.Material(m.kind(), m.textureSlot(), m.tintSlot()));
      }

      if (materials.isEmpty()) {
         materials.add(new Model.Material(0, 0, 0));
      }

      for (int c = 0; c < count; c++) {
         if (material[c] >= materials.size()) {
            report.error("a cube draws with material " + material[c] + " of " + materials.size());
         }
      }

      report.count("cubes", count);
      report.count("rigid", perRange[0]);
      report.count("stretched", perRange[1]);
      report.count("subdivided", perRange[2]);
      report.count("membranes", perRange[3]);
      report.count("corners", n);
      return new ModelTables(
         source.id(),
         rig.hash(),
         mark,
         rig.size(),
         width,
         height,
         bounds,
         extents,
         follow,
         offset,
         cubeCorner,
         flags,
         mask,
         uv,
         normal,
         material,
         range,
         subdivision,
         sortedProfiles,
         materials.toArray(new Model.Material[0])
      );
   }

   private static ModelCompiler.Work cube(ModelSource.CubeSource c, RigCube cube, int bone, Rig rig, int index, CompileReport report) {
      ModelCompiler.Work w = new ModelCompiler.Work();
      w.material = c.material();
      w.subdivision = Math.max(1, c.subdivision());
      boolean box = c.uv().box();
      w.flags = (c.mirror() ? 1 : 0) | (box ? 2 : 0) | (cube.sizeX() == 0.0F ? 4 : 0) | (cube.sizeY() == 0.0F ? 8 : 0) | (cube.sizeZ() == 0.0F ? 16 : 0);
      double x = -(c.origin()[0] + c.size()[0]) / 16.0;
      double y = c.origin()[1] / 16.0;
      double z = c.origin()[2] / 16.0;
      double sx = c.size()[0] * 0.0625;
      double sy = c.size()[1] * 0.0625;
      double sz = c.size()[2] * 0.0625;
      double inflate = c.inflate();
      Matrix4f turn = RigCubes.turn(cube);
      boolean moved = false;
      Vector3f p = new Vector3f();

      for (int k = 0; k < 8; k++) {
         p.set(
            (float)((k & 1) != 0 ? x + sx + inflate : x - inflate),
            (float)((k & 2) != 0 ? y + sy + inflate : y - inflate),
            (float)((k & 4) != 0 ? z + sz + inflate : z - inflate)
         );
         w.follow[k] = bone;
         ModelSource.CornerSource authored = c.corners() == null ? null : c.corners()[k ^ 1];
         if (authored != null) {
            if (authored.offset() != null) {
               double[] o = authored.offset();
               if (o[0] != 0.0 || o[1] != 0.0 || o[2] != 0.0) {
                  moved = true;
               }

               p.add((float)(-o[0] / 16.0), (float)(o[1] / 16.0), (float)(o[2] / 16.0));
            }

            if (authored.follow() != null) {
               int f = follow(authored.follow(), rig, report, "cube " + index);
               if (f >= 0) {
                  w.follow[k] = f;
               }
            }
         }

         turn.transformPosition(p);
         w.points[k * 3] = p.x;
         w.points[k * 3 + 1] = p.y;
         w.points[k * 3 + 2] = p.z;
      }

      boolean stretched = false;

      for (int k = 0; k < 8; k++) {
         stretched |= w.follow[k] != bone;
      }

      w.range = w.subdivision > 1 ? 2 : (stretched ? 1 : 0);
      Matrix3f rot = new Matrix3f();
      if (cube.rotZ() != 0.0F) {
         rot.rotateZ(cube.rotZ());
      }

      if (cube.rotY() != 0.0F) {
         rot.rotateY(cube.rotY());
      }

      if (cube.rotX() != 0.0F) {
         rot.rotateX(cube.rotX());
      }

      RigQuad[] quads = cube.quads();

      for (int f = 0; f < 6; f++) {
         RigQuad quad = quads[f];
         if (quad != null) {
            w.mask |= 1 << f;

            for (int i = 0; i < 8; i++) {
               float value = quad.uvs()[i];
               w.uv[f * 8 + i] = value;
               if (value < -1.0E-4F || value > 1.0001F) {
                  report.warn("cube " + index + " on " + c.bone() + " reads its texture outside the image");
               }
            }

            Vector3f normal = rot.transform(new Vector3f(quad.normalX(), quad.normalY(), quad.normalZ()));
            if (moved) {
               Vector3f shaped = faceNormal(w, RigReader.faceCorners(f, c.mirror(), box));
               if (shaped.lengthSquared() < 1.0E-12F) {
                  report.warn("cube " + index + " on " + c.bone() + ": a moved face folds to a line");
               } else {
                  if (shaped.dot(normal) < 0.0F) {
                     report.warn("cube " + index + " on " + c.bone() + ": a face folds inside out at rest");
                  }

                  normal = shaped.normalize();
               }
            }

            w.normal[f * 3] = normal.x;
            w.normal[f * 3 + 1] = normal.y;
            w.normal[f * 3 + 2] = normal.z;
         }
      }

      if (w.mask == 0) {
         report.warn("cube " + index + " on " + c.bone() + " draws no face");
         return null;
      } else {
         float dx = 0.0F;
         float dy = 0.0F;
         float dz = 0.0F;

         for (int k = 1; k < 8; k++) {
            dx = Math.max(dx, Math.abs(w.points[k * 3] - w.points[0]));
            dy = Math.max(dy, Math.abs(w.points[k * 3 + 1] - w.points[1]));
            dz = Math.max(dz, Math.abs(w.points[k * 3 + 2] - w.points[2]));
         }

         w.size = Math.round((dx * dx + dy * dy + dz * dz) * 1000000.0F) / 1000000.0F;
         return w;
      }
   }

   private static Vector3f faceNormal(ModelCompiler.Work w, int[] slots) {
      Vector3f n = new Vector3f();

      for (int i = 0; i < 4; i++) {
         int a = slots[i] * 3;
         int b = slots[(i + 1) % 4] * 3;
         float ax = w.points[a];
         float ay = w.points[a + 1];
         float az = w.points[a + 2];
         float bx = w.points[b];
         float by = w.points[b + 1];
         float bz = w.points[b + 2];
         n.x += (ay - by) * (az + bz);
         n.y += (az - bz) * (ax + bx);
         n.z += (ax - bx) * (ay + by);
      }

      return n;
   }

   private static int follow(ModelSource.Follow follow, Rig rig, CompileReport report, String what) {
      int bone = rig.indexOf(follow.bone());
      int socket = bone < 0 ? rig.socketIndex(follow.bone()) : -1;
      if (socket >= 0 && follow.helper() == -1) {
         return rig.sockets().get(socket).bone();
      } else if (bone < 0) {
         report.error(what + " has a corner that follows " + follow.bone() + ", not a bone of the rig");
         return -1;
      } else if (follow.helper() == -1) {
         return bone;
      } else {
         for (int h = 0; h < rig.helpers().size(); h++) {
            RigHelper helper = rig.helpers().get(h);
            if (helper.bone() == bone && helper.kind() == follow.helper()) {
               return rig.size() + h;
            }
         }

         report.error(what + " has a corner that follows a helper " + follow.bone() + " does not have");
         return -1;
      }
   }

   private static void membranes(ModelSource source, Rig rig, List<ModelCompiler.Work> cubes, List<Model.Profile> profiles, CompileReport report) {
      List<ModelSource.MembraneSource> kept = new ArrayList<>();
      List<MembranePanel> panels = new ArrayList<>();

      for (ModelSource.MembraneSource m : source.membranes()) {
         boolean whole = m.corners().length == 4;

         for (String c : m.corners()) {
            whole &= point(rig, c) != null;
         }

         if (!whole) {
            report.error("a membrane on " + String.join(", ", m.corners()) + " names a bone the rig lacks");
         } else if (m.dorsalAnchor() != null && point(rig, m.dorsalAnchor()) != null) {
            kept.add(m);
            panels.add(
               new MembranePanel(
                  m.corners(), m.uvTop(), m.uvBottom(), m.dorsal(), m.restRatio(), m.foldRef(), false, m.dorsalAnchor(), m.creasePeak(), m.uStart(), m.uEnd()
               )
            );
         } else {
            report.error("the membrane on " + m.corners()[0] + " has no anchor");
         }
      }

      Map<String, Vector3fc> rest = new HashMap<>();

      for (RigBone bone : rig.bones()) {
         rest.put(bone.name(), new Vector3f(bone.pivotX() / 16.0F, bone.pivotY() / 16.0F, bone.pivotZ() / 16.0F));
      }

      for (RigSocket socket : rig.sockets()) {
         rest.putIfAbsent(socket.name(), new Vector3f(socket.positionX() / 16.0F, socket.positionY() / 16.0F, socket.positionZ() / 16.0F));
      }

      MembraneSeams.Pins pins = MembraneSeams.of(panels, rest::get);

      for (int i = 0; i < kept.size(); i++) {
         ModelSource.MembraneSource m = kept.get(i);
         ModelCompiler.Work w = new ModelCompiler.Work();
         w.range = 3;
         w.material = m.material();
         w.subdivision = 35;
         w.mask = 48;

         for (int k = 0; k < 4; k++) {
            ModelCompiler.Point at = point(rig, m.corners()[k]);
            double[] o = m.offsets() == null ? null : m.offsets()[k];
            float px = at.x() + (o == null ? 0.0F : (float)(-o[0] / 16.0));
            float py = at.y + (o == null ? 0.0F : (float)(o[1] / 16.0));
            float pz = at.z() + (o == null ? 0.0F : (float)(o[2] / 16.0));

            for (int slot : new int[]{k, k + 4}) {
               w.follow[slot] = at.bone;
               w.points[slot * 3] = px;
               w.points[slot * 3 + 1] = py;
               w.points[slot * 3 + 2] = pz;
            }

            w.uv[32 + k * 2] = m.uvTop()[k][0];
            w.uv[32 + k * 2 + 1] = m.uvTop()[k][1];
            w.uv[40 + k * 2] = m.uvBottom()[k][0];
            w.uv[40 + k * 2 + 1] = m.uvBottom()[k][1];
         }

         int[] fold = null;
         if (m.foldRef() != null) {
            fold = new int[3];

            for (int k = 0; k < 3; k++) {
               ModelCompiler.Point at = point(rig, m.foldRef()[k]);
               fold[k] = at == null ? -1 : at.ref;
               if (fold[k] < 0) {
                  report.warn("the membrane on " + m.corners()[0] + " measures its fold by " + m.foldRef()[k] + ", not a bone of the rig: it uses its corners");
                  fold = null;
                  break;
               }
            }
         }

         w.profile = profiles.size();
         boolean edge = m.edgeExtension();
         ModelCompiler.Point anchor = point(rig, m.dorsalAnchor());
         Vector3f dorsal = anchor.turn.transform(new Vector3f(m.dorsal()[0], m.dorsal()[1], m.dorsal()[2]));
         profiles.add(
            new Model.Profile(
               -1,
               anchor.bone,
               dorsal.x,
               dorsal.y,
               dorsal.z,
               m.creasePeak(),
               m.uStart(),
               m.uEnd(),
               pins.u0()[i],
               pins.u1()[i],
               pins.scale()[i],
               fold,
               m.restRatio(),
               edge,
               m.corners()[0].hashCode()
            )
         );
         cubes.add(w);
      }
   }

   private static ModelCompiler.Point point(Rig rig, String name) {
      if (name == null) {
         return null;
      } else {
         int bone = rig.indexOf(name);
         if (bone >= 0) {
            RigBone b = rig.bone(bone);
            return new ModelCompiler.Point(bone, bone, b.pivotX() / 16.0F, b.pivotY() / 16.0F, b.pivotZ() / 16.0F, NO_TURN);
         } else {
            int socket = rig.socketIndex(name);
            if (socket < 0) {
               return null;
            } else {
               RigSocket s = rig.sockets().get(socket);
               return new ModelCompiler.Point(
                  s.bone(),
                  rig.socketRef(socket),
                  s.positionX() / 16.0F,
                  s.positionY() / 16.0F,
                  s.positionZ() / 16.0F,
                  new Quaternionf(s.rotationX(), s.rotationY(), s.rotationZ(), s.rotationW())
               );
            }
         }
      }
   }

   private static float[] extents(Rig rig, Map<Integer, List<RigCube>> baked) {
      float[] out = new float[rig.size() * 9];
      Arrays.fill(out, Float.NaN);
      Vector3f min = new Vector3f();
      Vector3f max = new Vector3f();

      for (Entry<Integer, List<RigCube>> e : baked.entrySet()) {
         RigBone b = rig.bone(e.getKey());
         min.set(Float.MAX_VALUE);
         max.set(-Float.MAX_VALUE);

         for (RigCube cube : e.getValue()) {
            RigCubes.bounds(cube, min, max);
         }

         int at = e.getKey() * 9;
         out[at] = min.x;
         out[at + 1] = min.y;
         out[at + 2] = min.z;
         out[at + 3] = max.x;
         out[at + 4] = max.y;
         out[at + 5] = max.z;
         RigBone withCubes = new RigBone(
            b.index(), b.name(), b.parent(), b.pivotX(), b.pivotY(), b.pivotZ(), b.restX(), b.restY(), b.restZ(), e.getValue(), b.children(), b.helper()
         );
         Vector3f far = RigCubes.farEnd(withCubes);
         if (far != null) {
            out[at + 6] = far.x;
            out[at + 7] = far.y;
            out[at + 8] = far.z;
         }
      }

      return out;
   }

   private static void markCorners(List<int[]> corners, long seed, int mark) {
      int n = corners.size();
      int bits = Math.min(32, n);
      boolean[] used = new boolean[n];
      int bit = 0;

      for (int probe = 0; bit < bits; probe++) {
         int at = (int)Long.remainderUnsigned(SplitMix.next(seed ^ 7881706628363153252L, probe), n);
         if (!used[at]) {
            used[at] = true;
            int[] c = corners.get(at);
            c[1] = c[1] & -2 | mark >>> bit & 1;
            bit++;
         }
      }
   }

   static int readMark(Model model, Rig rig, long seed) {
      float[] pivots = ModelTables.followPivots(rig);
      int n = model.corners();
      int bits = Math.min(32, n);
      boolean[] used = new boolean[n];
      int mark = 0;
      int bit = 0;

      for (int probe = 0; bit < bits; probe++) {
         int at = (int)Long.remainderUnsigned(SplitMix.next(seed ^ 7881706628363153252L, probe), n);
         if (!used[at]) {
            used[at] = true;
            int q = ModelTables.corner(model.pointX(at) - pivots[model.follow(at) * 3]);
            mark |= (q & 1) << bit;
            bit++;
         }
      }

      return mark;
   }

   private record Point(int bone, int ref, float x, float y, float z, Quaternionf turn) {
   }

   private static final class Work {
      int range;
      float size;
      long order;
      final float[] points = new float[24];
      final int[] follow = new int[8];
      int mask;
      int flags;
      int material;
      int subdivision = 1;
      final float[] uv = new float[48];
      final float[] normal = new float[18];
      int profile = -1;
   }
}
