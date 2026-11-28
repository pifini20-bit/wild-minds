package com.wildminds.liveengine.render.limbs;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.core.limb.Attitude;
import com.wildminds.liveengine.anim.core.limb.GripPose;
import com.wildminds.liveengine.anim.core.limb.LegReach;
import com.wildminds.liveengine.anim.core.limb.Limb;
import com.wildminds.liveengine.anim.core.limb.LimbRig;
import com.wildminds.liveengine.anim.core.limb.ZLeg;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.FootingStand;
import com.wildminds.liveengine.body.grip.GripGeometry;
import com.wildminds.liveengine.body.grip.GripRules;
import com.wildminds.liveengine.body.grip.GripSpec;
import com.wildminds.liveengine.body.physics.PhysicsSheet;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.GripComponent;
import com.wildminds.liveengine.debug.client.GripWatch;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.render.AttitudePass;
import com.wildminds.liveengine.render.RigGeometry;

public final class GripSolver {
   private static final Logger LOG = Logs.get();

   private GripSolver() {
   }

   public static List<String> solve(
      FaunaBase body,
      LimbRig rig,
      Skeleton skeleton,
      GripSpec spec,
      Supplier<GripGeometry.Box> boxOf,
      float weight,
      boolean close,
      Vec3 drawn,
      Matrix4f toWorld,
      Matrix4f toModel,
      float partial
   ) {
      Set<String> touched = new LinkedHashSet<>();
      Attitude.Applied attitude = AttitudePass.applied(body);
      Map<String, float[]> bodyWrites = AttitudePass.bodyWrites(body);
      double size = GripRules.size(body);
      PhysicsSheet.Grip physics = PhysicsSheet.of(body).grip();
      double bite = physics.bite() / 16.0 * size;
      Vector3f point = new Vector3f();
      Vector3f inward = new Vector3f();
      Quaternionf drawnTurn = toWorld.getNormalizedRotation(new Quaternionf());
      List<GripSpec.Gripper> found = new ArrayList<>(spec.grippers().size());
      Vec3 sum = Vec3.ZERO;
      Quaternionf torso = null;
      Iterator grip = spec.grippers().iterator();

      while (true) {
         GripSpec.Gripper gripper;
         while (true) {
            if (!grip.hasNext()) {
               if (found.isEmpty()) {
                  return List.of();
               }

               GripComponent gripx = body.grip();
               Vec3 bodyFrame = GripGeometry.bodyPoint(drawn, body.getBbHeight() * 0.5, drawnTurn, sum.scale(1.0 / found.size()));
               gripx.noteDrawnHips(body.tickCount + partial, bodyFrame.subtract(spec.middle().scale(size)), drawn, drawnTurn, torso);
               final GripGeometry.Box box = boxOf.get();
               if (box == null) {
                  return List.of();
               }

               boolean watch = GripWatch.watching && firstThisTick(body, rig);
               if (watch) {
                  watchBody(body, drawnTurn, box, weight, close, drawn);
               }

               Quaternionf boxTurn = toModel.getNormalizedRotation(new Quaternionf()).mul(box.rotation());
               Quaternionf stood = gripx.stoodTorso(partial);
               Quaternionf calm = stood == null ? new Quaternionf() : stood.mul(new Quaternionf(torso).conjugate());
               GripPose.Hold hold = new GripPose.Hold(
                  gripx.bandMid(), bite, physics.curlMax(), weight, close, boxTurn, calm, FootingStand.core(drawn), toWorld, toModel
               );
               GripPose.Box held = new GripPose.Box() {
                  @Override
                  public void grip(float side, double forward, double bandMid, double bitex, Vector3f pointx, Vector3f inwardx) {
                     box.grip(side, forward, bandMid, bitex, pointx, inwardx);
                  }

                  @Override
                  public double depth(com.wildminds.liveengine.anim.core.math.Vec3 world) {
                     return box.depth(FootingStand.mc(world));
                  }
               };

               for (GripSpec.Gripper gripperx : found) {
                  if (gripperx.closes()) {
                     Limb L = rig.named(gripperx.name());
                     Vec3 hip = toWorld(toWorld, drawn, L.rHip);
                     float side = gripperx.at().x > 0.001 ? 1.0F : (gripperx.at().x < -0.001 ? -1.0F : 0.0F);
                     double forward = (gripperx.at().z - spec.middle().z) * size;
                     GripPose.limb(rig, L, side, forward, held, hold, RigGeometry::farEnd, touched, point, inward);
                     if (watch) {
                        watchLimb(gripperx.name(), L, hip, point, drawnTurn, drawn, toWorld);
                     }
                  }
               }

               return List.copyOf(touched);
            }

            gripper = (GripSpec.Gripper)grip.next();
            if (gripper.closes()) {
               Limb L = rig.named(gripper.name());
               if (L != null && L.root != null && L.mid != null && L.eff != null) {
                  LegReach.walk(rig, L, attitude, bodyWrites);
                  if (L.iRoot >= 0 && L.iMid >= 0 && L.iEff >= 0) {
                     sum = sum.add(toWorld(toWorld, drawn, L.rHip));
                     if (torso == null) {
                        torso = BoneFk.orthonormalRotation(L.rootParent, new Quaternionf());
                     }
                     break;
                  }
               }
            } else {
               Bone bone = skeleton.getBoneOrNull(gripper.bone());
               if (bone != null) {
                  Matrix4f accum = new Matrix4f();

                  for (Bone b : BoneFk.ancestorsTopDown(bone, skeleton)) {
                     BoneFk.mulLocal(accum, b);
                  }

                  Vector3f end = RigGeometry.farEnd(bone);
                  if (end == null) {
                     end = new Vector3f(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
                  }

                  sum = sum.add(toWorld(toWorld, drawn, accum.transformPosition(end)));
                  if (torso == null) {
                     torso = BoneFk.orthonormalRotation(accum, new Quaternionf());
                  }
                  break;
               }
            }
         }

         found.add(gripper);
      }
   }

   private static boolean firstThisTick(FaunaBase body, LimbRig rig) {
      if (rig.gripWatchTick == body.tickCount) {
         return false;
      } else {
         rig.gripWatchTick = body.tickCount;
         return true;
      }
   }

   private static void watchBody(FaunaBase body, Quaternionf turn, GripGeometry.Box box, float weight, boolean close, Vec3 drawn) {
      Vector3f nose = turn.transform(new Vector3f(0.0F, 0.0F, -1.0F));
      Vector3f back = turn.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      Vector3f boxUp = box.rotation().transform(new Vector3f(0.0F, 1.0F, 0.0F));
      LOG.debug(
         String.format(
            Locale.ROOT,
            "[GripWatch] t=%d at=(%.2f,%.2f,%.2f) yaw=%.1f nose=(%.2f,%.2f,%.2f) back=(%.2f,%.2f,%.2f) box=(%.2f,%.2f,%.2f) boxUp=(%.2f,%.2f,%.2f) weight=%.2f close=%b",
            body.tickCount,
            drawn.x,
            drawn.y,
            drawn.z,
            body.yBodyRot,
            nose.x,
            nose.y,
            nose.z,
            back.x,
            back.y,
            back.z,
            box.centre().x - drawn.x,
            box.centre().y - drawn.y,
            box.centre().z - drawn.z,
            boxUp.x,
            boxUp.y,
            boxUp.z,
            weight,
            close
         )
      );
   }

   private static void watchLimb(String name, Limb L, Vec3 hip, Vector3f target, Quaternionf turn, Vec3 drawn, Matrix4f toWorld) {
      Quaternionf inverse = new Quaternionf(turn).conjugate();
      Vector3f rel = inverse.transform(new Vector3f((float)(target.x - hip.x), (float)(target.y - hip.y), (float)(target.z - hip.z)));
      Vector3f hipBody = inverse.transform(
         new Vector3f((float)(hip.x - drawn.x), (float)(hip.y - drawn.y), (float)(hip.z - drawn.z))
      );
      Vec3 foot = toWorld(toWorld, drawn, L.solEnd);
      double straight = L.iKnee >= 0 ? ZLeg.longest(L.rHip, L.kneeJoint, L.mKnee, L.eFoot, L.hinge) : L.rHip.distance(L.mKnee) + L.mKnee.distance(L.eFoot);
      double scale = toWorld.getScale(new Vector3f()).x;
      Vec3 clip = toWorld(toWorld, drawn, L.eFoot);
      Vector3f clipBody = inverse.transform(
         new Vector3f((float)(clip.x - drawn.x), (float)(clip.y - drawn.y), (float)(clip.z - drawn.z))
      );
      LOG.debug(
         String.format(
            Locale.ROOT,
            "[GripWatch]   %s hip(body)=(%.2f,%.2f,%.2f) clipfoot(body)=(%.2f,%.2f,%.2f) target-hip(body)=(%.2f,%.2f,%.2f) dist=%.2f leg=%.2f miss=%.2f",
            name,
            hipBody.x,
            hipBody.y,
            -hipBody.z,
            clipBody.x,
            clipBody.y,
            -clipBody.z,
            rel.x,
            rel.y,
            -rel.z,
            rel.length(),
            straight * scale,
            foot.distanceTo(new Vec3(target.x, target.y, target.z))
         )
      );
   }

   private static Vec3 toWorld(Matrix4f toWorld, Vec3 drawn, Vector3f model) {
      Vector3f v = toWorld.transformPosition(new Vector3f(model));
      return new Vec3(v.x() + drawn.x, v.y() + drawn.y, v.z() + drawn.z);
   }

   private static Vector3f toModelPoint(Matrix4f toModel, Vec3 drawn, Vec3 world, Vector3f dest) {
      return toModel.transformPosition(
         dest.set((float)(world.x - drawn.x), (float)(world.y - drawn.y), (float)(world.z - drawn.z))
      );
   }
}
