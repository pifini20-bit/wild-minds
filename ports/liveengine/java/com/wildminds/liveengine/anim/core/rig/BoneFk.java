package com.wildminds.liveengine.anim.core.rig;

import java.util.List;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.axial.EulerZyx;

public final class BoneFk {
   private static final Matrix3f M3 = new Matrix3f();
   private static final float[] E3 = new float[3];
   private static final Vector3f V_A = new Vector3f();
   private static final Vector3f V_B = new Vector3f();
   private static final Quaternionf Q_A = new Quaternionf();
   private static final Quaternionf Q_B = new Quaternionf();
   private static final Quaternionf Q_C = new Quaternionf();
   private static final Quaternionf Q_D = new Quaternionf();

   private BoneFk() {
   }

   public static Matrix4f localMatrix(Bone b) {
      return PoseFk.mulLocal(new Matrix4f(), b, new Matrix4f());
   }

   public static Matrix4f localMatrix(Bone b, float rotX, float rotY, float rotZ, float posX, float posY, float posZ) {
      return mulLocal(new Matrix4f(), b, rotX, rotY, rotZ, posX, posY, posZ, new Matrix4f());
   }

   public static Vector3f offsetPoint(Bone b) {
      return offsetPoint(b, new Vector3f());
   }

   public static Vector3f offsetPoint(Bone b, Vector3f dest) {
      return dest.set((b.getPivotX() - b.getPosX()) / 16.0F, (b.getPivotY() + b.getPosY()) / 16.0F, (b.getPivotZ() + b.getPosZ()) / 16.0F);
   }

   public static List<Bone> ancestorsTopDown(Bone leaf, Skeleton skeleton) {
      return skeleton.topDown(leaf);
   }

   public static Matrix4f mulLocal(Matrix4f accum, Bone b) {
      return PoseFk.mulLocal(accum, b, accum);
   }

   public static Matrix4f mulLocal(Matrix4fc parent, Bone b, Matrix4f dest) {
      return PoseFk.mulLocal(parent, b, dest);
   }

   public static Matrix4f mulLocal(Matrix4fc parent, Bone b, float rotX, float rotY, float rotZ, float posX, float posY, float posZ, Matrix4f dest) {
      return PoseFk.mulLocal(parent, b.rig(), rotX, rotY, rotZ, posX, posY, posZ, b.getScaleX(), b.getScaleY(), b.getScaleZ(), dest);
   }

   public static void aimBone(Bone bone, Matrix4f parentAccum, Vector3f joint, Vector3f childCurrent, Vector3f childTarget) {
      aimBone(bone, parentAccum, joint.x, joint.y, joint.z, childCurrent.x, childCurrent.y, childCurrent.z, childTarget.x, childTarget.y, childTarget.z);
   }

   public static void aimBone(Bone bone, Matrix4fc parentAccum, float jx, float jy, float jz, float cx, float cy, float cz, float tx, float ty, float tz) {
      Quaternionf qLocalNew = aimed(parentAccum, jx, jy, jz, cx, cy, cz, tx, ty, tz, localQuat(bone, Q_D));
      if (qLocalNew != null) {
         writeEulerZYX(bone, qLocalNew);
      }
   }

   private static Quaternionf aimed(
      Matrix4fc parentAccum, float jx, float jy, float jz, float cx, float cy, float cz, float tx, float ty, float tz, Quaternionf local
   ) {
      Vector3f dAnim = V_A.set(cx - jx, cy - jy, cz - jz);
      Vector3f dTarget = V_B.set(tx - jx, ty - jy, tz - jz);
      if (!(dAnim.lengthSquared() < 1.0E-9F) && !(dTarget.lengthSquared() < 1.0E-9F)) {
         dAnim.normalize();
         dTarget.normalize();
         Quaternionf dModel = Q_A.rotationTo(dAnim, dTarget);
         Quaternionf qParent = orthonormalRotation(parentAccum, Q_B);
         return Q_C.set(qParent).conjugate().mul(dModel).mul(qParent).mul(local);
      } else {
         return null;
      }
   }

   public static void lockWorldOrientation(Bone bone, Matrix4fc parentAccumNew, Quaternionfc worldRot) {
      Quaternionf qParent = orthonormalRotation(parentAccumNew, Q_B);
      Quaternionf qLocalNew = qParent.conjugate().mul(worldRot);
      writeEulerZYX(bone, qLocalNew);
   }

   public static Quaternionf localQuat(Bone bone) {
      return localQuat(bone, new Quaternionf());
   }

   public static Quaternionf localQuat(Bone bone, Quaternionf dest) {
      return dest.rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
   }

   public static void writeEulerZYX(Bone bone, Quaternionfc qLocal) {
      float[] e = EulerZyx.near(qLocal, bone.getRotX(), bone.getRotY(), bone.getRotZ(), E3);
      bone.setRotX(e[0]);
      bone.setRotY(e[1]);
      bone.setRotZ(e[2]);
   }

   public static float[] eulerZYX(Quaternionf q) {
      Matrix3f m = q.get(new Matrix3f());
      float r20 = m.m02;
      float r21 = m.m12;
      float r22 = m.m22;
      float r10 = m.m01;
      float r00 = m.m00;
      float r01 = m.m10;
      float r11 = m.m11;
      float beta = (float)Math.asin(Math.max(-1.0F, Math.min(1.0F, -r20)));
      float alpha;
      float gamma;
      if (Math.abs(Math.cos(beta)) > 1.0E-4F) {
         alpha = (float)Math.atan2(r21, r22);
         gamma = (float)Math.atan2(r10, r00);
      } else {
         alpha = 0.0F;
         gamma = (float)Math.atan2(-r01, r11);
      }

      return new float[]{alpha, beta, gamma};
   }

   public static Quaternionf orthonormalRotation(Matrix4f m) {
      return orthonormalRotation(m, new Quaternionf());
   }

   public static Quaternionf orthonormalRotation(Matrix4fc m, Quaternionf dest) {
      Matrix3f r = m.get3x3(M3);
      float s = (float)Math.sqrt(r.m00 * r.m00 + r.m01 * r.m01 + r.m02 * r.m02);
      if (s > 1.0E-6F) {
         r.scale(1.0F / s);
      }

      return r.getNormalizedRotation(dest);
   }
}
