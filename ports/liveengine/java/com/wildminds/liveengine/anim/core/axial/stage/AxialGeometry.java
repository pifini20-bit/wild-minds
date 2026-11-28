package com.wildminds.liveengine.anim.core.axial.stage;

import java.util.Arrays;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.axial.EulerZyx;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.core.world.TargetLift;

final class AxialGeometry {
   private static final Matrix4f ACCUM = new Matrix4f();
   private static final Vector3f JOINT = new Vector3f();
   private static final float AIM_REFUSE_COS = -0.94F;
   private static final Vector3f AIM_A = new Vector3f();
   private static final Vector3f AIM_T = new Vector3f();
   private static final Quaternionf AIM_SWING = new Quaternionf();
   private static final Quaternionf AIM_TWIST = new Quaternionf();
   private static final Quaternionf AIM_P = new Quaternionf();
   private static final Quaternionf AIM_L = new Quaternionf();
   private static final Quaternionf AIM_Q = new Quaternionf();
   private static final float[] AIM_E = new float[3];

   private AxialGeometry() {
   }

   static double renderScale(Matrix4f m) {
      double s = Math.sqrt((double)m.m00() * m.m00() + (double)m.m01() * m.m01() + (double)m.m02() * m.m02());
      return s < 1.0E-6 ? 1.0 : s;
   }

   static Vec3 toWorld(Matrix4f toWorld, Vec3 drawn, Vec3 model) {
      Vector3f v = toWorld.transformPosition(new Vector3f((float)model.x, (float)model.y, (float)model.z));
      return new Vec3(v.x() + drawn.x, v.y() + drawn.y, v.z() + drawn.z);
   }

   static Vec3 toModel(Matrix4f toModel, Vec3 drawn, Vec3 world) {
      Vector3f v = toModel.transformPosition(new Vector3f((float)(world.x - drawn.x), (float)(world.y - drawn.y), (float)(world.z - drawn.z)));
      return new Vec3(v.x(), v.y(), v.z());
   }

   static void arcPose(Vec3[] animated, double lift, double power, Matrix4f toWorld, Matrix4f toModel, Vec3 drawn) {
      Vec3[] world = new Vec3[animated.length];

      for (int i = 0; i < animated.length; i++) {
         world[i] = toWorld(toWorld, drawn, animated[i]);
      }

      Vec3 axis = TargetLift.axis(world);
      if (axis != null) {
         Vec3[] lifted = TargetLift.arced(world, axis, lift, power);

         for (int i = 0; i < animated.length; i++) {
            animated[i] = toModel(toModel, drawn, lifted[i]);
         }
      }
   }

   static int[] ancestorIndex(List<Bone> ancestors, Bone[] bones) {
      int[] anc = new int[bones.length];
      Arrays.fill(anc, -1);
      int next = 0;

      for (int a = 0; a < ancestors.size() && next < bones.length; a++) {
         if (ancestors.get(a).getName().equals(bones[next].getName())) {
            anc[next++] = a;
         }
      }

      return anc;
   }

   static void fkFrom(List<Bone> ancestors, int[] anc, Bone[] bones, int from, int to, Vec3[] targets, Matrix4f[] parents) {
      if (anc[from] >= 0 && parents[from] != null) {
         Matrix4f accum = ACCUM.set(parents[from]);
         Vector3f joint = JOINT;
         int k = from;

         for (int a = anc[from]; a < ancestors.size() && k <= to; a++) {
            Bone b = ancestors.get(a);
            if (a == anc[k]) {
               accum.transformPosition(BoneFk.offsetPoint(b, joint));
               targets[k] = new Vec3(joint.x(), joint.y(), joint.z());
               if (parents[k] == null) {
                  parents[k] = new Matrix4f(accum);
               } else {
                  parents[k].set(accum);
               }

               k++;
            }

            BoneFk.mulLocal(accum, b);
         }
      }
   }

   static void fk(Skeleton skeleton, Bone[] bones, Vec3[] targets, Matrix4f[] parents) {
      List<Bone> chain = BoneFk.ancestorsTopDown(bones[bones.length - 1], skeleton);
      Matrix4f accum = ACCUM.identity();
      Vector3f joint = JOINT;
      int next = 0;

      for (Bone b : chain) {
         if (next < bones.length && b.getName().equals(bones[next].getName())) {
            accum.transformPosition(BoneFk.offsetPoint(b, joint));
            targets[next] = new Vec3(joint.x(), joint.y(), joint.z());
            if (parents[next] == null) {
               parents[next] = new Matrix4f(accum);
            } else {
               parents[next].set(accum);
            }

            next++;
         }

         BoneFk.mulLocal(accum, b);
      }

      for (int i = next; i < bones.length; i++) {
         if (targets[i] == null) {
            targets[i] = Vec3.ZERO;
         }

         if (parents[i] == null) {
            parents[i] = new Matrix4f();
         }
      }
   }

   static void aim(Bone bone, Matrix4f parent, Vec3 joint, Vec3 childNow, Vec3 childTarget, double twist) {
      Vector3f a = AIM_A.set((float)(childNow.x - joint.x), (float)(childNow.y - joint.y), (float)(childNow.z - joint.z));
      Vector3f t = AIM_T.set((float)(childTarget.x - joint.x), (float)(childTarget.y - joint.y), (float)(childTarget.z - joint.z));
      if (!(a.lengthSquared() < 1.0E-9F) && !(t.lengthSquared() < 1.0E-9F)) {
         a.normalize();
         t.normalize();
         if (!(a.dot(t) < -0.94F)) {
            Quaternionf swing = AIM_SWING.rotationTo(a, t);
            if (twist != 0.0) {
               swing.premul(AIM_TWIST.rotationAxis((float)twist, t));
            }

            Quaternionf p = BoneFk.orthonormalRotation(parent, AIM_P);
            Quaternionf local = AIM_L.set(p).conjugate().mul(swing).mul(p).mul(BoneFk.localQuat(bone, AIM_Q));
            float[] e = EulerZyx.near(local, bone.getRotX(), bone.getRotY(), bone.getRotZ(), AIM_E);
            bone.setRotX(e[0]);
            bone.setRotY(e[1]);
            bone.setRotZ(e[2]);
         }
      }
   }
}
