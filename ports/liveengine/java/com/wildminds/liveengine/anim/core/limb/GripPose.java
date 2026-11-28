package com.wildminds.liveengine.anim.core.limb;

import java.util.Set;
import java.util.function.Function;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneFk;

public final class GripPose {
   private static final float[] ALONG = new float[]{0.4F, 0.7F, 1.0F};

   private GripPose() {
   }

   public static void limb(
      LimbRig rig,
      Limb L,
      float side,
      double forward,
      GripPose.Box box,
      GripPose.Hold h,
      Function<Bone, Vector3f> tipOf,
      Set<String> touched,
      Vector3f point,
      Vector3f inward
   ) {
      box.grip(side, forward, h.bandMid(), h.bite(), point, inward);
      Vector3f full = LegReach.toModelPoint(h.toModel(), h.drawn(), new Vec3(point.x, point.y, point.z), new Vector3f());
      Vector3f target = L.target.set(L.eFoot).lerp(full, h.weight());
      Quaternionf effWorld = BoneFk.orthonormalRotation(L.effParent, new Quaternionf()).mul(BoneFk.localQuat(L.eff, new Quaternionf()));
      Quaternionf effCalm = new Quaternionf(h.calm()).mul(effWorld);
      Vector3f face = effCalm.transform(new Vector3f(0.0F, -1.0F, 0.0F));
      Vector3f normal = side != 0.0F ? new Vector3f(-side, 0.0F, 0.0F) : new Vector3f(0.0F, -1.0F, 0.0F);
      Quaternionf laid = new Quaternionf(h.boxTurn()).mul(new Quaternionf().rotationTo(face, normal)).mul(effCalm);
      Quaternionf effTarget = new Quaternionf(effWorld).slerp(laid, h.weight());
      Vector3f into = h.toModel().transformDirection(new Vector3f(inward)).normalize();
      LegReach.aim(rig, L, target, effTarget, LegReach.UNARMED);
      touched.add(L.root.getName());
      touched.add(L.mid.getName());
      touched.add(L.eff.getName());
      if (L.knee != null) {
         touched.add(L.knee.getName());
      }

      for (Bone anchor : L.anchors) {
         touched.add(anchor.getName());
      }

      if (h.close()) {
         closeDigits(L, box, into, h, tipOf, touched);
      }
   }

   private static void closeDigits(Limb L, GripPose.Box box, Vector3f into, GripPose.Hold h, Function<Bone, Vector3f> tipOf, Set<String> touched) {
      Matrix4f effAccum = BoneFk.mulLocal(L.effParentNew, L.eff, new Matrix4f());
      Quaternionf effRotation = BoneFk.orthonormalRotation(effAccum, new Quaternionf());
      double most = h.curlMax() * (float) (Math.PI / 180.0);

      for (Bone digit : L.eff.getChildBones()) {
         Vector3f tipRest = tipOf.apply(digit);
         if (tipRest != null) {
            Matrix4f accum = BoneFk.mulLocal(effAccum, digit, new Matrix4f());
            Vector3f pivot = accum.transformPosition(new Vector3f(digit.getPivotX() / 16.0F, digit.getPivotY() / 16.0F, digit.getPivotZ() / 16.0F));
            Vector3f reach = accum.transformPosition(new Vector3f(tipRest)).sub(pivot);
            Vector3f hinge = new Vector3f(reach).cross(into);
            if (!(hinge.lengthSquared() < 1.0E-10F)) {
               hinge.normalize();
               double turn = closure(box, pivot, reach, hinge, most, h);
               turn *= h.weight();
               if (!(turn < 1.0E-4)) {
                  Quaternionf world = new Quaternionf()
                     .rotationAxis((float)turn, hinge)
                     .mul(effRotation.mul(BoneFk.localQuat(digit, new Quaternionf()), new Quaternionf()));
                  BoneFk.lockWorldOrientation(digit, effAccum, world);
                  touched.add(digit.getName());
               }
            }
         }
      }
   }

   private static double closure(GripPose.Box box, Vector3f pivot, Vector3f reach, Vector3f hinge, double most, GripPose.Hold h) {
      boolean[] read = new boolean[ALONG.length];
      boolean any = false;

      for (int i = 0; i < ALONG.length; i++) {
         read[i] = depth(box, pivot, reach, hinge, 0.0, ALONG[i], h) > 0.0;
         any |= read[i];
      }

      if (!any) {
         return 0.0;
      } else {
         double nearestTurn = 0.0;
         double nearest = clearance(box, pivot, reach, hinge, 0.0, read, h);
         double last = 0.0;

         for (int k = 1; k <= 8; k++) {
            double turn = most * k / 8.0;
            double gap = clearance(box, pivot, reach, hinge, turn, read, h);
            if (gap <= 0.0) {
               double lo = last;
               double hi = turn;

               for (int i = 0; i < 8; i++) {
                  double mid = (lo + hi) * 0.5;
                  if (clearance(box, pivot, reach, hinge, mid, read, h) <= 0.0) {
                     hi = mid;
                  } else {
                     lo = mid;
                  }
               }

               return lo;
            }

            if (gap < nearest) {
               nearest = gap;
               nearestTurn = turn;
            }

            last = turn;
         }

         return nearestTurn;
      }
   }

   private static double clearance(GripPose.Box box, Vector3f pivot, Vector3f reach, Vector3f hinge, double angle, boolean[] read, GripPose.Hold h) {
      double least = Double.MAX_VALUE;

      for (int i = 0; i < ALONG.length; i++) {
         if (read[i]) {
            least = Math.min(least, depth(box, pivot, reach, hinge, angle, ALONG[i], h));
         }
      }

      return least;
   }

   private static double depth(GripPose.Box box, Vector3f pivot, Vector3f reach, Vector3f hinge, double angle, float along, GripPose.Hold h) {
      Vector3f point = new Quaternionf().rotationAxis((float)angle, hinge).transform(new Vector3f(reach).mul(along)).add(pivot);
      return box.depth(LegReach.toWorld(h.toWorld(), h.drawn(), point));
   }

   public interface Box {
      void grip(float var1, double var2, double var4, double var6, Vector3f var8, Vector3f var9);

      double depth(Vec3 var1);
   }

   public record Hold(
      double bandMid,
      double bite,
      double curlMax,
      float weight,
      boolean close,
      Quaternionfc boxTurn,
      Quaternionfc calm,
      Vec3 drawn,
      Matrix4f toWorld,
      Matrix4f toModel
   ) {
   }
}
