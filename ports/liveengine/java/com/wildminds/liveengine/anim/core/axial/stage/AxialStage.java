package com.wildminds.liveengine.anim.core.axial.stage;

import org.joml.Matrix4f;
import com.wildminds.liveengine.anim.core.axial.AxialSpec;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneAxis;
import com.wildminds.liveengine.anim.core.rig.RigWrite;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class AxialStage {
   private AxialStage() {
   }

   public static void solve(
      AxialHost host,
      AxialBody st,
      Skeleton skeleton,
      RigWrite write,
      AxialSpec axial,
      float partialTick,
      Matrix4f modelToWorld,
      Vec3 drawn,
      String root,
      boolean chains,
      ChainForce force,
      boolean due,
      int stale
   ) {
      restore(st);
      long driveClock = host.clockStart();
      AxialDrive.apply(host, axial, st, write, partialTick, chains);
      crab(host, st, write, partialTick);
      host.clockEnd(AxialHost.Clock.DRIVE, driveClock);
      if (chains) {
         st.toModel.set(modelToWorld).invert();
         double scale = AxialGeometry.renderScale(modelToWorld);

         for (AxialBranch branch : st.branches) {
            AxialStep.solve(host, skeleton, write, axial, partialTick, modelToWorld, drawn, root, branch, force, due, stale, scale, st.toModel);
         }
      }

      remember(st);
   }

   private static void crab(AxialHost host, AxialBody st, RigWrite write, float partialTick) {
      if (st.crabBones.length != 0 && host.creature()) {
         double crab = host.crab(partialTick);
         if (crab != 0.0) {
            double yaw = Math.toRadians(crab);
            double bow = host.crabBow();
            double tail = host.crabTail();

            for (int i = 0; i < st.crabBones.length; i++) {
               Bone bone = st.crabBones[i];
               double[] share = st.crabShare[i];
               bone.setRotY(bone.getRotY() + (float)(yaw * (share[0] + share[1] * bow + share[2] * tail)));
               capture(write, bone.getName());
            }
         }
      }
   }

   private static void restore(AxialBody st) {
      for (int i = 0; i < st.memoBones.length; i++) {
         Bone bone = st.memoBones[i];
         float[] m = st.memo[i];
         if (!Float.isNaN(m[0]) && bone.getRotX() == m[0] && bone.getRotY() == m[1] && bone.getRotZ() == m[2]) {
            bone.setRotX(m[3]);
            bone.setRotY(m[4]);
            bone.setRotZ(m[5]);
         }

         m[3] = bone.getRotX();
         m[4] = bone.getRotY();
         m[5] = bone.getRotZ();
      }
   }

   private static void remember(AxialBody st) {
      for (int i = 0; i < st.memoBones.length; i++) {
         Bone bone = st.memoBones[i];
         float[] m = st.memo[i];
         m[0] = bone.getRotX();
         m[1] = bone.getRotY();
         m[2] = bone.getRotZ();
      }
   }

   static void capture(RigWrite write, String bone) {
      if (write.has(bone)) {
         write.correct(bone, BoneAxis.ROT_X);
         write.correct(bone, BoneAxis.ROT_Y);
         write.correct(bone, BoneAxis.ROT_Z);
      }
   }
}
