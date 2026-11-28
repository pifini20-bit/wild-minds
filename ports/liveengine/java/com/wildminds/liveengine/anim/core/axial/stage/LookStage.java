package com.wildminds.liveengine.anim.core.axial.stage;

import java.util.ArrayList;
import java.util.List;
import com.wildminds.liveengine.anim.core.axial.AxialSpec;
import com.wildminds.liveengine.anim.core.math.LookFrame;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneAxis;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.RigWrite;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class LookStage {
   private LookStage() {
   }

   public static void solve(
      LookStage.Body body,
      Skeleton skeleton,
      RigWrite write,
      List<String> neck,
      List<String> head,
      List<String> prefixes,
      String root,
      AxialSpec.Look spec,
      float partialTick
   ) {
      if (!neck.isEmpty() && !head.isEmpty()) {
         String bodyBone = root != null && skeleton.getBoneOrNull(root) != null ? root : null;
         List<String> heads = new ArrayList<>();

         for (String prefix : prefixes) {
            if (skeleton.getBoneOrNull(prefix + head.get(0)) != null) {
               heads.add(prefix);
            }
         }

         body.heads(heads, head.get(0));
         float bodyPitch = body.pitchDegrees(partialTick);

         for (String prefixx : heads) {
            Bone[] neckBones = new Bone[neck.size()];
            int segmentCount = 0;

            for (int i = 0; i < neck.size(); i++) {
               Bone bone = skeleton.getBoneOrNull(prefixx + neck.get(i));
               if (bone != null) {
                  neckBones[i] = bone;
                  segmentCount = i + 1;
               }
            }

            Bone headBone = skeleton.getBoneOrNull(prefixx + head.get(0));
            float[] own = body.angles(prefixx, partialTick);
            if (headBone != null) {
               float yaw = own == null ? body.yaw(partialTick) : own[0];
               float pitch = own == null ? body.pitch(partialTick) : own[1];
               body.segments(segmentCount);
               turn(neckBones, headBone, segmentCount, spec, bodyPitch, yaw, pitch, body.groundGaze(), bodyBone, skeleton);
            }

            for (int ix = 0; ix < segmentCount; ix++) {
               capture(write, prefixx + neck.get(ix));
            }

            capture(write, prefixx + head.get(0));
         }
      }
   }

   private static void turn(
      Bone[] neckBones,
      Bone headBone,
      int segmentCount,
      AxialSpec.Look spec,
      float bodyPitchDeg,
      float yaw,
      float pitch,
      float groundGaze,
      String bodyBone,
      Skeleton skeleton
   ) {
      float yawRad = -yaw * (float) (Math.PI / 180.0);
      float keep = 1.0F - 0.8F * groundGaze;
      float drawn = bodyPitchDeg + (pitch - bodyPitchDeg) * keep;
      float pitchRad = -(drawn - bodyPitchDeg) * (float) (Math.PI / 180.0);
      int slots = spec.neckSlots();
      float totalWeight = 0.0F;

      for (int i = 0; i < segmentCount && i < slots; i++) {
         if (neckBones[i] != null) {
            totalWeight += spec.weight(i);
         }
      }

      totalWeight += spec.weight(Math.min(segmentCount, slots));
      if (totalWeight == 0.0F) {
         totalWeight = 1.0F;
      }

      Bone first = headBone;

      for (int ix = 0; ix < segmentCount && ix < slots; ix++) {
         if (neckBones[ix] != null) {
            first = neckBones[ix];
            break;
         }
      }

      String reference = bodyBone != null ? bodyBone : (first.getParent() == null ? null : first.getParent().getName());
      float done = 0.0F;

      for (int ixx = 0; ixx < segmentCount && ixx < slots; ixx++) {
         if (neckBones[ixx] != null) {
            float weight = spec.weight(ixx) / totalWeight;
            turn(neckBones[ixx], reference, skeleton, LookFrame.share(yawRad, pitchRad, done, done + weight));
            done += weight;
         }
      }

      turn(headBone, reference, skeleton, LookFrame.share(yawRad, pitchRad, done, done + (1.0 - done) * spec.headReach()));
   }

   private static void turn(Bone bone, String reference, Skeleton skeleton, double[] delta) {
      float[] e = LookFrame.turn(between(bone, reference, skeleton), bone.getRotX(), bone.getRotY(), bone.getRotZ(), delta);
      bone.setRotX(e[0]);
      bone.setRotY(e[1]);
      bone.setRotZ(e[2]);
   }

   private static double[] between(Bone bone, String reference, Skeleton skeleton) {
      List<Bone> chain = BoneFk.ancestorsTopDown(bone, skeleton);
      int start = 0;
      if (reference != null) {
         for (int i = chain.size() - 2; i >= 0; i--) {
            if (chain.get(i).getName().equals(reference)) {
               start = i + 1;
               break;
            }
         }
      }

      double[] product = LookFrame.IDENTITY;

      for (int ix = start; ix < chain.size() - 1; ix++) {
         Bone p = chain.get(ix);
         product = LookFrame.mul(product, LookFrame.of(p.getRotX(), p.getRotY(), p.getRotZ()));
      }

      return product;
   }

   private static void capture(RigWrite write, String bone) {
      if (write.has(bone)) {
         write.set(bone, BoneAxis.ROT_X, write.read(bone, BoneAxis.ROT_X));
         write.set(bone, BoneAxis.ROT_Y, write.read(bone, BoneAxis.ROT_Y));
         write.set(bone, BoneAxis.ROT_Z, write.read(bone, BoneAxis.ROT_Z));
      }
   }

   public interface Body {
      void heads(List<String> var1, String var2);

      float[] angles(String var1, float var2);

      float yaw(float var1);

      float pitch(float var1);

      float groundGaze();

      void segments(int var1);

      float pitchDegrees(float var1);
   }
}
