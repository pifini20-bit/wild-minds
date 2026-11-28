package com.wildminds.liveengine.anim.core.rig;

import org.joml.Math;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public final class PoseFk {
   private static final Matrix4fc IDENTITY = new Matrix4f();

   private PoseFk() {
   }

   public static void model(Pose pose, Matrix4f[] out) {
      Rig rig = pose.rig();

      for (RigBone bone : rig.bones()) {
         Matrix4fc parent = (Matrix4fc)(bone.parent() < 0 ? IDENTITY : out[bone.parent()]);
         mulLocal(parent, bone, pose, out[bone.index()]);
      }
   }

   public static Matrix4f mulLocal(Matrix4fc parent, Bone bone, Matrix4f dest) {
      return mulLocal(parent, bone.rig(), bone.pose(), dest);
   }

   public static Matrix4f mulLocal(Matrix4fc parent, RigBone bone, Pose pose, Matrix4f dest) {
      int b = bone.index();
      return mulLocal(
         parent,
         bone,
         pose.get(b, 0),
         pose.get(b, 1),
         pose.get(b, 2),
         pose.get(b, 3),
         pose.get(b, 4),
         pose.get(b, 5),
         pose.get(b, 6),
         pose.get(b, 7),
         pose.get(b, 8),
         dest
      );
   }

   public static Matrix4f mulLocal(
      Matrix4fc parent, RigBone bone, float rotX, float rotY, float rotZ, float posX, float posY, float posZ, float scx, float scy, float scz, Matrix4f dest
   ) {
      float sx;
      float cx;
      if (rotX == 0.0F) {
         sx = 0.0F;
         cx = 1.0F;
      } else {
         sx = Math.sin(rotX);
         cx = Math.cosFromSin(sx, rotX);
      }

      float sy;
      float cy;
      if (rotY == 0.0F) {
         sy = 0.0F;
         cy = 1.0F;
      } else {
         sy = Math.sin(rotY);
         cy = Math.cosFromSin(sy, rotY);
      }

      float sz;
      float cz;
      if (rotZ == 0.0F) {
         sz = 0.0F;
         cz = 1.0F;
      } else {
         sz = Math.sin(rotZ);
         cz = Math.cosFromSin(sz, rotZ);
      }

      float l00 = cz * cy * scx;
      float l01 = sz * cy * scx;
      float l02 = -sy * scx;
      float l10 = (cz * sy * sx - sz * cx) * scy;
      float l11 = (sz * sy * sx + cz * cx) * scy;
      float l12 = cy * sx * scy;
      float l20 = (cz * sy * cx + sz * sx) * scz;
      float l21 = (sz * sy * cx - cz * sx) * scz;
      float l22 = cy * cx * scz;
      float px = bone.pivotX() / 16.0F;
      float py = bone.pivotY() / 16.0F;
      float pz = bone.pivotZ() / 16.0F;
      float tx = px - posX / 16.0F;
      float ty = py + posY / 16.0F;
      float tz = pz + posZ / 16.0F;
      float l30 = tx - (l00 * px + l10 * py + l20 * pz);
      float l31 = ty - (l01 * px + l11 * py + l21 * pz);
      float l32 = tz - (l02 * px + l12 * py + l22 * pz);
      float p00 = parent.m00();
      float p01 = parent.m01();
      float p02 = parent.m02();
      float p10 = parent.m10();
      float p11 = parent.m11();
      float p12 = parent.m12();
      float p20 = parent.m20();
      float p21 = parent.m21();
      float p22 = parent.m22();
      float p30 = parent.m30();
      float p31 = parent.m31();
      float p32 = parent.m32();
      return dest.set(
         p00 * l00 + p10 * l01 + p20 * l02,
         p01 * l00 + p11 * l01 + p21 * l02,
         p02 * l00 + p12 * l01 + p22 * l02,
         0.0F,
         p00 * l10 + p10 * l11 + p20 * l12,
         p01 * l10 + p11 * l11 + p21 * l12,
         p02 * l10 + p12 * l11 + p22 * l12,
         0.0F,
         p00 * l20 + p10 * l21 + p20 * l22,
         p01 * l20 + p11 * l21 + p21 * l22,
         p02 * l20 + p12 * l21 + p22 * l22,
         0.0F,
         p00 * l30 + p10 * l31 + p20 * l32 + p30,
         p01 * l30 + p11 * l31 + p21 * l32 + p31,
         p02 * l30 + p12 * l31 + p22 * l32 + p32,
         1.0F
      );
   }
}
