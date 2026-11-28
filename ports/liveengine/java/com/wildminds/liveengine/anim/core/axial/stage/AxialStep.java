package com.wildminds.liveengine.anim.core.axial.stage;

import java.util.List;
import java.util.function.UnaryOperator;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.axial.AxialChain;
import com.wildminds.liveengine.anim.core.axial.AxialSpec;
import com.wildminds.liveengine.anim.core.math.Box;
import com.wildminds.liveengine.anim.core.math.GameMath;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.RigWrite;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.core.world.Penetration;
import com.wildminds.liveengine.anim.core.world.TargetLift;

final class AxialStep {
   private AxialStep() {
   }

   static void solve(
      AxialHost host,
      Skeleton skeleton,
      RigWrite write,
      AxialSpec axial,
      float partialTick,
      Matrix4f toWorld,
      Vec3 drawn,
      String root,
      AxialBranch b,
      ChainForce force,
      boolean due,
      int stale,
      double scale,
      Matrix4f toModel
   ) {
      boolean asleep = host.creature() && host.asleep();
      int tick = host.tick();
      Bone[] bones = b.bones;
      Vec3[] animated = b.animated;
      Matrix4f[] parents = b.parents;
      AxialGeometry.fk(skeleton, bones, animated, parents);
      Vec3 loneTip = b.tipRest == null ? null : loneTip(b, parents[0], bones[0]);
      AxialChain chain = b.chain;
      if (b.scaledFor != scale) {
         b.scaled = b.params.scaled(scale);
         b.scaledFor = scale;
      }

      AxialChain.Params params = b.scaled;
      boolean headLed = params.headLed() && bones.length >= 2;
      Bone headBone = bones[bones.length - 1];
      Quaternionf headTarget = headLed ? new Quaternionf(BoneFk.orthonormalRotation(parents[bones.length - 1])).mul(BoneFk.localQuat(headBone)) : null;
      if (host.creature() && b.rodeTick != tick && b.steppedTick != Integer.MIN_VALUE && tick - b.steppedTick <= stale) {
         b.rodeTick = tick;
         UnaryOperator<Vec3> ground = host.groundRide();
         if (ground != null) {
            UnaryOperator<Vec3> before = b.ride;
            b.ride = before == null ? ground : p -> ground.apply(before.apply(p));
         }
      }

      if (b.steppedTick != tick && due && force != ChainForce.FREEZE) {
         long stepClock = host.clockStart();
         if (b.ride != null) {
            UnaryOperator<Vec3> ride = b.ride;
            chain.ride(ride);
            if (b.worldAtStep != null) {
               for (int i = 0; i < b.worldAtStep.length; i++) {
                  b.worldAtStep[i] = ride.apply(b.worldAtStep[i]);
               }
            }

            b.ride = null;
         }

         Vec3[] world = new Vec3[bones.length];

         for (int i = 0; i < bones.length; i++) {
            world[i] = AxialGeometry.toWorld(toWorld, drawn, animated[i]);
         }

         int sinceStep = b.steppedTick == Integer.MIN_VALUE ? 1 : tick - b.steppedTick;
         chain.spans(Math.min(sinceStep, stale), sinceStep > stale);
         b.steppedTick = tick;
         b.prevStepTime = b.stepTime;
         b.stepTime = tick + partialTick;
         boolean slack = asleep || force == ChainForce.SLACK;
         double want = slack ? params.asleepFactor() : 1.0;
         b.muscle = b.muscle + (want - b.muscle) * 0.1;
         b.asleep = b.asleep + ((asleep ? 1.0 : 0.0) - b.asleep) * 0.1;

         double muscle = switch (force) {
            case ROPE -> 0.0;
            case STIFF -> 1000000.0;
            default -> b.muscle;
         };
         double[] radii = new double[chain.total()];

         for (int i = 0; i < chain.total(); i++) {
            radii[i] = params.radiusAt(i);
            if (!b.radiusAuthored && i < bones.length) {
               Double width = host.partWidth(b.names.get(i));
               if (width != null) {
                  radii[i] = width * 0.5 * scale;
               }
            }
         }

         double window = 0.0;

         for (int ix = 1; ix < bones.length; ix++) {
            window = Math.max(window, world[ix].distanceTo(world[ix - 1]));
         }

         if (loneTip != null) {
            window = Math.max(window, world[0].distanceTo(AxialGeometry.toWorld(toWorld, drawn, loneTip)));
         }

         double widest = 0.0;

         for (double r : radii) {
            widest = Math.max(widest, r);
         }

         Box span = new Box(world[0], world[0]);

         for (Vec3 at : world) {
            span = span.minmax(new Box(at, at));
         }

         if (chain.primed()) {
            for (int ix = 0; ix < chain.total(); ix++) {
               Vec3 at = chain.worldPoint(ix);
               span = span.minmax(new Box(at, at));
            }
         }

         b.blocks.begin(span.inflate(window + 2.0 * widest + 0.75 + 1.0));
         if (host.y() != b.contextY || host.descending() != b.contextDescending) {
            b.gathers.invalidateContextual();
            b.liftGathers.invalidateContextual();
            b.contextY = host.y();
            b.contextDescending = host.descending();
         }

         b.liftPrev = b.lift;
         if (headLed && host.creature()) {
            AxialSpec.Lift lift = b.liftSpec;
            double needed = 0.0;
            double speed = Math.hypot(host.x() - host.xo(), host.z() - host.zo());
            double moving = host.flying() ? 0.0 : Math.min(1.0, speed / 0.1);
            Vec3 axis = TargetLift.axis(world);
            if (moving > 0.0 && axis != null) {
               double reach = 0.0;

               for (int ix = 1; ix < bones.length; ix++) {
                  reach += world[ix].distanceTo(world[ix - 1]);
               }

               Vec3 flatLead = new Vec3(host.x() - host.xo(), 0.0, host.z() - host.zo()).scale(lift.leadTicks());
               Vec3 lead = flatLead.add(0.0, -flatLead.horizontalDistance() * Math.tan(host.terrainPitchRadians()), 0.0);
               Box region = new Box(world[0], world[0]).inflate(reach + radii[0] + lift.clear()).expandTowards(lead);
               List<Box> boxes = b.liftBoxes;
               boxes.clear();

               for (Box box : b.liftGathers.boxes(0, region, b.blocks)) {
                  if (box.intersects(region)) {
                     boxes.add(box);
                  }
               }

               needed = moving * lift.share() * TargetLift.lift(world, radii, boxes, lead, Math.toRadians(lift.maxDeg()), lift.clear(), lift.ease());
            }

            b.lift = b.lift + (needed - b.lift) * (needed > b.lift ? lift.rise() : lift.fall());
            if (b.lift > 1.0E-6 && axis != null) {
               world = TargetLift.arced(world, axis, b.lift, lift.ease());
            }
         }

         double[] support = new double[chain.total()];

         for (int ix = 0; ix < chain.total(); ix++) {
            Vec3 at = chain.primed() ? chain.worldPoint(ix) : world[Math.min(ix, bones.length - 1)];
            support[ix] = b.trunk ? Double.NaN : host.chainSupport(at.x, at.z, at.y, 1.0);
         }

         Vec3[] carried = null;
         if (headLed) {
            if (b.worldAtStep != null && b.worldAtStep.length == bones.length) {
               carried = b.worldAtStep;
            }
         } else if (b.animatedAtStep != null && b.animatedAtStep.length == bones.length) {
            carried = new Vec3[bones.length];

            for (int ix = 0; ix < bones.length; ix++) {
               carried[ix] = AxialGeometry.toWorld(toWorld, drawn, b.animatedAtStep[ix]);
            }
         }

         b.animatedAtStep = (Vec3[])animated.clone();
         b.worldAtStep = (Vec3[])world.clone();
         boolean grounded = host.grounded();
         double bodySpeed = grounded
            ? 0.0
            : Math.sqrt(
               (host.x() - host.xo()) * (host.x() - host.xo())
                  + (host.y() - host.yo()) * (host.y() - host.yo())
                  + (host.z() - host.zo()) * (host.z() - host.zo())
            );
         double fullSpeed = params.flowSpeed() > 0.0 ? params.flowSpeed() : host.flowSpeed();
         Box bodyBox = !headLed && host.creature() ? host.box().deflate(0.1) : null;
         boolean[] bodyOwn = new boolean[chain.total()];
         if (bodyBox != null) {
            for (int ix = 0; ix < chain.total(); ix++) {
               Vec3 at = world[Math.min(ix, bones.length - 1)];
               bodyOwn[ix] = Penetration.sideways(at, radii[ix], bodyBox).lengthSqr() > 0.0;
            }
         }

         AxialChain.World blocks = b.trunk ? AxialChain.World.NONE : AxialWorld.of(b, bodyBox, bodyOwn, radii);
         boolean aquatic = host.creature() && host.aquatic();
         double flow = bodySpeed / (aquatic ? host.waterTopSpeed() : fullSpeed);
         Vec3[] targets = world;
         Vec3[] carriedTargets = carried;
         if (loneTip != null) {
            targets = new Vec3[]{world[0], AxialGeometry.toWorld(toWorld, drawn, loneTip)};
            carriedTargets = carried != null && b.tipAtStep != null ? new Vec3[]{carried[0], AxialGeometry.toWorld(toWorld, drawn, b.tipAtStep)} : null;
            b.tipAtStep = loneTip;
         }

         double[] turn = params.twistLimit() != null ? turns(skeleton, root, b, toWorld, targets, chain.total()) : null;
         chain.step(
            (Vec3[])targets.clone(),
            carriedTargets == null ? null : (Vec3[])carriedTargets.clone(),
            support,
            blocks,
            params,
            muscle,
            flow,
            radii,
            aquatic ? b.water : null,
            aquatic ? (centre, r) -> host.submerged(centre, r) : null,
            turn,
            b.air != null && !grounded && !aquatic ? b.air : null,
            aquatic ? null : host.breeze()
         );
         if (headLed) {
            AxialHead.step(host, axial, partialTick, b, headTarget, toWorld, chain.anchored());
         }

         if (host.watching()) {
            double[] inside = new double[chain.total()];

            for (int ix = 0; ix < chain.total(); ix++) {
               Vec3 at = chain.worldPoint(ix);
               double r = chain.radius(ix);
               inside[ix] = Penetration.sphereDepth(at, r, AxialWorld.boxes(b.blocks, b.gathers, ix, Penetration.sphereQuery(at, r)));
            }

            double clipMax = 0.0;
            if (carried != null) {
               for (int ix = 0; ix < bones.length; ix++) {
                  clipMax = Math.max(clipMax, carried[ix].distanceTo(world[ix]));
               }
            }

            host.sample(b.key, chain, params, inside, clipMax);
         }

         host.clockEnd(AxialHost.Clock.STEP, stepClock);
      }

      float blend = 1.0F;
      if (!Double.isNaN(b.prevStepTime) && b.stepTime > b.prevStepTime) {
         double now = tick + partialTick;
         blend = (float)Math.max(0.0, Math.min(1.0, (now - b.stepTime) / (b.stepTime - b.prevStepTime)));
      }

      if (headLed && (b.lift > 1.0E-6 || b.liftPrev > 1.0E-6)) {
         AxialGeometry.arcPose(animated, GameMath.lerp((double)blend, b.liftPrev, b.lift), b.liftSpec.ease(), toWorld, toModel, drawn);
      }

      Vec3[] corrected = b.corrected;
      Vector3f off = new Vector3f();
      double drawnNow = tick + partialTick;
      double easeTicks = 8.0 * (b.asleep < 0.001 ? 0.0 : b.asleep);
      float ease = !(easeTicks <= 0.0) && !Double.isNaN(b.drawnTime) && b.drawn != null
         ? (float)(1.0 - Math.exp(-Math.max(0.0, drawnNow - b.drawnTime) / easeTicks))
         : 1.0F;
      if (b.drawn == null) {
         b.drawn = new Vector3f[bones.length + 1];

         for (int ix = 0; ix < b.drawn.length; ix++) {
            b.drawn[ix] = new Vector3f();
         }
      }

      b.drawnTime = drawnNow;

      for (int ix = 0; ix < bones.length; ix++) {
         chain.offset(ix, blend, off);
         if (ease >= 1.0F) {
            b.drawn[ix].set(off);
         } else {
            off.set(b.drawn[ix].lerp(off, ease));
         }

         toModel.transformDirection(off);
         Vec3 a = animated[ix];
         corrected[ix] = new Vec3(a.x + off.x, a.y + off.y, a.z + off.z);
      }

      Vec3 last = animated[bones.length - 1];
      Vec3 tipAnimated;
      double tipModel;
      if (loneTip != null) {
         tipAnimated = loneTip;
         tipModel = loneTip.distanceTo(last);
      } else {
         Vec3 dir = last.subtract(animated[bones.length - 2]);
         double len = dir.length();
         tipModel = (params.tip() > 0.0 ? params.tip() : len * scale) / Math.max(scale, 1.0E-6);
         tipAnimated = len < 1.0E-9 ? last : last.add(dir.scale(tipModel / len));
      }

      chain.offset(bones.length, blend, off);
      if (ease >= 1.0F) {
         b.drawn[bones.length].set(off);
      } else {
         off.set(b.drawn[bones.length].lerp(off, ease));
      }

      toModel.transformDirection(off);
      corrected[bones.length] = new Vec3(tipAnimated.x + off.x, tipAnimated.y + off.y, tipAnimated.z + off.z);
      Vec3[] posed = b.posed;
      System.arraycopy(animated, 0, posed, 0, bones.length);
      posed[bones.length] = tipAnimated;
      chain.holdDrawn((Vec3[])posed.clone(), corrected, params);
      Vec3[] current = b.current;
      boolean headLocked = headLed && chain.anchored();
      int lastAimed = headLocked ? bones.length - 2 : bones.length - 1;
      Quaternionf headDrawn = headLocked ? AxialHead.pose(host, axial, partialTick, b, headTarget, toWorld, blend) : null;
      long aimClock = host.clockStart();
      float twistSign = params.twistLimit() == null ? 0.0F : Math.signum(toWorld.get3x3(new Matrix3f()).determinant());

      for (int ix = 0; ix <= lastAimed; ix++) {
         AxialGeometry.fkFrom(b.ancestors, b.anc, bones, Math.max(0, ix - 1), Math.min(ix + 1, bones.length - 1), current, parents);
         Vec3 childNow;
         if (ix + 1 < bones.length) {
            childNow = current[ix + 1];
         } else if (loneTip != null) {
            childNow = loneTip(b, parents[0], bones[0]);
         } else {
            Vec3 lastNow = current[ix].subtract(current[ix - 1]);
            double lenNow = lastNow.length();
            childNow = lenNow < 1.0E-9 ? current[ix].add(0.0, 0.0, tipModel) : current[ix].add(lastNow.scale(tipModel / lenNow));
         }

         double twist = chain.twist(ix + 1, blend) * twistSign;
         AxialGeometry.aim(bones[ix], parents[ix], current[ix], childNow, corrected[ix + 1], twist);
         AxialStage.capture(write, bones[ix].getName());
      }

      if (headLocked) {
         AxialGeometry.fkFrom(b.ancestors, b.anc, bones, Math.max(0, bones.length - 2), bones.length - 1, current, parents);
         BoneFk.lockWorldOrientation(headBone, parents[bones.length - 1], headDrawn);
         AxialStage.capture(write, headBone.getName());
      }

      host.clockEnd(AxialHost.Clock.AIM, aimClock);
   }

   private static double[] turns(Skeleton skeleton, String rootBone, AxialBranch b, Matrix4f toWorld, Vec3[] targets, int total) {
      Quaternionf now = BoneFk.orthonormalRotation(toWorld);
      Matrix4f root = rootMatrix(skeleton, rootBone);
      if (root != null) {
         now.mul(BoneFk.orthonormalRotation(root));
      }

      Quaternionf before = b.bodyBefore;
      b.bodyBefore = now;
      double[] out = new double[total];
      if (before == null) {
         return out;
      } else {
         Quaternionf d = new Quaternionf(now).mul(new Quaternionf(before).conjugate());
         if (d.w < 0.0F) {
            d.set(-d.x, -d.y, -d.z, -d.w);
         }

         for (int j = 1; j < total; j++) {
            Vec3 from = targets[Math.min(j - 1, targets.length - 1)];
            Vec3 to = targets[Math.min(j, targets.length - 1)];
            if (j >= targets.length && targets.length >= 2) {
               from = targets[targets.length - 2];
               to = targets[targets.length - 1];
            }

            Vec3 axis = to.subtract(from);
            double len = axis.length();
            if (!(len < 1.0E-9)) {
               double along = (d.x * axis.x + d.y * axis.y + d.z * axis.z) / len;
               out[j] = 2.0 * Math.atan2(along, d.w);
            }
         }

         return out;
      }
   }

   private static Matrix4f rootMatrix(Skeleton skeleton, String root) {
      Bone bone = root == null ? null : skeleton.getBoneOrNull(root);
      if (bone == null) {
         return null;
      } else {
         Matrix4f accum = new Matrix4f();

         for (Bone a : BoneFk.ancestorsTopDown(bone, skeleton)) {
            BoneFk.mulLocal(accum, a);
         }

         return accum;
      }
   }

   private static Vec3 loneTip(AxialBranch b, Matrix4f parent, Bone bone) {
      Vector3f tip = BoneFk.mulLocal(parent, bone, new Matrix4f()).transformPosition(b.tipRest, new Vector3f());
      return new Vec3(tip.x(), tip.y(), tip.z());
   }
}
