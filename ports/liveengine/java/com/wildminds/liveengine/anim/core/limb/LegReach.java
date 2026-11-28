package com.wildminds.liveengine.anim.core.limb;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.math.Trig;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class LegReach {
   private static int lastLogTick = -1;
   public static final LimbTrace UNARMED = new LimbTrace();
   private static final Quaternionf HINGE_Q = new Quaternionf();
   private static volatile int configEpoch;

   private LegReach() {
   }

   private static GaitSpec active(GaitSpec own, Map<String, GaitSpec> gaits, Map<String, Double> weights) {
      if (!gaits.isEmpty() && !weights.isEmpty()) {
         List<GaitSpec> mix = new ArrayList<>();
         List<Double> w = new ArrayList<>();
         double named = 0.0;

         for (Entry<String, Double> e : weights.entrySet()) {
            GaitSpec g = gaits.get(e.getKey());
            if (g != null) {
               mix.add(g);
               w.add(e.getValue());
               named += e.getValue();
            }
         }

         if (mix.isEmpty()) {
            return own;
         } else {
            if (named < 1.0) {
               mix.add(own);
               w.add(1.0 - named);
            }

            return GaitSpec.blend(mix, w);
         }
      } else {
         return own;
      }
   }

   public static void invalidate() {
      configEpoch++;
   }

   private static double bodyCeiling(LegBody body, LimbRig rig) {
      Stand foot = body.stand();
      if (rig.ceilingTick != body.tick()) {
         float reach = 0.0F;

         for (LimbDef l : rig.defs) {
            reach = Math.max(reach, l.reachUp());
         }

         double top = foot.y() + foot.height() - 0.01;
         double hit = foot.ground().overhead(foot.x(), foot.z(), top, reach + 1.0);
         rig.ceilingTick = body.tick();
         rig.ceiling = Double.isNaN(hit) ? Double.POSITIVE_INFINITY : hit;
      }

      return rig.ceiling;
   }

   public static void walk(LimbRig rig, Limb L, Attitude.Applied attitude, Map<String, float[]> bodyWrites) {
      forwardKinematics(rig, L, attitude, bodyWrites);
   }

   public static void resolve(LimbRig rig, Skeleton skeleton, List<LimbDef> defs, GaitSpec gait) {
      int epoch = configEpoch;
      if (rig.skeleton != skeleton || rig.defs != defs || rig.gaitSpec != gait || rig.epoch != epoch) {
         rig.resolve(skeleton, defs, gait);
         rig.epoch = epoch;
      }
   }

   public static List<String> apply(
      LegBody body, LimbRig rig, Skeleton skeleton, List<LimbDef> defs, GaitSpec gait, Vec3 drawn, Matrix4f modelToWorld, float partialTick
   ) {
      return apply(body, rig, skeleton, defs, gait, Map.of(), drawn, modelToWorld, partialTick);
   }

   public static List<String> apply(
      LegBody body,
      LimbRig rig,
      Skeleton skeleton,
      List<LimbDef> defs,
      GaitSpec gait,
      Map<String, GaitSpec> gaits,
      Vec3 drawn,
      Matrix4f modelToWorld,
      float partialTick
   ) {
      resolve(rig, skeleton, defs, gait);
      if (rig.gaitTick != body.tick()) {
         rig.active = active(gait, gaits, body.gaitWeights());
      }

      LegProbe probe = body.probe();
      Matrix4f toModel = rig.toModel.set(modelToWorld).invert();
      boolean log = LimbDebug.log && body.tick() % 20 == 0 && body.tick() != lastLogTick;
      if (log) {
         lastLogTick = body.tick();
         LimbDebug.say("[LegReach] id=%d limbs=%d transport=%s forceDelta=%.2f%n", body.id(), defs.size(), body.transport(), LimbDebug.forceDelta);
      }

      boolean steps = body.stepsAllowed();
      boolean striding = steps && body.stepsMoving();
      rig.limbsOff = body.limbsOff();
      double bodyCeiling = bodyCeiling(body, rig);
      Attitude.Applied attitude = body.attitude();
      Map<String, float[]> bodyWrites = body.bodyWrites();
      if (attitude != null && !attitude.bone().equals(rig.attitudeBone)) {
         rig.attitudeBone = attitude.bone();

         for (Limb limb : rig.limbs) {
            limb.iAttitude = -1;
            if (limb.ancestors != null) {
               for (int a = 0; a < limb.ancestors.size(); a++) {
                  if (limb.ancestors.get(a).getName().equals(rig.attitudeBone)) {
                     limb.iAttitude = a;
                     break;
                  }
               }
            }
         }
      }

      boolean tickFrame = rig.gaitTick != body.tick();
      boolean armed = rig.traceSink != null && tickFrame || probe.watching();
      if (tickFrame) {
         rig.liftSum = 0.0;
         rig.swaySum = 0.0;
         rig.strideSum = 0.0;
         rig.frontLiftSum = 0.0;
         rig.frontSwaySum = 0.0;
         rig.frontStrideSum = 0.0;
         rig.rearLiftSum = 0.0;
         rig.rearSwaySum = 0.0;
         rig.rearStrideSum = 0.0;
         rig.frontCount = 0;
         rig.rearCount = 0;
         rig.homeRightSum = 0.0;
         rig.homeForwardSum = 0.0;
         rig.standRightSum = 0.0;
         rig.standForwardSum = 0.0;
         rig.homeCount = 0;
         rig.standCount = 0;
         rig.impactFrontLeft = rig.impactFrontRight = rig.impactRearLeft = rig.impactRearRight = 0.0;
         rig.liftoffFrontLeft = rig.liftoffFrontRight = rig.liftoffRearLeft = rig.liftoffRearRight = 0.0;
      }

      for (int i : rig.plan.order) {
         solveLimb(body, rig, rig.limbs[i], attitude, bodyWrites, steps, striding, bodyCeiling, drawn, modelToWorld, toModel, partialTick, log, armed);
      }

      if (tickFrame) {
         rig.gaitTick = body.tick();
         int n = rig.limbs.length;
         double meanLift = n == 0 ? 0.0 : rig.liftSum / n;
         double meanSway = n == 0 ? 0.0 : rig.swaySum / n;
         double meanStride = n == 0 ? 0.0 : rig.strideSum / n;
         double fLift = rig.frontCount == 0 ? meanLift : rig.frontLiftSum / rig.frontCount;
         double fSway = rig.frontCount == 0 ? meanSway : rig.frontSwaySum / rig.frontCount;
         double fStride = rig.frontCount == 0 ? meanStride : rig.frontStrideSum / rig.frontCount;
         double rLift = rig.rearCount == 0 ? meanLift : rig.rearLiftSum / rig.rearCount;
         double rSway = rig.rearCount == 0 ? meanSway : rig.rearSwaySum / rig.rearCount;
         double rStride = rig.rearCount == 0 ? meanStride : rig.rearStrideSum / rig.rearCount;
         boolean stands = rig.homeCount > 0 && rig.standCount > 0;
         double supportRight = stands ? rig.standRightSum / rig.standCount - rig.homeRightSum / rig.homeCount : 0.0;
         double supportForward = stands ? rig.standForwardSum / rig.standCount - rig.homeForwardSum / rig.homeCount : 0.0;
         rig.gait = n == 0
            ? LegGait.NONE
            : new LegGait(
               meanLift,
               meanSway,
               meanStride,
               fLift,
               fSway,
               fStride,
               rLift,
               rSway,
               rStride,
               supportRight,
               supportForward,
               rig.impactFrontLeft,
               rig.impactFrontRight,
               rig.impactRearLeft,
               rig.impactRearRight,
               rig.liftoffFrontLeft,
               rig.liftoffFrontRight,
               rig.liftoffRearLeft,
               rig.liftoffRearRight
            );
      }

      if (tickFrame && probe.watching()) {
         probe.sample(rig);
      }

      if (rig.traceSink != null && tickFrame) {
         Consumer<String> sink = rig.traceSink;
         rig.traceSink = null;
         sink.accept(probe.snapshot(rig));
      }

      return rig.touched;
   }

   private static Vec3 standingAim(FootStep step, GaitSpec gait, Vec3 led, double travel, Vec3 pivot, double yawRate, Vec3 vel, double swingFloor) {
      boolean flying = step.mode == FootStep.Mode.PACED;
      Vec3 from = flying ? step.start : step.pin;
      double left = flying ? 1.0 - step.progress : 1.0;
      Vec3 aim = led;

      for (int i = 0; i < 2; i++) {
         double ticks = left * FootStep.swingTicks(gait, FootStep.horizontal(from, aim), travel, swingFloor);
         aim = carried(led, pivot, yawRate, vel, ticks);
      }

      return aim;
   }

   static double swingFloor(int floor, double trailCap, double travel) {
      return floor > 0 && !(travel < 1.0E-6) ? Math.min((double)floor, Math.max(1.0, 0.4 * trailCap / travel)) : floor;
   }

   private static Vec3 carried(Vec3 p, Vec3 pivot, double yawRate, Vec3 vel, double ticks) {
      double a = yawRate * ticks;
      double c = Math.cos(a);
      double s = Math.sin(a);
      double x = p.x - pivot.x;
      double z = p.z - pivot.z;
      return new Vec3(pivot.x + x * c - z * s + vel.x * ticks, p.y, pivot.z + x * s + z * c + vel.z * ticks);
   }

   private static void placeFoot(
      LegBody body,
      LimbRig rig,
      Limb L,
      LimbTrace tr,
      Vec3 clipWorld,
      Vec3 bodyWorld,
      Vec3 drawn,
      Vec3 hip,
      Vec3 lag,
      double straight,
      boolean steps,
      boolean striding,
      double bodyCeiling,
      boolean armed
   ) {
      Stand foot = body.stand();
      double hipY = hip.y;
      LimbDef limb = L.def;
      LimbState st = L.st;
      GaitSpec gait = rig.active;
      int tick = body.tick();
      boolean stale = st.tick != Integer.MIN_VALUE && tick - st.tick > 2;
      st.tick = tick;
      st.footTargetO = st.footTarget;
      UnaryOperator<Vec3> groundRide = foot.ride();
      if (groundRide != null) {
         st.ride(groundRide);
      }

      Vec3 was = foot.groundOld();
      if (stale) {
         st.groundY = Double.NaN;
         st.footTargetO = null;
         st.step.release();
         st.releasePivot = null;
         st.liftedAbove = Double.NaN;
         st.homePrev = null;
         st.plant.clear();
         st.swingGround = Double.NaN;
      }

      double clipAbove = clipWorld.y - drawn.y;
      if (LimbDebug.forceDelta != 0.0F) {
         st.footTarget = bodyWorld.add(0.0, LimbDebug.forceDelta, 0.0);
         st.footTargetO = st.footTarget;
         st.correction = new Vec3(0.0, LimbDebug.forceDelta, 0.0);
         st.groundY = drawn.y + LimbDebug.forceDelta;
         st.plant.clear();
         st.planted = false;
      } else {
         double vx = foot.x() - was.x;
         double vz = foot.z() - was.z;
         double speed = Math.hypot(vx, vz);
         boolean still = Math.hypot(speed, foot.y() - was.y) < 0.01;
         boolean standing = still || steps;
         boolean off = rig.limbsOff.contains(limb.name());
         boolean reach = limb.reach() && !off && foot.reaches();
         FootPlant plant = st.plant;
         boolean clipSteps = reach && body.clipSteps() && LimbDebug.plant != LimbDebug.Plant.OFF;
         plant.clip(clipAbove, clipSteps);
         plant.twist(hip.x, hip.z, Math.toRadians(40.0));
         if (clipSteps && !standing && st.step.pin != null && !plant.planted()) {
            plant.adopt(st.step.pin);
         }

         boolean plantable = reach && !standing && LimbDebug.plant != LimbDebug.Plant.OFF || clipSteps && plant.planted() && standing;
         Vec3 homeVel = st.homePrev == null ? Vec3.ZERO : new Vec3(bodyWorld.x - st.homePrev.x, 0.0, bodyWorld.z - st.homePrev.z);
         st.homePrev = bodyWorld;
         boolean held = plant.begin(clipWorld, bodyWorld, foot.x(), foot.z(), was.x, was.z, foot.yaw(), plantable, 0.5 * straight, homeVel, lag.x, lag.z);
         Vec3 at = held ? plant.pin : bodyWorld;
         double tiltPitch = body.terrainPitch();
         double tiltRoll = body.terrainRoll();
         double yawRad = Math.toRadians(foot.yaw());
         double dxHome = at.x - foot.x();
         double dzHome = at.z - foot.z();
         double forward = dxHome * -Math.sin(yawRad) + dzHome * Math.cos(yawRad);
         double right = dxHome * -Math.cos(yawRad) + dzHome * -Math.sin(yawRad);
         double tilt = forward * Math.tan(-tiltPitch) + right * Math.tan(tiltRoll);
         double fromY = Math.min(drawn.y + foot.height() * 0.5 + tilt, bodyCeiling - 0.01);
         if (reach && !Double.isNaN(st.groundY)) {
            double over = st.groundY + 1.1 + (held ? 0.0 : Math.hypot(homeVel.x, homeVel.z));
            fromY = Math.max(fromY, Math.min(over, drawn.y + limb.reachUp()));
            fromY = Math.min(fromY, bodyCeiling - 0.01);
         }

         double upMax = drawn.y + limb.reachUp() - fromY;
         double down = fromY - (Math.min(drawn.y, hipY) + limb.reachDown());
         tr.tilt = tilt;
         tr.tiltPitch = tiltPitch;
         tr.tiltRoll = tiltRoll;
         double groundHome = Double.NaN;
         tr.rayFrom = fromY;
         tr.rayDown = down;
         tr.upMax = upMax;
         tr.ceiling = bodyCeiling;
         tr.buried = armed && reach && foot.ground().inside(at.x, fromY - 0.01, at.z);
         if (reach) {
            long clock = body.probe().clockStart();
            groundHome = held ? foot.ground().probe(at.x, at.z, fromY, upMax, down) : foot.ground().probe(bodyWorld.x, bodyWorld.z, fromY, upMax, down);
            body.probe().clockEnd(clock);
         }

         double reachTarget = Double.isNaN(groundHome) ? bodyWorld.y - clipAbove : groundHome;
         FootStep step = st.step;
         step.tickClocks();
         if (st.impactAge < 1048576) {
            st.impactAge++;
         }

         if (st.liftoffAge < 1048576) {
            st.liftoffAge++;
         }

         Vec3 bodyVel = new Vec3(foot.x() - was.x, foot.y() - was.y, foot.z() - was.z);
         double yawDeltaRad = Math.toRadians(Trig.wrapDegrees(foot.yaw() - foot.yawO()));
         if (striding) {
            step.carry(bodyVel, yawDeltaRad, foot.position());
         }

         tr.groundHome = groundHome;
         tr.clipAbove = clipAbove;
         tr.steps = steps;
         tr.why = FootStep.Trigger.NONE;
         tr.pairFree = true;
         tr.supported = true;
         tr.triggerRadius = Double.NaN;
         tr.release = Double.NaN;
         double clipLift = gait.clipLift();
         boolean lifted = clipLift > 0.0 && step.pin != null && clipAbove - st.pinAbove > clipLift;
         if (lifted) {
            st.liftedAbove = st.pinAbove;
         }

         boolean aloft = clipLift > 0.0 && !Double.isNaN(st.liftedAbove) && clipAbove - st.liftedAbove > 0.5 * clipLift;
         if (!aloft || !steps || !standing) {
            st.liftedAbove = Double.NaN;
         }

         tr.lifted = lifted;
         tr.aloft = aloft;
         tr.pinAbove = st.pinAbove;
         tr.liftedAbove = st.liftedAbove;
         boolean pinnedEligible = steps || clipSteps && plant.planted() && standing;
         boolean pinned = pinnedEligible && standing && !lifted && !aloft && !off;
         if (!pinned && step.pin != null) {
            if (still) {
               st.releasePivot = st.footTarget;
               st.releaseTick = tick;
            } else {
               st.releasePivot = null;
            }

            step.release();
         }

         Vec3 pivotTarget;
         if (pinned) {
            if (step.pin == null) {
               double g = Double.isNaN(st.groundY) ? reachTarget : st.groundY;
               double px = plant.x(bodyWorld);
               double pz = plant.z(bodyWorld);
               if (!plant.planted() && st.releasePivot != null && st.footTarget != null) {
                  px = st.footTarget.x;
                  pz = st.footTarget.z;
               }

               step.place(new Vec3(px, g, pz));
               plant.clear();
               st.pinAbove = clipAbove;
               st.releasePivot = null;
            }

            double zone = limb.zone();
            double drop = hipY - bodyWorld.y;
            double reachRadius = Math.max(zone, HingeLeg.reach(straight, drop));
            double leadReach = Math.max(reachRadius, HingeLeg.reach(straight, drop * 0.5));
            double travel = Math.hypot(homeVel.x, homeVel.z);
            double ux = travel < 1.0E-6 ? 0.0 : homeVel.x / travel;
            double uz = travel < 1.0E-6 ? 0.0 : homeVel.z / travel;
            double floor = gait.strideFloor() * reachRadius;
            double trailMax = Math.min(reachRadius, Math.max(floor, FootStep.along(bodyWorld.x - hip.x, bodyWorld.z - hip.z, -ux, -uz, reachRadius)));
            double leadMax = Math.min(leadReach, Math.max(floor, FootStep.along(bodyWorld.x - hip.x, bodyWorld.z - hip.z, ux, uz, leadReach)));
            double trailCap = gait.strideShare() * trailMax;
            double turnLead = striding ? 0.0 : Math.min(travel * gait.turnTicks() / 2.0, gait.strideShare() * leadMax);
            double swingFloor = swingFloor(striding ? gait.stridingSwingMin() : gait.standingSwingMin(), trailCap, travel);
            double trailFloor = striding ? 0.0 : Math.max(0.0, travel * swingFloor - turnLead);
            double radius = striding ? Math.min(zone, trailCap / gait.leashShare()) : Math.max(trailFloor, zone + speed * gait.triggerTicks() - turnLead);
            double shortfall = striding ? Math.max(0.0, Math.min(zone, gait.strideShare() * reachRadius) - radius) : 0.0;
            double half = Math.min(FootStep.half(gait, reachRadius, leadReach, speed) + shortfall, gait.strideShare() * leadMax);
            double leash = striding ? FootStep.strideLeash(gait, zone, radius, half, trailCap) : Math.max(radius, FootStep.leash(gait, zone) - turnLead);
            tr.reach = reachRadius;
            tr.half = half;
            tr.striding = striding;
            tr.aheadOf = striding ? half : turnLead;
            tr.trailMax = trailMax;
            tr.leadMax = leadMax;
            tr.straight = straight;
            Vec3 led = new Vec3(bodyWorld.x + ux * turnLead, bodyWorld.y, bodyWorld.z + uz * turnLead);
            Vec3 aim = striding
               ? FootStep.ahead(bodyWorld, homeVel, half)
               : standingAim(step, gait, led, travel, foot.position(), yawDeltaRad, bodyVel, swingFloor);
            boolean inward = !Float.isNaN(limb.reachIn());
            if (inward) {
               aim = FootStep.outside(aim, bodyWorld, foot.x(), foot.z(), yawRad, limb.reachIn());
            }

            double arc = gait.liftShare() * straight;
            if (step.mode == FootStep.Mode.PINNED) {
               boolean supported = true;
               if (reach) {
                  double g = foot.ground().column(step.pin.x, step.pin.z, step.pin.y + 0.1, 0.2);
                  supported = !Double.isNaN(g) && Math.abs(g - step.pin.y) <= 0.1;
               }

               boolean adjacentDown = striding ? rig.plan.down(L.index, rig.steps) : rig.plan.pairDown(L.index, rig.steps);
               boolean adjacentRested = striding ? rig.plan.rested(L.index, rig.steps) : rig.plan.pairRested(L.index, rig.steps);
               boolean asked = rig.turns.asked(L.index);
               double turnRadius = asked ? radius * 0.35 : radius;
               FootStep.Trigger why = !striding
                  ? step.trigger(led, turnLead + turnRadius, turnLead + leash, supported, adjacentDown, adjacentRested, rig.plan.pairLetGo(L.index, rig.steps))
                  : step.stray(bodyWorld, homeVel, turnRadius, leash, supported, adjacentDown, adjacentRested && rig.plan.pairHalfway(L.index, rig.steps));
               if (why == FootStep.Trigger.NONE && supported && inward && FootStep.inside(step.pin, bodyWorld, foot.x(), foot.z(), yawRad) > limb.reachIn()) {
                  why = FootStep.Trigger.LEASH;
               }

               if (why != FootStep.Trigger.NONE
                  && why != FootStep.Trigger.SUPPORT
                  && !rig.turns.allows(L.index, rig.plan, rig.steps, pairHeld(rig, L.index), why == FootStep.Trigger.LEASH)) {
                  why = FootStep.Trigger.NONE;
               }

               if (why == FootStep.Trigger.NONE && asked && FootStep.horizontal(step.pin, standing && !striding ? led : bodyWorld) < turnLead + turnRadius) {
                  rig.turns.pass(L.index, rig.plan);
               }

               Vec3 landing = why == FootStep.Trigger.NONE ? null : landing(body, reach, aim, clipAbove, fromY, upMax, down);
               if (landing != null) {
                  step.begin(landing, why);
                  st.liftoff = gait.impact() * (arc > 0.0 ? gait.lift(arc, FootStep.horizontal(step.start, landing), straight) / arc : 1.0);
                  st.liftoffAge = 0;
                  rig.turns.stepped(L.index, rig.plan);
               } else {
                  step.hold();
               }

               tr.why = why;
               tr.pairFree = adjacentDown && adjacentRested;
               tr.supported = supported;
               tr.triggerRadius = radius;
            } else {
               Vec3 landing = landing(body, reach, aim, clipAbove, fromY, upMax, down);
               if (landing != null) {
                  step.retarget(landing, Smoothing.on ? gait.landingRate() : 1.0);
               }

               double stepArc = gait.lift(arc, FootStep.horizontal(step.start, step.target), straight);
               boolean landed = swingFloor > 0.0 ? step.advance(gait, stepArc, homeVel.length(), swingFloor) : step.advance(gait, stepArc, homeVel.length());
               if (landed) {
                  st.pinAbove = clipAbove;
                  st.impact = gait.impact() * (arc > 0.0 ? stepArc / arc : 1.0);
                  st.impactAge = 0;
               }
            }

            pivotTarget = new Vec3(step.sole.x, step.sole.y + st.pinAbove + step.lift, step.sole.z);
            int fade = gait.impactTicks();
            double pulse = st.impactAge < fade ? st.impact * (1.0 - (double)st.impactAge / fade) : 0.0;
            double push = st.liftoffAge < fade ? st.liftoff * (1.0 - (double)st.liftoffAge / fade) : 0.0;
            if (pulse > 0.0 || push > 0.0) {
               boolean front = rig.plan.isFront(L.index);
               boolean onRight = right > 0.0;
               if (front && onRight) {
                  rig.impactFrontRight = Math.max(rig.impactFrontRight, pulse);
                  rig.liftoffFrontRight = Math.max(rig.liftoffFrontRight, push);
               } else if (front) {
                  rig.impactFrontLeft = Math.max(rig.impactFrontLeft, pulse);
                  rig.liftoffFrontLeft = Math.max(rig.liftoffFrontLeft, push);
               } else if (onRight) {
                  rig.impactRearRight = Math.max(rig.impactRearRight, pulse);
                  rig.liftoffRearRight = Math.max(rig.liftoffRearRight, push);
               } else {
                  rig.impactRearLeft = Math.max(rig.impactRearLeft, pulse);
                  rig.liftoffRearLeft = Math.max(rig.liftoffRearLeft, push);
               }
            }

            st.groundY = step.sole.y;
            tr.pin = step.pin;
            tr.homeDist = FootStep.horizontal(step.pin, bodyWorld);
            tr.mode = step.mode;
            tr.stepTarget = step.mode == FootStep.Mode.PACED ? step.target : null;
            tr.stepProgress = step.progress;
            rig.homeRightSum += right;
            rig.homeForwardSum += forward;
            rig.homeCount++;
            if (step.grounded() && step.pin != null) {
               double px = step.pin.x - foot.x();
               double pz = step.pin.z - foot.z();
               rig.standRightSum = rig.standRightSum + (px * -Math.cos(yawRad) + pz * -Math.sin(yawRad));
               rig.standForwardSum = rig.standForwardSum + (px * -Math.sin(yawRad) + pz * Math.cos(yawRad));
               rig.standCount++;
            }

            if (arc > 0.0 && half > 0.0) {
               double normLift = step.lift / arc;
               double signedSway = Math.signum(right) * normLift;
               double lead = (pivotTarget.x - bodyWorld.x) * -Math.sin(yawRad) + (pivotTarget.z - bodyWorld.z) * Math.cos(yawRad);
               double signedStride = -Math.signum(right) * Math.max(-1.0, Math.min(1.0, lead / half));
               rig.liftSum += normLift;
               rig.swaySum += signedSway;
               rig.strideSum += signedStride;
               if (rig.plan.isFront(L.index)) {
                  rig.frontLiftSum += normLift;
                  rig.frontSwaySum += signedSway;
                  rig.frontStrideSum += signedStride;
                  rig.frontCount++;
               } else {
                  rig.rearLiftSum += normLift;
                  rig.rearSwaySum += signedSway;
                  rig.rearStrideSum += signedStride;
                  rig.rearCount++;
               }
            }
         } else if (!reach) {
            st.groundY = Double.NaN;
            pivotTarget = bleed(st, bodyWorld, still, tick, gait, tr);
         } else {
            double lift = Double.isNaN(reachTarget) ? 0.0 : reachTarget - drawn.y;
            if (!still) {
               double band = 0.1;
               st.reaching = Math.abs(lift) > (st.reaching ? band * 0.5 : band);
            }

            double askedx = !still && !st.reaching ? drawn.y : reachTarget;
            boolean swinging = !still && !plant.planted() && !Double.isNaN(plant.share) && plant.share < 0.0;
            if (swinging && reach) {
               double look = 3.0;
               double ahead = foot.ground().probe(bodyWorld.x + homeVel.x * look, bodyWorld.z + homeVel.z * look, fromY, upMax, down);
               double goal = Double.isNaN(ahead) ? askedx : Math.max(askedx, ahead);
               double from = Double.isNaN(st.swingGround) ? (Double.isNaN(st.groundY) ? askedx : st.groundY) : st.swingGround;
               double rate = goal > from ? 0.5 : 0.6;
               st.swingGround = Ease.step(from, goal, rate, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);
               askedx = st.swingGround;
            } else {
               st.swingGround = Double.NaN;
            }

            tr.lift = lift;
            tr.reaching = st.reaching;
            tr.asked = askedx;
            st.groundY = askedx;
            double px = plant.x(bodyWorld);
            double pz = plant.z(bodyWorld);
            double hipDrawnY = hip.y - lag.y;
            boolean within = Math.sqrt(
                  (px - hip.x) * (px - hip.x) + (pz - hip.z) * (pz - hip.z) + (reachTarget + clipAbove - hipDrawnY) * (reachTarget + clipAbove - hipDrawnY)
               )
               <= 0.985 * straight;
            plant.settle(bodyWorld, plantable, st.reaching || clipSteps || LimbDebug.plant == LimbDebug.Plant.ALWAYS, groundHome, within);
            if (plant.planted()) {
               st.groundY = groundHome;
            }

            double ground = Double.isNaN(st.groundY) ? drawn.y : st.groundY;
            double hop = Math.min(gait.liftShare() * straight, 0.25 * plant.residual()) * plant.hop();
            pivotTarget = bleed(st, new Vec3(plant.x(bodyWorld), ground + clipAbove + hop, plant.z(bodyWorld)), still, tick, gait, tr);
            tr.pin = plant.pin;
            tr.homeDist = plant.planted() ? FootStep.horizontal(plant.pin, bodyWorld) : Double.NaN;
            tr.mode = null;
            tr.stepTarget = null;
            tr.stepProgress = 0.0;
         }

         tr.home = bodyWorld;
         tr.groundEased = st.groundY;
         tr.still = still;
         tr.pinned = pinned;
         st.footTarget = pivotTarget;
         if (st.footTargetO == null) {
            st.footTargetO = st.footTarget;
         }

         st.correction = st.footTarget.subtract(bodyWorld);
         boolean clipRegime = !pinned && st.releasePivot == null;
         boolean planted = clipRegime && plant.planted();
         if (planted && !st.planted) {
            st.footTargetO = st.footTarget;
         }

         Vec3 offsetNow = clipRegime ? new Vec3(st.footTarget.x - bodyWorld.x, st.footTarget.y - clipWorld.y, st.footTarget.z - bodyWorld.z) : Vec3.ZERO;
         st.offsetO = !clipRegime || !st.clipRegime && !st.planted ? offsetNow : st.offset;
         if (clipRegime && st.planted && !planted) {
            st.offsetO = new Vec3(offsetNow.x, st.offset.y, offsetNow.z);
         }

         st.offset = offsetNow;
         st.clipRegime = clipRegime && !planted;
         st.planted = planted;
         tr.planted = planted;
         tr.plantShare = plant.share;
         tr.plantReleased = plant.released;
         st.clipTicks = !reach && !pinned && st.releasePivot == null ? st.clipTicks + 1 : 0;
         tr.offset = st.offset;
         tr.clipRegime = clipRegime;
      }

      if (tr.rendered != null && body.probe().drawing()) {
         body.probe().underFoot(st, tr);
      }
   }

   private static Vec3 bleed(LimbState st, Vec3 placement, boolean still, int tick, GaitSpec gait, LimbTrace tr) {
      if (st.releasePivot == null) {
         return placement;
      } else if (still && Smoothing.on) {
         double k = (double)(tick - st.releaseTick) / gait.releaseTicks();
         if (k >= 1.0) {
            st.releasePivot = null;
            return placement;
         } else {
            tr.release = k;
            return st.releasePivot.lerp(placement, k * k * (3.0 - 2.0 * k));
         }
      } else {
         st.releasePivot = null;
         return placement;
      }
   }

   private static void solveLimb(
      LegBody body,
      LimbRig rig,
      Limb L,
      Attitude.Applied attitude,
      Map<String, float[]> bodyWrites,
      boolean steps,
      boolean striding,
      double bodyCeiling,
      Vec3 drawn,
      Matrix4f toWorld,
      Matrix4f toModel,
      float partialTick,
      boolean log,
      boolean armed
   ) {
      Stand foot = body.stand();
      LegProbe probe = body.probe();
      boolean drawing = probe.drawing();
      LimbDef limb = L.def;
      Bone rootBone = L.root;
      Bone midBone = L.mid;
      Bone effBone = L.eff;
      if (rootBone != null && midBone != null && effBone != null) {
         LimbState st = L.st;
         LimbTrace tr = armed ? st.trace : UNARMED;
         tr.tick = body.tick();
         tr.partial = partialTick;
         tr.drawn = drawn;
         tr.entity = foot.position();
         tr.yaw = foot.yaw();
         tr.skipped = null;
         if (armed) {
            tr.originWorld = toWorld(toWorld, drawn, new Vector3f(0.0F, 0.0F, 0.0F));
            tr.upWorld = toWorld(toWorld, Vec3.ZERO, new Vector3f(0.0F, 1.0F, 0.0F)).subtract(toWorld(toWorld, Vec3.ZERO, new Vector3f(0.0F, 0.0F, 0.0F)));
            tr.rootBefore = new float[]{rootBone.getRotX(), rootBone.getRotY(), rootBone.getRotZ()};
            tr.midBefore = new float[]{midBone.getRotX(), midBone.getRotY(), midBone.getRotZ()};
         }

         tr.rendered = drawing ? probe.drawnFoot(effBone.getName(), drawn) : null;
         List<Bone> chain = L.ancestors;
         Vector3f rHip = L.rHip;
         Vector3f mKnee = L.mKnee;
         Vector3f eFoot = L.eFoot;
         Matrix4f rootParentAccum = L.rootParent;
         Matrix4f midParentAccum = L.midParent;
         Matrix4f effParentAccum = L.effParent;
         boolean procedural = attitude != null || !bodyWrites.isEmpty();
         Matrix4f effParentClip = procedural ? L.effParentClip : effParentAccum;
         Vector3f footClip = procedural ? L.footClip : eFoot;
         Vector3f joint = rig.v;
         forwardKinematics(rig, L, attitude, bodyWrites);
         if (L.iRoot >= 0 && L.iMid >= 0 && L.iEff >= 0) {
            float l1 = rHip.distance(mKnee);
            float l2 = mKnee.distance(eFoot);
            boolean zleg = L.iKnee >= 0;
            toWorld.transformPosition(joint.set(L.hipHome));
            double hipX = joint.x() + drawn.x;
            double hipY = joint.y() + drawn.y;
            double hipZ = joint.z() + drawn.z;
            if (armed) {
               tr.hip = toWorld(toWorld, drawn, rHip);
               tr.kneeAnim = toWorld(toWorld, drawn, mKnee);
               tr.foot0 = toWorld(toWorld, drawn, eFoot);
               tr.l1 = l1;
               tr.l2 = l2;
            }

            if (!(l1 < 1.0E-4F) && !(l2 < 1.0E-4F)) {
               int tick = body.tick();
               boolean firstFrameOfTick = st.tick != tick;
               Vec3 clipWorld = null;
               Vec3 bodyWorld = null;
               if (firstFrameOfTick || armed || log || drawing) {
                  clipWorld = toWorld(toWorld, drawn, footClip);
                  bodyWorld = footClip == eFoot ? clipWorld : toWorld(toWorld, drawn, L.footHome);
                  tr.clipFoot = clipWorld;
                  tr.bodyFoot = bodyWorld;
               }

               if (firstFrameOfTick) {
                  double straight = zleg ? ZLeg.longest(rHip, L.kneeJoint, mKnee, eFoot, L.hinge) : l1 + l2;
                  double tx = foot.x() - drawn.x;
                  double ty = foot.y() - drawn.y;
                  double tz = foot.z() - drawn.z;
                  placeFoot(
                     body,
                     rig,
                     L,
                     tr,
                     clipWorld.add(tx, ty, tz),
                     bodyWorld.add(tx, ty, tz),
                     foot.position(),
                     new Vec3(hipX + tx, hipY + ty, hipZ + tz),
                     new Vec3(tx, ty, tz),
                     straight,
                     steps,
                     striding,
                     bodyCeiling,
                     armed
                  );
               }

               Vec3 targetFrame = st.footTargetO.lerp(st.footTarget, partialTick);
               UnaryOperator<Vec3> between = foot.rideBetween(partialTick);
               UnaryOperator<Vec3> tickRide = between == null ? null : foot.ride();
               if (tickRide != null) {
                  Vec3 carried = tickRide.apply(st.footTargetO);
                  targetFrame = between.apply(st.footTargetO).add(st.footTarget.subtract(carried).scale(partialTick));
               }

               Vector3f target;
               if (st.planted) {
                  Vec3 offset = st.offsetO.lerp(st.offset, partialTick);
                  toWorld.transformPosition(joint.set(footClip));
                  targetFrame = new Vec3(targetFrame.x, joint.y() + drawn.y + offset.y, targetFrame.z);
                  target = toModelPoint(toModel, drawn, targetFrame, L.target);
               } else if (st.clipRegime) {
                  Vec3 offset = st.offsetO.lerp(st.offset, partialTick);
                  if (footClip == eFoot && offset.lengthSqr() == 0.0) {
                     target = L.target.set(eFoot);
                  } else {
                     toWorld.transformPosition(joint.set(footClip));
                     float clipY = joint.y();
                     toWorld.transformPosition(joint.set(L.footHome));
                     L.target.set((float)(joint.x() + offset.x), (float)(clipY + offset.y), (float)(joint.z() + offset.z));
                     target = toModel.transformPosition(L.target);
                  }

                  if (armed || log) {
                     targetFrame = toWorld(toWorld, drawn, target);
                  }
               } else {
                  target = toModelPoint(toModel, drawn, targetFrame, L.target);
               }

               tr.target0 = st.footTarget;
               tr.target = targetFrame;
               if (armed) {
                  tr.hipToTarget = tr.hip.distanceTo(targetFrame);
               }

               tr.kneeSolved = null;
               tr.endSolved = null;
               if (log) {
                  LimbDebug.say(
                     "[LegReach]   %s bodyFoot=(%.2f,%.2f,%.2f) above=%.3f corr=(%.3f,%.3f,%.3f) ground=%.2f eased=%.2f%n",
                     limb.foot(),
                     bodyWorld.x,
                     bodyWorld.y,
                     bodyWorld.z,
                     tr.clipAbove,
                     st.correction.x,
                     st.correction.y,
                     st.correction.z,
                     tr.groundHome,
                     st.groundY
                  );
               }

               if (drawing) {
                  probe.drawFoot(bodyWorld, st);
               }

               toWorld.transformDirection(joint.set(target).sub(eFoot));
               double reachNow = joint.y();
               boolean up = reachNow > 0.0;
               float share;
               if (!Float.isNaN(LimbDebug.poseShare)) {
                  up = LimbDebug.poseShare > 0.0F;
                  share = Math.abs(LimbDebug.poseShare);
               } else {
                  float reach = up ? limb.reachUp() : -limb.reachDown();
                  share = Math.max(0.0F, Math.min(1.0F, (float)Math.abs(reachNow) / Math.max(reach, 0.001F)));
               }

               if (plantPose(L, up, share)) {
                  forwardKinematics(rig, L, attitude, bodyWrites);
                  l1 = rHip.distance(mKnee);
                  l2 = mKnee.distance(eFoot);
               }

               if (st.clipTicks >= 2) {
                  tr.skipped = "reach off: the animated foot, nothing written";
                  noteAfter(tr, armed, rootBone, midBone);
               } else if (target.distanceSquared(eFoot) < 1.0E-8F) {
                  tr.skipped = "target is the animated foot: nothing written";
                  noteAfter(tr, armed, rootBone, midBone);
               } else if (LimbDebug.noWrite) {
                  tr.skipped = "/rig freeze: nothing written";
                  noteAfter(tr, armed, rootBone, midBone);
               } else {
                  Quaternionf effAnimWorld = BoneFk.orthonormalRotation(effParentClip, L.effAnimWorld).mul(BoneFk.localQuat(effBone, rig.q));
                  boolean untilted = effParentClip != effParentAccum;
                  Quaternionf untilt = null;
                  if (untilted) {
                     untilt = BoneFk.orthonormalRotation(effParentClip, L.untilt).mul(BoneFk.orthonormalRotation(effParentAccum, rig.q).conjugate());
                  }

                  for (int k = 0; k < L.anchors.length; k++) {
                     L.anchorLocked[k] = false;
                     if (up) {
                        Matrix4f pa = anchorParent(rig, L, k, rootParentAccum, midParentAccum, effParentAccum);
                        if (pa != null) {
                           Quaternionf world = BoneFk.orthonormalRotation(pa, L.anchorWorld[k]).mul(BoneFk.localQuat(L.anchors[k], rig.q));
                           if (untilt != null) {
                              world.premul(untilt);
                           }

                           L.anchorLocked[k] = true;
                        }
                     }
                  }

                  aim(rig, L, target, effAnimWorld, tr);
                  if (armed) {
                     tr.endSolved = toWorld(toWorld, drawn, L.solEnd);
                     tr.kneeSolved = toWorld(toWorld, drawn, L.solMid);
                  }

                  noteAfter(tr, armed, rootBone, midBone);
                  if (drawing) {
                     probe.drawLimb(rootBone, midBone, effBone);
                  }
               }
            } else {
               if (log) {
                  LimbDebug.say("[LegReach]   %s LEN-TINY l1=%.5f l2=%.5f%n", limb.foot(), l1, l2);
               }
            }
         } else {
            if (log) {
               StringBuilder names = new StringBuilder();

               for (Bone b : chain) {
                  names.append(b.getName()).append('>');
               }

               LimbDebug.say(
                  "[LegReach]   %s JOINTS-NULL chainLen=%d rHip=%b mKnee=%b eFoot=%b chain=%s%n",
                  limb.foot(),
                  chain.size(),
                  L.iRoot >= 0,
                  L.iMid >= 0,
                  L.iEff >= 0,
                  names
               );
            }
         }
      } else {
         if (log) {
            LimbDebug.say("[LegReach]   %s BONES-NULL root=%b mid=%b eff=%b%n", limb.foot(), rootBone != null, midBone != null, effBone != null);
         }
      }
   }

   private static boolean pairHeld(LimbRig rig, int i) {
      int p = i < rig.plan.pair.length ? rig.plan.pair[i] : -1;
      return p < 0 ? true : rig.plan.pairLetGo(i, rig.steps) || rig.limbsOff.contains(rig.limbs[p].def.name());
   }

   public static void aim(LimbRig rig, Limb L, Vector3f target, Quaternionfc effWorld, LimbTrace tr) {
      Bone rootBone = L.root;
      Bone midBone = L.mid;
      Bone effBone = L.eff;
      List<Bone> chain = L.ancestors;
      Vector3f rHip = L.rHip;
      Vector3f mKnee = L.mKnee;
      Vector3f eFoot = L.eFoot;
      Matrix4f rootParentAccum = L.rootParent;
      Matrix4f midParentAccum = L.midParent;
      float l1 = rHip.distance(mKnee);
      float l2 = mKnee.distance(eFoot);
      boolean zleg = L.iKnee >= 0;
      Vector3f solMid = L.solMid;
      Vector3f solEnd = L.solEnd;
      Vector3f footFolded = L.footFolded;
      if (zleg) {
         L.zSide = ZLeg.side(rHip, L.kneeJoint, mKnee, eFoot, L.hinge, L.zSide);
         float phi = ZLeg.fold(rHip, L.kneeJoint, mKnee, eFoot, L.hinge, rHip.distance(target), L.zSide);
         L.knee.setRotX(L.knee.getRotX() + phi);
         midBone.setRotX(midBone.getRotX() - phi);
         tr.foldDeg = Math.toDegrees(phi);
      } else {
         Quaternionf qMidParent = BoneFk.orthonormalRotation(midParentAccum, rig.q);
         L.hingeKnown = HingeLeg.observe(rHip, mKnee, eFoot, qMidParent, L.hingeLocal, L.hingeKnown);
         if (!L.hingeKnown) {
            BoneFk.localQuat(midBone, HINGE_Q).transform(L.hingeLocal.set(1.0F, 0.0F, 0.0F));
         }

         qMidParent.transform(L.hinge.set(L.hingeLocal));
         float phi = HingeLeg.fold(rHip, mKnee, eFoot, L.hinge, l1, l2, rHip.distance(target));
         HingeLeg.footAt(mKnee, eFoot, L.hinge, phi, footFolded);
         BoneFk.aimBone(midBone, midParentAccum, mKnee.x, mKnee.y, mKnee.z, eFoot.x, eFoot.y, eFoot.z, footFolded.x, footFolded.y, footFolded.z);
         tr.foldDeg = Math.toDegrees(phi);
         tr.hingeKnown = L.hingeKnown;
      }

      Matrix4f a0 = rig.walk.set(rootParentAccum);
      int a = L.iRoot;

      for (int n = chain.size(); a < n; a++) {
         Bone b = chain.get(a);
         if (a == L.iEff) {
            a0.transformPosition(BoneFk.offsetPoint(b, footFolded));
            break;
         }

         BoneFk.mulLocal(a0, b);
      }

      BoneFk.aimBone(rootBone, rootParentAccum, rHip.x, rHip.y, rHip.z, footFolded.x, footFolded.y, footFolded.z, target.x, target.y, target.z);
      Vector3f newKnee = L.newKnee;
      Vector3f newFoot = L.newFoot;
      Matrix4f newMidParent = L.newMidParent;
      Matrix4f a1 = rig.walk.set(rootParentAccum);
      int ax = L.iRoot;

      for (int n = chain.size(); ax < n; ax++) {
         Bone b = chain.get(ax);
         if (ax == L.iMid) {
            a1.transformPosition(BoneFk.offsetPoint(b, newKnee));
            newMidParent.set(a1);
         } else if (ax == L.iEff) {
            a1.transformPosition(BoneFk.offsetPoint(b, newFoot));
            break;
         }

         BoneFk.mulLocal(a1, b);
      }

      solMid.set(newKnee);
      solEnd.set(newFoot);
      Matrix4f effParentNew = L.effParentNew.set(newMidParent);

      for (int axx = L.iMid; axx < L.iEff; axx++) {
         BoneFk.mulLocal(effParentNew, chain.get(axx));
      }

      BoneFk.lockWorldOrientation(effBone, effParentNew, effWorld);

      for (int k = 0; k < L.anchors.length; k++) {
         if (L.anchorLocked[k]) {
            Matrix4f pa = anchorParent(rig, L, k, rootParentAccum, newMidParent, effParentNew);
            if (pa != null) {
               BoneFk.lockWorldOrientation(L.anchors[k], pa, L.anchorWorld[k]);
            }
         }
      }
   }

   private static boolean plantPose(Limb L, boolean up, float share) {
      Bone[] poseBones = up ? L.highBones : L.lowBones;
      float[][] poseDeg = up ? L.highDeg : L.lowDeg;
      if (poseBones.length != 0 && !(share <= 0.001F)) {
         for (int i = 0; i < poseBones.length; i++) {
            Bone b = poseBones[i];
            float[] o = poseDeg[i];
            b.setRotX(b.getRotX() + o[0] * (float) (Math.PI / 180.0) * share);
            b.setRotY(b.getRotY() + o[1] * (float) (Math.PI / 180.0) * share);
            b.setRotZ(b.getRotZ() + o[2] * (float) (Math.PI / 180.0) * share);
         }

         return true;
      } else {
         return false;
      }
   }

   private static void forwardKinematics(LimbRig rig, Limb L, Attitude.Applied attitude, Map<String, float[]> bodyWrites) {
      List<Bone> chain = L.ancestors;
      Matrix4f accum = rig.accum.identity();
      Matrix4f accumClip = attitude == null && bodyWrites.isEmpty() ? null : rig.accumClip.identity();
      Matrix4f accumHome = null;
      Vector3f joint = rig.v;
      int a = 0;

      for (int n = chain.size(); a < n; a++) {
         Bone b = chain.get(a);
         float[] add = bodyWrites.isEmpty() ? null : bodyWrites.get(b.getName());
         boolean sprung = add != null && (add[0] != 0.0F || add[1] != 0.0F || add[2] != 0.0F || add[3] != 0.0F || add[4] != 0.0F || add[5] != 0.0F);
         boolean forked = accumHome != null;
         if (forked) {
            if (a == L.iRoot) {
               accumHome.transformPosition(BoneFk.offsetPoint(b, L.hipHome));
            } else if (a == L.iEff) {
               accumHome.transformPosition(BoneFk.offsetPoint(b, L.footHome));
            }
         }

         if (accumHome == null && sprung) {
            accumHome = rig.accumHome.set(accum);
         }

         if (accumHome != null) {
            if (sprung) {
               BoneFk.mulLocal(
                  accumHome,
                  b,
                  b.getRotX() - add[0],
                  b.getRotY() - add[1],
                  b.getRotZ() - add[2],
                  b.getPosX() - add[3],
                  b.getPosY() - add[4],
                  b.getPosZ() - add[5],
                  accumHome
               );
            } else {
               BoneFk.mulLocal(accumHome, b);
            }
         }

         if (a == L.iRoot) {
            accum.transformPosition(BoneFk.offsetPoint(b, joint));
            L.rHip.set(joint);
            L.rootParent.set(accum);
            if (!forked) {
               L.hipHome.set(joint);
            }
         } else if (a == L.iKnee) {
            accum.transformPosition(BoneFk.offsetPoint(b, joint));
            L.kneeJoint.set(joint);
         } else if (a == L.iMid) {
            accum.transformPosition(BoneFk.offsetPoint(b, joint));
            L.mKnee.set(joint);
            L.midParent.set(accum);
         } else if (a == L.iEff) {
            accum.transformPosition(BoneFk.offsetPoint(b, joint));
            L.eFoot.set(joint);
            L.effParent.set(accum);
            if (!forked) {
               L.footHome.set(joint);
            }

            if (accumClip != null) {
               L.effParentClip.set(accumClip);
               accumClip.transformPosition(BoneFk.offsetPoint(b, L.footClip));
            }
         }

         BoneFk.mulLocal(accum, b);
         if (a == L.iKnee) {
            accum.getColumn(0, L.hinge).normalize();
         }

         if (accumClip != null) {
            float[] d = bodyWrites.get(b.getName());
            if (attitude != null && a == L.iAttitude) {
               BoneFk.mulLocal(
                  accumClip,
                  b,
                  attitude.restRotX(),
                  attitude.restRotY(),
                  attitude.restRotZ(),
                  attitude.restPosX(),
                  attitude.restPosY(),
                  attitude.restPosZ(),
                  accumClip
               );
            } else if (d != null) {
               BoneFk.mulLocal(
                  accumClip,
                  b,
                  b.getRotX() - d[0],
                  b.getRotY() - d[1],
                  b.getRotZ() - d[2],
                  b.getPosX() - d[3],
                  b.getPosY() - d[4],
                  b.getPosZ() - d[5],
                  accumClip
               );
            } else {
               BoneFk.mulLocal(accumClip, b);
            }
         }
      }
   }

   private static void noteAfter(LimbTrace tr, boolean armed, Bone rootBone, Bone midBone) {
      if (armed) {
         tr.rootAfter = new float[]{rootBone.getRotX(), rootBone.getRotY(), rootBone.getRotZ()};
         tr.midAfter = new float[]{midBone.getRotX(), midBone.getRotY(), midBone.getRotZ()};
      }
   }

   private static Matrix4f anchorParent(LimbRig rig, Limb L, int k, Matrix4f rootP, Matrix4f midP, Matrix4f effP) {
      List<Bone> chain = L.anchorAncestors[k];
      if (chain == null) {
         return null;
      } else {
         int from = L.anchorFrom[k];
         Matrix4f accum = rig.walk;
         int start;
         if (from < 0) {
            accum.identity();
            start = 0;
         } else {
            accum.set(switch (L.anchorHangs[k]) {
               case 0 -> rootP;
               case 1 -> midP;
               default -> effP;
            });
            start = from;
         }

         int a = start;

         for (int n = chain.size() - 1; a < n; a++) {
            BoneFk.mulLocal(accum, chain.get(a));
         }

         return accum;
      }
   }

   static Vec3 toWorld(Matrix4f toWorld, Vec3 drawn, Vector3f model) {
      Vector3f v = toWorld.transformPosition(new Vector3f(model));
      return new Vec3(v.x() + drawn.x, v.y() + drawn.y, v.z() + drawn.z);
   }

   static Vector3f toModelPoint(Matrix4f toModel, Vec3 drawn, Vec3 world, Vector3f dest) {
      return toModel.transformPosition(dest.set((float)(world.x - drawn.x), (float)(world.y - drawn.y), (float)(world.z - drawn.z)));
   }

   private static Vec3 landing(LegBody body, boolean reach, Vec3 at, double clipAbove, double fromY, double upMax, double down) {
      Stand foot = body.stand();
      if (!reach) {
         return new Vec3(at.x, at.y - clipAbove, at.z);
      } else {
         double ground = foot.ground().probe(at.x, at.z, fromY, upMax, down);
         return Double.isNaN(ground) ? null : new Vec3(at.x, ground, at.z);
      }
   }
}
