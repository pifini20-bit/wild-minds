package com.wildminds.liveengine.anim.core.limb;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.math.LookFrame;
import com.wildminds.liveengine.anim.core.math.Trig;
import com.wildminds.liveengine.anim.core.molang.AnimQueries;
import com.wildminds.liveengine.anim.core.molang.SignalView;
import com.wildminds.liveengine.anim.core.molang.SpringChannelSpec;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneAxis;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.RigWrite;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class AttitudeSolver {
   private static volatile double forcePitch = Double.NaN;
   private static volatile double forceRoll = Double.NaN;
   private static volatile double forceLean = Double.NaN;
   private static final double JITTER_DECAY = 0.9;
   private static final double CARRY_MAX_STEP = 2.0;
   private static final double FALL_SHARE_OUT = 0.125;
   private static final double FALL_RAY_HEADROOM = 0.5;

   private AttitudeSolver() {
   }

   public static void force(double pitchDeg, double rollDeg, double leanDeg) {
      forcePitch = pitchDeg;
      forceRoll = rollDeg;
      forceLean = leanDeg;
   }

   public static void release() {
      forcePitch = Double.NaN;
      forceRoll = Double.NaN;
      forceLean = Double.NaN;
   }

   public static boolean forced() {
      return !Double.isNaN(forcePitch);
   }

   public static boolean pose(
      AttitudeState st,
      JsonObject cfg,
      RigWrite write,
      String boneName,
      Bone bone,
      float pt,
      double yO,
      double y,
      float yaw,
      Matrix4f modelToStand,
      double boxHeight
   ) {
      double pitch = lerp(pt, st.pitchO, st.pitch);
      double roll = lerp(pt, st.rollO, st.roll);
      double lean = lerp(pt, st.leanO, st.lean);
      boolean translate = LimbDebug.shift && flag(cfg, "translation", false);
      double shift = 0.0;
      st.shifting = translate && !Double.isNaN(st.height);
      if (st.shifting) {
         shift = Attitude.shift(st.heightO, st.height, yO, y, pt);
      }

      boolean idle = Math.abs(pitch) < 0.001 && Math.abs(roll) < 0.001 && Math.abs(lean) < 0.001 && Math.abs(shift) < 0.001;
      Attitude.Applied a = st.applied;
      if (idle) {
         if (st.wrote) {
            write.set(boneName, BoneAxis.ROT_X, a.restRotX());
            write.set(boneName, BoneAxis.ROT_Y, a.restRotY());
            write.set(boneName, BoneAxis.ROT_Z, a.restRotZ());
            write.set(boneName, BoneAxis.POS_X, a.restPosX());
            write.set(boneName, BoneAxis.POS_Y, a.restPosY());
            write.set(boneName, BoneAxis.POS_Z, a.restPosZ());
            st.wrote = false;
            st.write = Attitude.Write.NONE;
         }

         return false;
      } else {
         double holdX = 0.0;
         double holdY = 0.0;
         double holdZ = 0.0;
         double fallShare = lerp(pt, st.fallShareO, st.fallShare);
         if (translate || fallShare > 0.0) {
            Vector3f pivotWorld = modelToStand.transformPosition(new Vector3f(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F));
            if (translate) {
               holdX = -pivotWorld.x;
               holdY = -pivotWorld.y;
               holdZ = -pivotWorld.z;
            }

            if (fallShare > 0.0 && !Double.isNaN(boxHeight)) {
               holdX += (-pivotWorld.x - holdX) * fallShare;
               holdY += (boxHeight * 0.5 - pivotWorld.y - holdY) * fallShare;
               holdZ += (-pivotWorld.z - holdZ) * fallShare;
            }
         }

         Attitude.Write w = Attitude.write(modelToStand, yaw, pitch, roll, lean, holdX, holdY, holdZ, shift);
         write.set(boneName, BoneAxis.ROT_X, (float)(a.restRotX() + w.rotX()));
         write.set(boneName, BoneAxis.ROT_Y, (float)(a.restRotY() + w.rotY()));
         write.set(boneName, BoneAxis.ROT_Z, (float)(a.restRotZ() + w.rotZ()));
         write.set(boneName, BoneAxis.POS_X, (float)(a.restPosX() + w.posX()));
         write.set(boneName, BoneAxis.POS_Y, (float)(a.restPosY() + w.posY()));
         write.set(boneName, BoneAxis.POS_Z, (float)(a.restPosZ() + w.posZ()));
         st.wrote = true;
         st.write = w;
         return true;
      }
   }

   public static void tick(AttitudeBody body, JsonObject cfg, AttitudeState st) {
      st.pitchO = st.pitch;
      st.rollO = st.roll;
      st.leanO = st.lean;
      st.heightO = st.height;
      st.fallShareO = st.fallShare;
      boolean gate = body.onFeet();
      st.gate = gate;
      st.springs = gate;
      Stand foot = body.stand();
      Object footing = body.footingKey();
      if (st.footing != footing) {
         st.footing = footing;
         st.height = st.heightO = Double.NaN;
         st.castX = Double.NaN;
         st.measured = false;
         Arrays.fill(st.grounds, Double.NaN);
      }

      if (!gate && !forced()) {
         if (st.falling && st.fallShare > 0.0 && body.flownElsewhere()) {
            body.holdNose((float)Math.toDegrees(st.pitch));
         }

         st.fallen = 0.0;
         st.fallShare = st.fallShareO = 0.0;
         st.pitch = st.pitchO = 0.0;
         st.roll = st.rollO = 0.0;
         st.lean = st.leanO = 0.0;
         st.height = st.heightO = Double.NaN;
         st.leanRaw = 0.0;
         st.measured = false;
         st.falling = false;
         st.dropping = false;
         st.castX = Double.NaN;
         st.cross = Attitude.Cross.NONE;
         Arrays.fill(st.probes, null);
         Arrays.fill(st.grounds, Double.NaN);
         Arrays.fill(st.voids, false);
         if (body.onShoulder()) {
            gaitVars(body, foot, st, 0.0, 0.0);
            shoulderLoad(st);
            st.springs = true;
         }
      } else {
         double pitch = 0.0;
         double roll = 0.0;
         double lean = 0.0;
         double height = foot.y();
         double centreX = foot.x();
         double centreZ = foot.z();
         double floorY = foot.y();
         double dx = centreX - st.centreX;
         double dz = centreZ - st.centreZ;
         boolean carry = st.measured && !Double.isNaN(st.height) && Math.abs(dx) < 2.0 && Math.abs(dz) < 2.0;
         double carried = carry ? st.cross.gradX() * dx + st.cross.gradZ() * dz : 0.0;
         st.centreX = centreX;
         st.centreY = floorY;
         st.centreZ = centreZ;
         st.measured = false;
         st.cross = Attitude.Cross.NONE;
         JsonObject probeCfg = cfg.has("probes") && cfg.get("probes").isJsonObject() ? cfg.getAsJsonObject("probes") : null;
         double box = body.boxWidth() * 0.5;
         st.forwardArm = num(probeCfg, "forward", box) + Math.hypot(foot.x() - foot.groundOld().x, foot.z() - foot.groundOld().z) * 4.0;
         st.backArm = num(probeCfg, "back", box);
         st.sideArm = num(probeCfg, "side", box);
         st.maxSlope = Math.toRadians(num(cfg, "max_slope", 45.0));
         st.reach = Attitude.boxReach(box, foot.yaw());
         double dy = foot.y() - foot.yo();
         boolean wasAloft = st.falling;
         double groundSpeed = Math.hypot(foot.x() - foot.groundOld().x, foot.z() - foot.groundOld().z);
         boolean held = foot.onGround() || wasAloft || foot.held(1.1 + groundSpeed * 3.0);
         st.falling = Attitude.aloft(wasAloft, foot.onGround(), dy, held, body.hopping());
         st.dropping = st.falling && (wasAloft ? st.dropping : !held && dy <= 0.0 && !body.hopping());
         if (st.falling && !forced()) {
            st.castX = Double.NaN;
            Arrays.fill(st.grounds, Double.NaN);
            Arrays.fill(st.voids, false);
            st.speed = Math.hypot(dx, dz);
            pitch = Attitude.fallPitch(dy, st.speed, st.maxSlope);
            pitch *= share(cfg, "pitch", true);
            st.leanRaw = 0.0;
            double turn = Math.toRadians(4.0);
            if (!wasAloft) {
               st.fallen = 0.0;
               st.fallBase = st.pitch;
            }

            st.fallBase = Ease.step(st.fallBase, pitch, 0.35, turn);
            if (dy < 0.0) {
               st.fallen -= dy;
            }

            double left = 6.0 - st.fallen;
            boolean caught = body.catchesFalls() && (left <= 0.0 || Double.isNaN(foot.ground().column(centreX, centreZ, floorY + 0.5, left + 0.5)));
            st.fallShare = Math.max(caught ? Attitude.fallShare(st.fallen, 6.0) : 0.0, st.fallShare - 0.125);
            st.pitch = st.fallBase + (Attitude.pathPitch(dy, st.speed) - st.fallBase) * st.fallShare;
            st.roll = Ease.step(st.roll, 0.0, 0.35, turn);
            st.lean = Ease.step(st.lean, 0.0, 0.35, turn);
            if (!Double.isNaN(st.height)) {
               st.height = Ease.step(st.height + dy, floorY, 1.0, 0.2, 1.0);
            }

            st.jitterPitch = Math.max(st.jitterPitch * 0.9, Math.abs(st.pitch - st.pitchO));
         } else {
            st.fallen = 0.0;
            st.fallShare = Math.max(0.0, st.fallShare - 0.125);
            if (forced()) {
               pitch = Math.toRadians(forcePitch);
               roll = Math.toRadians(forceRoll);
               lean = Math.toRadians(Double.isNaN(forceLean) ? 0.0 : forceLean);
            } else if (gate) {
               float yaw = foot.yaw();
               double longestArm = Math.max(Math.max(st.forwardArm, st.backArm), st.sideArm);
               double swept = longestArm * Math.abs(Math.toRadians(Trig.wrapDegrees(yaw - st.castYaw)));
               boolean still = !Double.isNaN(st.castX)
                  && Math.abs(centreX - st.castX) < 0.01
                  && Math.abs(centreZ - st.castZ) < 0.01
                  && Math.abs(floorY - st.castY) < 0.01
                  && swept < 0.01
                  && foot.ride() == null
                  && body.tick() - st.castTick < 10;
               if (still) {
                  st.reused++;
               } else {
                  st.reused = 0;
                  st.castX = centreX;
                  st.castZ = centreZ;
                  st.castY = floorY;
                  st.castYaw = yaw;
                  st.castTick = body.tick();
                  long clock = body.clockStart();
                  double[] forward = new double[]{st.forwardArm, -st.backArm, 0.0, 0.0, 0.0};
                  double[] side = new double[]{0.0, 0.0, -st.sideArm, st.sideArm, 0.0};
                  double[] arm = new double[]{st.forwardArm, st.backArm, st.sideArm, st.sideArm, 0.0};
                  double[] down = new double[]{st.forwardArm, st.backArm, st.sideArm, st.sideArm, st.reach};

                  for (int i = 0; i < 5; i++) {
                     Attitude.Probe p = Attitude.at(centreX, centreZ, yaw, forward[i], side[i]);
                     double band = num(cfg, "band", num(probeCfg, "band", Attitude.band(down[i], st.maxSlope)));
                     st.probes[i] = p;
                     st.bands[i] = band;
                     double start = foot.height() * 0.5;
                     double top = Attitude.band(arm[i], st.maxSlope);
                     double lift = clamp(Attitude.startLift(forward[i], side[i], st.pitch, st.roll), -start - band + 0.1, top - start);
                     st.starts[i] = start + lift;
                     if (!Double.isNaN(st.grounds[i]) && arm[i] > 0.0) {
                        double over = st.grounds[i] - floorY + 1.1 + Math.hypot(dx, dz) + swept;
                        st.starts[i] = Math.max(st.starts[i], Math.min(over, top));
                     }

                     st.ups[i] = top - st.starts[i];
                     st.grounds[i] = foot.ground().probe(p.x(), p.z(), floorY + st.starts[i], st.ups[i], st.starts[i] + band);
                     st.voids[i] = Double.isNaN(st.grounds[i]) && !foot.ground().missedHigh(p.x(), p.z(), floorY + st.starts[i]);
                  }

                  body.clockEnd(clock);
               }

               Attitude.Edges edges = (along, from, surface) -> {
                  Attitude.Probe at = along ? Attitude.at(centreX, centreZ, yaw, from, 0.0) : Attitude.at(centreX, centreZ, yaw, 0.0, from);
                  double share = foot.ground().edge(at.x(), at.z(), centreX, centreZ, surface);
                  return Double.isNaN(share) ? Double.NaN : from * (1.0 - share);
               };
               double[] found = new double[5];

               for (int i = 0; i < 5; i++) {
                  found[i] = st.voids[i] ? Double.NEGATIVE_INFINITY : st.grounds[i];
               }

               Attitude.Cross cross = Attitude.cross(
                  found[0],
                  found[1],
                  found[2],
                  found[3],
                  found[4],
                  foot.onGround() ? floorY : Double.NaN,
                  st.forwardArm,
                  st.backArm,
                  st.sideArm,
                  yaw,
                  st.maxSlope,
                  st.reach,
                  edges
               );
               st.cross = cross;
               st.measured = true;
               pitch = cross.pitch();
               roll = cross.roll();
               double pitchShare = share(cfg, "pitch", true);
               double rollShare = share(cfg, "roll", false);
               pitch = pitchShare == 0.0 ? 0.0 : pitch * pitchShare;
               roll = rollShare == 0.0 ? 0.0 : roll * rollShare;
               if (!Double.isNaN(cross.height())) {
                  height = cross.height();
               }

               st.speed = Math.hypot(foot.x() - foot.groundOld().x, foot.z() - foot.groundOld().z);
               st.yawRate = Math.toRadians(Trig.wrapDegrees(foot.yaw() - foot.yawO()));
               lean = Attitude.lean(st.speed, st.yawRate, 0.08) * num(cfg, "lean", 1.0);
            }

            gaitVars(body, foot, st, dx, dz);
            st.leanRaw = lean;
            st.writes = (share(cfg, "pitch", true) > 0.0 ? "pitchx" + share(cfg, "pitch", true) + " " : "")
               + (share(cfg, "roll", false) > 0.0 ? "rollx" + share(cfg, "roll", false) + " " : "")
               + (num(cfg, "lean", 1.0) != 0.0 ? "leanx" + num(cfg, "lean", 1.0) + " " : "")
               + (flag(cfg, "translation", false) ? "hold+shift" : "");
            if (st.writes.isBlank()) {
               st.writes = "nothing";
            }

            if (forced()) {
               st.pitch = pitch;
               st.roll = roll;
               st.lean = lean;
               st.height = Double.NaN;
            } else {
               st.height = Double.isNaN(st.height) ? floorY : st.height + carried;
               double turnx = Math.toRadians(4.0);
               st.pitch = Ease.step(st.pitch, pitch, 0.35, turnx);
               st.roll = Ease.step(st.roll, roll, 0.35, turnx);
               st.lean = Ease.step(st.lean, lean, 0.35, turnx);
               double heightRate = height < st.height ? 1.0 : 0.35;
               st.height = Ease.step(st.height, height, heightRate, 0.2, 1.0);
               st.jitterPitch = Math.max(st.jitterPitch * 0.9, Math.abs(st.pitch - st.pitchO));
            }
         }
      }
   }

   private static void gaitVars(AttitudeBody body, Stand foot, AttitudeState st, double dx, double dz) {
      float bodyYaw = foot != null ? foot.yaw() : 0.0F;
      float bodyYawO = foot != null ? foot.yawO() : 0.0F;
      double yaw = Math.toRadians(bodyYaw);
      double fx = -Math.sin(yaw);
      double fz = Math.cos(yaw);
      double rx = -Math.cos(yaw);
      double rz = -Math.sin(yaw);
      LegGait gait = body.gait();
      int tick = body.tickOr(st.motionTick + 1);
      if (tick != st.motionTick + 1) {
         st.motion.reset();
      }

      st.motionTick = tick;
      if (foot != null) {
         st.motion.step(foot.x(), foot.y(), foot.z(), 1.0, 1.5);
      }

      double[] v = st.gaitVars;
      v[GaitQueries.Var.FRONT_SWAY.ordinal()] = gait.frontSway();
      v[GaitQueries.Var.REAR_SWAY.ordinal()] = gait.rearSway();
      v[GaitQueries.Var.FRONT_LIFT.ordinal()] = gait.frontLift();
      v[GaitQueries.Var.REAR_LIFT.ordinal()] = gait.rearLift();
      v[GaitQueries.Var.FRONT_STRIDE.ordinal()] = gait.frontStride();
      v[GaitQueries.Var.REAR_STRIDE.ordinal()] = gait.rearStride();
      v[GaitQueries.Var.SWAY.ordinal()] = gait.sway();
      v[GaitQueries.Var.LIFT.ordinal()] = gait.lift();
      v[GaitQueries.Var.STRIDE.ordinal()] = gait.stride();
      v[GaitQueries.Var.SPEED.ordinal()] = Math.hypot(dx, dz);
      v[GaitQueries.Var.FORWARD_SPEED.ordinal()] = dx * fx + dz * fz;
      v[GaitQueries.Var.LATERAL_SPEED.ordinal()] = dx * rx + dz * rz;
      v[GaitQueries.Var.YAW_RATE.ordinal()] = Trig.wrapDegrees(bodyYaw - bodyYawO);
      v[GaitQueries.Var.ACCEL_FORWARD.ordinal()] = st.motion.accelAlong(fx, 0.0, fz) / 0.08;
      v[GaitQueries.Var.ACCEL_RIGHT.ordinal()] = st.motion.accelAlong(rx, 0.0, rz) / 0.08;
      v[GaitQueries.Var.SUPPORT_RIGHT.ordinal()] = gait.supportRight();
      v[GaitQueries.Var.SUPPORT_FORWARD.ordinal()] = gait.supportForward();
      v[GaitQueries.Var.TIME.ordinal()] = tick / 20.0;
      v[GaitQueries.Var.FRONT_LEFT_IMPACT.ordinal()] = gait.frontLeftImpact();
      v[GaitQueries.Var.FRONT_RIGHT_IMPACT.ordinal()] = gait.frontRightImpact();
      v[GaitQueries.Var.REAR_LEFT_IMPACT.ordinal()] = gait.rearLeftImpact();
      v[GaitQueries.Var.REAR_RIGHT_IMPACT.ordinal()] = gait.rearRightImpact();
      v[GaitQueries.Var.IMPACT.ordinal()] = Math.max(
         Math.max(gait.frontLeftImpact(), gait.frontRightImpact()), Math.max(gait.rearLeftImpact(), gait.rearRightImpact())
      );
      v[GaitQueries.Var.FRONT_LEFT_LIFTOFF.ordinal()] = gait.frontLeftLiftoff();
      v[GaitQueries.Var.FRONT_RIGHT_LIFTOFF.ordinal()] = gait.frontRightLiftoff();
      v[GaitQueries.Var.REAR_LEFT_LIFTOFF.ordinal()] = gait.rearLeftLiftoff();
      v[GaitQueries.Var.REAR_RIGHT_LIFTOFF.ordinal()] = gait.rearRightLiftoff();
      v[GaitQueries.Var.LIFTOFF.ordinal()] = Math.max(
         Math.max(gait.frontLeftLiftoff(), gait.frontRightLiftoff()), Math.max(gait.rearLeftLiftoff(), gait.rearRightLiftoff())
      );
   }

   private static void shoulderLoad(AttitudeState st) {
      double[] v = st.gaitVars;
      double push = -st.motion.accelAlong(0.0, 1.0, 0.0) / 0.08;
      v[GaitQueries.Var.SWAY.ordinal()] = v[GaitQueries.Var.FRONT_SWAY.ordinal()] = v[GaitQueries.Var.REAR_SWAY.ordinal()] = 0.0;
      v[GaitQueries.Var.STRIDE.ordinal()] = v[GaitQueries.Var.FRONT_STRIDE.ordinal()] = v[GaitQueries.Var.REAR_STRIDE.ordinal()] = 0.0;
      v[GaitQueries.Var.LIFT.ordinal()] = v[GaitQueries.Var.FRONT_LIFT.ordinal()] = push;
      v[GaitQueries.Var.REAR_LIFT.ordinal()] = push * 0.5;
      v[GaitQueries.Var.FRONT_LEFT_IMPACT.ordinal()] = v[GaitQueries.Var.FRONT_RIGHT_IMPACT.ordinal()] = 0.0;
      v[GaitQueries.Var.REAR_LEFT_IMPACT.ordinal()] = v[GaitQueries.Var.REAR_RIGHT_IMPACT.ordinal()] = 0.0;
      v[GaitQueries.Var.IMPACT.ordinal()] = 0.0;
      v[GaitQueries.Var.FRONT_LEFT_LIFTOFF.ordinal()] = v[GaitQueries.Var.FRONT_RIGHT_LIFTOFF.ordinal()] = 0.0;
      v[GaitQueries.Var.REAR_LEFT_LIFTOFF.ordinal()] = v[GaitQueries.Var.REAR_RIGHT_LIFTOFF.ordinal()] = 0.0;
      v[GaitQueries.Var.LIFTOFF.ordinal()] = 0.0;
   }

   public static void tickGeneric(AttitudeBody body, AttitudeState st) {
      st.pitchO = st.pitch;
      st.rollO = st.roll;
      st.leanO = st.lean;
      st.heightO = st.height;
      boolean gate = body.onFeet();
      st.gate = gate;
      st.springs = gate;
      if (!gate && !forced()) {
         st.pitch = st.pitchO = 0.0;
         st.roll = st.rollO = 0.0;
         st.lean = st.leanO = 0.0;
         st.height = st.heightO = Double.NaN;
         st.leanRaw = 0.0;
         st.measured = false;
         st.falling = false;
         st.castX = Double.NaN;
         st.cross = Attitude.Cross.NONE;
         Arrays.fill(st.probes, null);
         Arrays.fill(st.grounds, Double.NaN);
      } else {
         double pitch = 0.0;
         double roll = 0.0;
         double lean = 0.0;
         double height = body.y();
         double centreX = body.x();
         double centreZ = body.z();
         double floorY = body.y();
         double dx = centreX - st.centreX;
         double dz = centreZ - st.centreZ;
         boolean carry = st.measured && !Double.isNaN(st.height) && Math.abs(dx) < 2.0 && Math.abs(dz) < 2.0;
         double carried = carry ? st.cross.gradX() * dx + st.cross.gradZ() * dz : 0.0;
         st.centreX = centreX;
         st.centreY = floorY;
         st.centreZ = centreZ;
         st.measured = false;
         st.cross = Attitude.Cross.NONE;
         gaitVars(body, body.stand(), st, dx, dz);
         if (forced()) {
            pitch = Math.toRadians(forcePitch);
            roll = Math.toRadians(forceRoll);
            lean = Double.isNaN(forceLean) ? 0.0 : Math.toRadians(forceLean);
         }

         double turn = Math.toRadians(4.0);
         st.pitch = Ease.step(st.pitch, pitch, 0.35, turn);
         st.roll = Ease.step(st.roll, roll, 0.35, turn);
         st.lean = Ease.step(st.lean, lean, 0.35, turn);
         if (Double.isNaN(st.height)) {
            st.height = height;
         } else {
            st.height = height < st.height ? Ease.step(st.height + carried, height, 1.0, 1.0) : Ease.step(st.height + carried, height, 0.35, 0.2);
         }
      }
   }

   public static void stepBody(SpringChannelSpec spec, AttitudeState st, Supplier<SignalView> snapshot, List<String> keys, BooleanSupplier stepsAllowed) {
      if (!spec.isEmpty()) {
         if (!st.springs && !forced()) {
            st.body.reset();
         } else {
            st.snapshot = snapshot.get();
            boolean live = st.springs && stepsAllowed.getAsBoolean();
            SignalView previous = AnimQueries.bound();
            AnimQueries.install(keys);
            AnimQueries.bind(st.snapshot);
            GaitQueries.NS.bind(st.gaitVars);

            try {
               st.body.step(spec, 0.05, live);
            } finally {
               GaitQueries.NS.unbind();
               AnimQueries.bind(previous);
            }
         }
      }
   }

   public static void applyBody(AttitudeState st, SpringChannelSpec spec, float partialTick, RigWrite write, Skeleton skeleton) {
      boolean live = !spec.isEmpty() && st.springs;

      for (float[] d : st.bodyWrites.values()) {
         Arrays.fill(d, 0.0F);
      }

      if (live) {
         SignalView previous = AnimQueries.bound();
         AnimQueries.bind(st.snapshot);
         GaitQueries.NS.bind(st.gaitVars);

         try {
            st.body.evaluate(spec, partialTick, (ch, val) -> {
               BoneAxis axisx = BoneAxis.byKey(ch.dof);
               if (axisx != null && axisx.ordinal() < 6 && write.has(ch.bone)) {
                  boolean rotation = axisx.ordinal() < 3;
                  st.bodyWrites.computeIfAbsent(ch.bone, b -> new float[6])[axisx.ordinal()] += rotation ? (float)Math.toRadians(val) : (float)val;
               }
            });
         } finally {
            GaitQueries.NS.unbind();
            AnimQueries.bind(previous);
         }
      }

      List<String> order = new ArrayList<>(st.bodyWrites.keySet());
      order.sort(Comparator.comparingInt(b -> depth(skeleton, b)));

      for (String bone : order) {
         float[] delta = st.bodyWrites.get(bone);
         float[] last = st.bodyLast.computeIfAbsent(bone, b -> new float[]{Float.NaN, Float.NaN, Float.NaN, Float.NaN, Float.NaN, Float.NaN});
         float[] cur = new float[6];
         float[] base = new float[6];
         float[] value = new float[6];

         for (int i = 0; i < 6; i++) {
            cur[i] = write.read(bone, BoneAxis.values()[i]);
            boolean untouched = !Float.isNaN(last[i]) && Math.abs(cur[i] - last[i]) < 1.0E-6F;
            base[i] = untouched ? cur[i] - st.lastDelta(bone, i) : cur[i];
            value[i] = base[i] + delta[i];
         }

         if (delta[1] != 0.0F) {
            vertical(skeleton, bone, base, value, delta[1]);

            for (int i = 0; i < 3; i++) {
               delta[i] = value[i] - base[i];
            }
         }

         for (int i = 0; i < 6; i++) {
            float added = value[i] - base[i];
            if (added != 0.0F || !Float.isNaN(last[i])) {
               BoneAxis axis = BoneAxis.values()[i];
               if (Math.abs(value[i] - cur[i]) > 1.0E-7F) {
                  write.add(bone, axis, value[i] - cur[i]);
               }

               last[i] = added == 0.0F ? Float.NaN : value[i];
               st.setLastDelta(bone, i, added);
            }
         }
      }
   }

   private static void vertical(Skeleton skeleton, String bone, float[] base, float[] value, float yaw) {
      Bone az = skeleton.getBoneOrNull(bone);
      if (az != null) {
         List<Bone> chain = BoneFk.ancestorsTopDown(az, skeleton);
         double[] parents = LookFrame.IDENTITY;

         for (int i = 0; i < chain.size() - 1; i++) {
            Bone p = chain.get(i);
            parents = LookFrame.mul(parents, LookFrame.of(p.getRotX(), p.getRotY(), p.getRotZ()));
         }

         float[] e = LookFrame.turn(parents, value[0], base[1], value[2], LookFrame.rotY(yaw));

         for (int i = 0; i < 3; i++) {
            value[i] = base[i] + (float)Math.IEEEremainder(e[i] - base[i], Math.PI * 2);
         }
      }
   }

   private static int depth(Skeleton skeleton, String bone) {
      Bone az = skeleton.getBoneOrNull(bone);
      return az == null ? 0 : BoneFk.ancestorsTopDown(az, skeleton).size();
   }

   private static double lerp(double delta, double start, double end) {
      return start + delta * (end - start);
   }

   private static double clamp(double v, double min, double max) {
      return v < min ? min : Math.min(v, max);
   }

   private static double num(JsonObject cfg, String key, double fallback) {
      return cfg != null && cfg.has(key) && cfg.get(key).isJsonPrimitive() ? cfg.get(key).getAsDouble() : fallback;
   }

   private static double share(JsonObject cfg, String key, boolean fallback) {
      return Attitude.share(cfg == null ? null : cfg.get(key), fallback);
   }

   private static boolean flag(JsonObject cfg, String key, boolean fallback) {
      return cfg != null && cfg.has(key) && cfg.get(key).isJsonPrimitive() ? cfg.get(key).getAsBoolean() : fallback;
   }
}
