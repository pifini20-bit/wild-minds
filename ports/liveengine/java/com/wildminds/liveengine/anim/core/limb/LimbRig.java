package com.wildminds.liveengine.anim.core.limb;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class LimbRig {
   public Skeleton skeleton;
   public List<LimbDef> defs = List.of();
   public GaitSpec gaitSpec = GaitSpec.DEFAULT;
   public Limb[] limbs = new Limb[0];
   public GaitPlan plan = GaitPlan.of(new double[0], new double[0], new double[0]);
   public FootStep[] steps = new FootStep[0];
   public List<String> touched = List.of();
   public int ceilingTick = Integer.MIN_VALUE;
   public int gripWatchTick = Integer.MIN_VALUE;
   public double ceiling = Double.POSITIVE_INFINITY;
   public String attitudeBone;
   public Consumer<String> traceSink;
   public Set<String> limbsOff = Set.of();
   public double liftSum;
   public double swaySum;
   public double strideSum;
   public double frontLiftSum;
   public double frontSwaySum;
   public double frontStrideSum;
   public double rearLiftSum;
   public double rearSwaySum;
   public double rearStrideSum;
   public int frontCount;
   public int rearCount;
   public double homeRightSum;
   public double homeForwardSum;
   public double standRightSum;
   public double standForwardSum;
   public int homeCount;
   public int standCount;
   public int gaitTick = Integer.MIN_VALUE;
   public int footfallTick = Integer.MIN_VALUE;
   public LegGait gait = LegGait.NONE;
   public PairTurns turns = new PairTurns(0);
   public GaitSpec active = GaitSpec.DEFAULT;
   public double impactFrontLeft;
   public double impactFrontRight;
   public double impactRearLeft;
   public double impactRearRight;
   public double liftoffFrontLeft;
   public double liftoffFrontRight;
   public double liftoffRearLeft;
   public double liftoffRearRight;
   public int epoch;
   public final Matrix4f toModel = new Matrix4f();
   public final Matrix4f accum = new Matrix4f();
   public final Matrix4f accumClip = new Matrix4f();
   public final Matrix4f accumHome = new Matrix4f();
   public final Matrix4f walk = new Matrix4f();
   public final Vector3f v = new Vector3f();
   public final Quaternionf q = new Quaternionf();

   public Limb named(String name) {
      for (Limb limb : this.limbs) {
         if (limb.def.name().equals(name)) {
            return limb;
         }
      }

      return null;
   }

   public void resolve(Skeleton skeleton, List<LimbDef> defs, GaitSpec gaitSpec) {
      Map<String, LimbState> kept = new HashMap<>();

      for (Limb old : this.limbs) {
         kept.put(old.def.foot(), old.st);
      }

      List<Limb> out = new ArrayList<>();
      LinkedHashSet<String> touched = new LinkedHashSet<>();

      for (LimbDef def : defs) {
         touched.add(def.root());
         touched.add(def.mid());
         touched.add(def.foot());
         if (def.knee() != null) {
            touched.add(def.knee());
         }

         touched.addAll(def.anchors());
         touched.addAll(def.plantHigh().keySet());
         touched.addAll(def.plantLow().keySet());
         Limb limb = new Limb(def, kept.getOrDefault(def.foot(), new LimbState()));
         limb.root = skeleton.getBoneOrNull(def.root());
         limb.mid = skeleton.getBoneOrNull(def.mid());
         limb.eff = skeleton.getBoneOrNull(def.foot());
         if (limb.root != null && limb.mid != null && limb.eff != null) {
            limb.ancestors = BoneFk.ancestorsTopDown(limb.eff, skeleton);
            limb.iRoot = indexOf(limb.ancestors, limb.root);
            limb.iMid = indexOf(limb.ancestors, limb.mid);
            limb.iEff = indexOf(limb.ancestors, limb.eff);
            if (def.knee() != null) {
               limb.knee = skeleton.getBoneOrNull(def.knee());
               limb.iKnee = limb.knee == null ? -1 : indexOf(limb.ancestors, limb.knee);
               if (limb.knee == null) {
                  LimbDebug.warning.accept("[LegReach] " + def.name() + ": knee bone " + def.knee() + " is not in the model; a two-bone leg");
               } else if (limb.iKnee <= limb.iRoot || limb.iKnee >= limb.iMid) {
                  LimbDebug.warning
                     .accept(
                        "[LegReach] "
                           + def.name()
                           + ": knee "
                           + def.knee()
                           + " is not strictly between "
                           + def.root()
                           + " and "
                           + def.mid()
                           + " on "
                           + def.foot()
                           + "'s chain; a two-bone leg"
                     );
                  limb.knee = null;
                  limb.iKnee = -1;
               }
            }

            List<Bone> anchors = new ArrayList<>();

            for (String an : def.anchors()) {
               Bone ab = skeleton.getBoneOrNull(an);
               if (ab != null) {
                  anchors.add(ab);
               }
            }

            int n = anchors.size();
            limb.anchors = anchors.toArray(new Bone[0]);
            List<Bone>[] lists = new List[n];
            limb.anchorAncestors = lists;
            limb.anchorFrom = new int[n];
            limb.anchorHangs = new int[n];
            limb.anchorWorld = new Quaternionf[n];
            limb.anchorLocked = new boolean[n];

            for (int k = 0; k < n; k++) {
               List<Bone> chain = BoneFk.ancestorsTopDown(limb.anchors[k], skeleton);
               lists[k] = chain;
               limb.anchorWorld[k] = new Quaternionf();
               int from = -1;
               int hangs = -1;

               for (int a = 0; a < chain.size(); a++) {
                  Bone b = chain.get(a);
                  if (b == limb.root) {
                     from = a;
                     hangs = 0;
                  } else if (b == limb.mid) {
                     from = a;
                     hangs = 1;
                  } else if (b == limb.eff) {
                     from = a;
                     hangs = 2;
                  }
               }

               limb.anchorFrom[k] = from;
               limb.anchorHangs[k] = hangs;
            }

            limb.highBones = poseBones(skeleton, def.plantHigh());
            limb.highDeg = poseDegrees(skeleton, def.plantHigh());
            limb.lowBones = poseBones(skeleton, def.plantLow());
            limb.lowDeg = poseDegrees(skeleton, def.plantLow());
         }

         out.add(limb);
      }

      this.limbs = out.toArray(new Limb[0]);
      this.touched = List.copyOf(touched);
      int n = this.limbs.length;
      double[] px = new double[n];
      double[] py = new double[n];
      double[] pz = new double[n];
      this.steps = new FootStep[n];

      for (int i = 0; i < n; i++) {
         Limb l = this.limbs[i];
         l.index = i;
         this.steps[i] = l.st.step;
         px[i] = l.eff == null ? Double.NaN : l.eff.getPivotX();
         py[i] = l.eff == null ? Double.NaN : l.eff.getPivotY();
         pz[i] = l.eff == null ? Double.NaN : l.eff.getPivotZ();
      }

      this.plan = GaitPlan.of(px, py, pz);
      this.turns = new PairTurns(n);
      this.active = gaitSpec;

      for (Limb limb : this.limbs) {
         limb.iAttitude = -1;
      }

      this.attitudeBone = null;
      this.skeleton = skeleton;
      this.defs = defs;
      this.gaitSpec = gaitSpec;
   }

   private static int indexOf(List<Bone> chain, Bone bone) {
      for (int i = 0; i < chain.size(); i++) {
         if (chain.get(i) == bone) {
            return i;
         }
      }

      return -1;
   }

   private static Bone[] poseBones(Skeleton skeleton, Map<String, float[]> pose) {
      List<Bone> out = new ArrayList<>();

      for (Entry<String, float[]> e : pose.entrySet()) {
         Bone b = skeleton.getBoneOrNull(e.getKey());
         if (b != null) {
            out.add(b);
         }
      }

      return out.toArray(new Bone[0]);
   }

   private static float[][] poseDegrees(Skeleton skeleton, Map<String, float[]> pose) {
      List<float[]> out = new ArrayList<>();

      for (Entry<String, float[]> e : pose.entrySet()) {
         if (skeleton.getBoneOrNull(e.getKey()) != null) {
            out.add(e.getValue());
         }
      }

      return out.toArray(new float[0][]);
   }
}
