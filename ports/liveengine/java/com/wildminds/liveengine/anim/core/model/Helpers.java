package com.wildminds.liveengine.anim.core.model;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import com.wildminds.liveengine.anim.core.rig.Pose;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;
import com.wildminds.liveengine.anim.core.rig.RigHelper;

public final class Helpers {
   private static final Matrix4fc IDENTITY = new Matrix4f();
   private static final Quaternionf REST = new Quaternionf();
   private static final Quaternionf POSED = new Quaternionf();
   private static final Quaternionf TURN = new Quaternionf();
   private static final Matrix4f LOCAL = new Matrix4f();

   private Helpers() {
   }

   public static void compute(Rig rig, Pose pose, Matrix4fc[] boneModel, Matrix4f[] out) {
      for (int h = 0; h < rig.helpers().size(); h++) {
         RigHelper helper = rig.helpers().get(h);
         RigBone bone = rig.bone(helper.bone());
         Matrix4fc parent = bone.parent() < 0 ? IDENTITY : boneModel[bone.parent()];
         half(parent, bone, pose, helper.factor(), out[h]);
      }
   }

   public static Matrix4f half(Matrix4fc parent, RigBone bone, Pose pose, float factor, Matrix4f dest) {
      int b = bone.index();
      Quaternionf rest = REST.rotationZYX(bone.restZ(), bone.restY(), bone.restX());
      Quaternionf posed = POSED.rotationZYX(pose.get(b, 2), pose.get(b, 1), pose.get(b, 0));
      Quaternionf turn = rest.slerp(posed, factor, TURN);
      float sx = 1.0F + (pose.get(b, 6) - 1.0F) * factor;
      float sy = 1.0F + (pose.get(b, 7) - 1.0F) * factor;
      float sz = 1.0F + (pose.get(b, 8) - 1.0F) * factor;
      float px = bone.pivotX() / 16.0F;
      float py = bone.pivotY() / 16.0F;
      float pz = bone.pivotZ() / 16.0F;
      float tx = px - pose.get(b, 3) / 16.0F * factor;
      float ty = py + pose.get(b, 4) / 16.0F * factor;
      float tz = pz + pose.get(b, 5) / 16.0F * factor;
      LOCAL.translation(tx, ty, tz).rotate(turn).scale(sx, sy, sz).translate(-px, -py, -pz);
      return dest.set(parent).mul(LOCAL);
   }
}
