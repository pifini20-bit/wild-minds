package com.wildminds.liveengine.anim.core.joint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.model.Helpers;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.ModelMath;
import com.wildminds.liveengine.anim.core.rig.Pose;
import com.wildminds.liveengine.anim.core.rig.PoseFk;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;

public final class JointMeasure {
   private static final double ALONG_X = Math.cos(Math.toRadians(25.0));
   private static final Map<Model, Map<List<List<Integer>>, Map<Integer, JointMeasure.Joint>>> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

   private JointMeasure() {
   }

   public static Map<Integer, JointMeasure.Joint> of(Rig rig, Model model, List<List<Integer>> chains) {
      return CACHE.computeIfAbsent(model, m -> Collections.synchronizedMap(new HashMap<>()))
         .computeIfAbsent(List.copyOf(chains), c -> Map.copyOf(measure(rig, model, (List<List<Integer>>)c)));
   }

   static Map<Integer, JointMeasure.Joint> measure(Rig rig, Model model, List<List<Integer>> chains) {
      Matrix4f[] rows = restRows(rig);
      Map<Integer, JointMeasure.Joint> out = new HashMap<>();

      for (List<Integer> chain : chains) {
         for (int j = 0; j < chain.size(); j++) {
            int b = chain.get(j);
            int parent = j > 0 ? chain.get(j - 1) : solidParent(rig, model, b);
            if (parent >= 0 && !out.containsKey(b)) {
               double[] pivot = pivot(rows[b], rig.bone(b));
               double[] along = null;
               if (j + 1 < chain.size()) {
                  along = sub(pivot(rows[chain.get(j + 1)], rig.bone(chain.get(j + 1))), pivot);
               } else if (model.hasCubes(b) && !Float.isNaN(model.extent(b, 6))) {
                  Vector3f far = rows[b].transformPosition(model.extent(b, 6), model.extent(b, 7), model.extent(b, 8), new Vector3f());
                  along = sub(new double[]{far.x, far.y, far.z}, pivot);
               }

               JointMeasure.Joint parentJoint = out.get(parent);
               double[][] frame = frame(along, parentJoint == null ? null : parentJoint.across());
               if (frame == null) {
                  out.put(
                     b,
                     new JointMeasure.Joint(
                        b,
                        parent,
                        new double[]{0.0, 1.0, 0.0},
                        new double[]{1.0, 0.0, 0.0},
                        new double[]{0.0, 0.0, 1.0},
                        Double.NaN,
                        Double.NaN,
                        Double.NaN,
                        Double.NaN,
                        false
                     )
                  );
               } else {
                  boolean welded = welded(rig, model, b, parent);
                  double[] cones = welded
                     ? new double[]{Double.NaN, Double.NaN, Double.NaN, Double.NaN}
                     : cones(corners(model, rows, b), corners(model, rows, parent), pivot, frame[0], frame[1], frame[2]);
                  out.put(b, new JointMeasure.Joint(b, parent, frame[0], frame[1], frame[2], cones[0], cones[1], cones[2], cones[3], welded));
               }
            }
         }
      }

      return out;
   }

   static double[][] frame(double[] along, double[] parentAcross) {
      if (along != null && !(dot(along, along) < 1.0E-12)) {
         double[] a = unit(along);
         double[] x = Math.abs(a[0]) > ALONG_X && parentAcross != null ? parentAcross : new double[]{1.0, 0.0, 0.0};
         double[] across = sub(x, scale(a, dot(x, a)));
         if (dot(across, across) < 1.0E-12) {
            across = sub(new double[]{0.0, 0.0, 1.0}, scale(a, a[2]));
         }

         across = unit(across);
         double[] lift = cross(a, across);
         if (lift[1] < 0.0) {
            lift = scale(lift, -1.0);
         }

         return new double[][]{a, across, unit(lift)};
      } else {
         return null;
      }
   }

   public static double[] cones(List<double[]> child, List<double[]> parent, double[] pivot, double[] along, double[] across, double[] lift) {
      double reachBack = 0.0;
      double reachForward = 0.0;

      for (double[] q : child) {
         reachBack = Math.max(reachBack, -dot(sub(q, pivot), along));
      }

      for (double[] q : parent) {
         reachForward = Math.max(reachForward, dot(sub(q, pivot), along));
      }

      double a = Math.max(reachBack, reachForward);
      List<double[]> side = reachBack >= reachForward ? child : parent;
      double[][] dirs = new double[][]{across, scale(across, -1.0), lift, scale(lift, -1.0)};
      double[] out = new double[4];

      for (int d = 0; d < 4; d++) {
         double h = 0.0;

         for (double[] q : side) {
            h = Math.max(h, -dot(sub(q, pivot), dirs[d]));
         }

         out[d] = a <= 1.0E-9 ? 0.0 : (h <= 1.0E-9 ? Math.PI / 2 : Math.atan2(a, h));
      }

      return out;
   }

   public static Matrix4f[] restRows(Rig rig) {
      Pose pose = new Pose(rig);
      Matrix4f[] bones = new Matrix4f[rig.size()];

      for (int i = 0; i < bones.length; i++) {
         bones[i] = new Matrix4f();
      }

      PoseFk.model(pose, bones);
      Matrix4f[] helpers = new Matrix4f[rig.helpers().size()];

      for (int i = 0; i < helpers.length; i++) {
         helpers[i] = new Matrix4f();
      }

      Helpers.compute(rig, pose, bones, helpers);
      Matrix4f[] all = new Matrix4f[bones.length + helpers.length];
      System.arraycopy(bones, 0, all, 0, bones.length);
      System.arraycopy(helpers, 0, all, bones.length, helpers.length);
      return all;
   }

   private static int solidParent(Rig rig, Model model, int bone) {
      int p = rig.bone(bone).parent();

      while (p >= 0 && rig.bone(p).helper() && !model.hasCubes(p)) {
         p = rig.bone(p).parent();
      }

      return p;
   }

   private static boolean welded(Rig rig, Model model, int bone, int parent) {
      for (int c = 0; c < model.cubes(); c++) {
         int owner = model.boneOf(c);
         if ((owner == bone || owner == parent) && model.range(c) != 3) {
            for (int k = 0; k < 8; k++) {
               int follow = model.follow(model.cubeCorner(c, k));
               if (follow != owner && (follow == bone || follow == parent)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static List<double[]> corners(Model model, Matrix4f[] rows, int bone) {
      List<double[]> out = new ArrayList<>();
      Vector3f at = new Vector3f();

      for (int c = 0; c < model.cubes(); c++) {
         if (model.boneOf(c) == bone && model.range(c) != 3) {
            for (int k = 0; k < 8; k++) {
               ModelMath.corner(model, model.cubeCorner(c, k), rows, at);
               out.add(new double[]{at.x(), at.y, at.z()});
            }
         }
      }

      return out;
   }

   private static double[] pivot(Matrix4f row, RigBone bone) {
      Vector3f p = row.transformPosition(bone.pivotX() / 16.0F, bone.pivotY() / 16.0F, bone.pivotZ() / 16.0F, new Vector3f());
      return new double[]{p.x, p.y, p.z};
   }

   static double dot(double[] a, double[] b) {
      return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
   }

   static double[] sub(double[] a, double[] b) {
      return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
   }

   static double[] scale(double[] a, double s) {
      return new double[]{a[0] * s, a[1] * s, a[2] * s};
   }

   static double[] cross(double[] a, double[] b) {
      return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
   }

   static double[] unit(double[] a) {
      double n = Math.sqrt(dot(a, a));
      return n < 1.0E-12 ? a : scale(a, 1.0 / n);
   }

   public record Joint(
      int bone, int parent, double[] along, double[] across, double[] lift, double sidePos, double sideNeg, double up, double down, boolean welded
   ) {
      public boolean measured() {
         return !Double.isNaN(this.sidePos);
      }

      public double side() {
         return Math.min(this.sidePos, this.sideNeg);
      }
   }
}
