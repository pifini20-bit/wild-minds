package com.wildminds.liveengine.anim.core.axial.stage;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.axial.AxialSpec;
import com.wildminds.liveengine.anim.core.limb.Attitude;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.BoneFk;

final class AxialHead {
   private AxialHead() {
   }

   static AxialSpec.Head spec(AxialSpec axial) {
      AxialSpec.Head h = axial.head();
      return h != null ? h : AxialSpec.Head.DEFAULT;
   }

   static boolean springs(AxialSpec.Head h) {
      return h.frequency() > 0.0;
   }

   static void step(AxialHost host, AxialSpec axial, float partialTick, AxialBranch b, Quaternionf target, Matrix4f toWorld, boolean anchored) {
      AxialSpec.Head h = spec(axial);
      if (anchored && springs(h)) {
         Quaternionf world = BoneFk.orthonormalRotation(toWorld).mul(countered(host, partialTick, b, new Quaternionf(target), toWorld, h));
         b.head.step(new Quaterniond(world.x, world.y, world.z, world.w), h.frequency(), h.damping(), Math.toRadians(h.reach()));
      } else {
         b.head.reset();
      }
   }

   static Quaternionf pose(AxialHost host, AxialSpec axial, float partialTick, AxialBranch b, Quaternionf target, Matrix4f toWorld, float blend) {
      AxialSpec.Head h = spec(axial);
      Quaternionf model = countered(host, partialTick, b, target, toWorld, h);
      if (!springs(h)) {
         return model;
      } else {
         Quaternionf rot = BoneFk.orthonormalRotation(toWorld);
         Quaternionf world = new Quaternionf(rot).mul(model);
         Quaterniond off = b.head.offset(blend, new Quaterniond());
         Quaternionf drawn = new Quaternionf((float)off.x, (float)off.y, (float)off.z, (float)off.w).mul(world);
         return rot.conjugate().mul(drawn);
      }
   }

   private static Quaternionf countered(AxialHost host, float partialTick, AxialBranch b, Quaternionf model, Matrix4f toWorld, AxialSpec.Head h) {
      if (!host.creature()) {
         return model;
      } else {
         boolean grounded = host.grounded();
         double gain = grounded ? h.counterRoll().ground() : (host.aquatic() ? h.counterRoll().water() : h.counterRoll().air());
         if (Math.abs(gain) < 1.0E-4) {
            return model;
         } else if (grounded) {
            double bodyRoll = host.rollRadians();
            if (Math.abs(bodyRoll) < 1.0E-4) {
               return model;
            } else {
               return !host.footed()
                  ? model
                  : Attitude.modelRotation(host.modelToStand(), host.footYaw(partialTick), 0.0, gain * bodyRoll).conjugate().mul(model);
            }
         } else {
            Vec3 base = b.animated[0];
            Vec3 tip = b.animated[b.animated.length - 1];
            Vector3f forward = new Vector3f((float)(tip.x - base.x), 0.0F, (float)(tip.z - base.z));
            if (forward.lengthSquared() < 1.0E-8F) {
               return model;
            } else {
               forward.normalize();
               Matrix3f toW = toWorld.get3x3(new Matrix3f());
               Vector3f fW = toW.transform(new Vector3f(forward)).normalize();
               Vector3f rW = toW.transform(new Vector3f(forward).cross(0.0F, 1.0F, 0.0F)).normalize();
               Vector3f level = new Vector3f(fW).cross(0.0F, 1.0F, 0.0F);
               if (level.lengthSquared() < 1.0E-8F) {
                  return model;
               } else {
                  level.normalize();
                  if (level.dot(rW) < 0.0F) {
                     level.negate();
                  }

                  double roll = Math.atan2(new Vector3f(level).cross(rW).dot(fW), level.dot(rW));
                  Matrix3f counter = new Matrix3f().rotation((float)(-gain * roll), fW);
                  Matrix3f inModel = new Matrix3f(toW).invert().mul(counter).mul(toW);
                  return inModel.getNormalizedRotation(new Quaternionf()).mul(model);
               }
            }
         }
      }
   }
}
