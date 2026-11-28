package com.wildminds.liveengine.render;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.anim.core.limb.Attitude;
import com.wildminds.liveengine.anim.core.limb.AttitudeSolver;
import com.wildminds.liveengine.anim.core.limb.LimbDebug;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.rig.Footing;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.anim.rig.RiggedBody;
import com.wildminds.liveengine.body.anim.DriveStage;
import com.wildminds.liveengine.body.anim.binding.AnimSignals;
import com.wildminds.liveengine.body.anim.binding.StateSnapshot;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.AttitudeComponent;
import com.wildminds.liveengine.debug.client.FaunaLayers;
import com.wildminds.liveengine.debug.client.LegReachDebugRenderer;

public final class AttitudePass implements RigPass {
   private static final String[] PROBE_NAMES = new String[]{"front", "back", "left", "right", "centre"};

   public static Attitude.Applied applied(FaunaBase body) {
      AttitudeComponent st = AttitudeComponent.of(body);
      return st != null && st.wrote ? st.applied : null;
   }

   public static double rollRadians(FaunaBase body) {
      AttitudeComponent st = AttitudeComponent.of(body);
      return st != null && st.wrote ? st.roll + st.lean : 0.0;
   }

   public static float pitchDegrees(FaunaBase body) {
      AttitudeComponent st = AttitudeComponent.of(body);
      return st != null && st.wrote ? (float)Math.toDegrees(st.pitch) : 0.0F;
   }

   public static double terrainPitchRadians(FaunaBase body) {
      AttitudeComponent st = AttitudeComponent.of(body);
      return st != null && st.wrote ? st.pitch : 0.0;
   }

   public static double terrainRollRadians(FaunaBase body) {
      AttitudeComponent st = AttitudeComponent.of(body);
      return st != null && st.wrote ? st.roll : 0.0;
   }

   public static boolean dropping(FaunaBase body) {
      AttitudeComponent st = AttitudeComponent.of(body);
      return st != null && st.dropping;
   }

   public static double shiftAt(FaunaBase body, float partialTick) {
      AttitudeComponent st = AttitudeComponent.of(body);
      if (st != null && st.wrote && st.shifting) {
         double from = st.tick == body.tickCount ? st.heightO : st.height;
         Footing foot = body.footing();
         return Attitude.shift(from, st.height, foot.yo(), foot.y(), partialTick);
      } else {
         return 0.0;
      }
   }

   @Override
   public String name() {
      return "attitude";
   }

   @Override
   public void solve(RigFrame frame) {
      JsonObject cfg = frame.steps.attitude;
      if (cfg != null && flag(cfg, "enabled", true)) {
         List<String> root = frame.spec.chain("root");
         if (!root.isEmpty()) {
            String boneName = root.get(0);
            Bone bone = frame.skeleton.getBoneOrNull(boneName);
            if (bone != null && frame.write.has(boneName)) {
               FaunaBase body = frame.body instanceof FaunaBase db ? db : null;
               Entity entity = frame.body.animEntity();
               AttitudeComponent st = AttitudeComponent.of(frame.body);
               if (st != null) {
                  if (st.applied == null || !st.applied.bone().equals(boneName)) {
                     st.applied = new Attitude.Applied(boneName, bone.restX(), bone.restY(), bone.restZ(), 0.0F, 0.0F, 0.0F);
                  }

                  int curTick = entity != null ? entity.tickCount : frame.body.animTick();
                  if (st.tick != curTick) {
                     st.tick = curTick;
                     if (body != null) {
                        AttitudeSolver.tick(new RigAttitudeBody(body, entity), cfg, st);
                     } else {
                        AttitudeSolver.tickGeneric(new RigAttitudeBody(frame.body, entity), st);
                     }

                     RiggedBody rigged = frame.body;
                     AttitudeSolver.stepBody(
                        frame.steps.body,
                        st,
                        () -> rigged instanceof FaunaBase fauna ? StateSnapshot.from(fauna) : null,
                        AnimSignals.queryKeys(),
                        () -> rigged.animStepsAllowed() || rigged instanceof FaunaBase fauna && DriveStage.clipSteps(fauna)
                     );
                  }

                  float pt = Attitude.sampleTick(body != null && PoseInterpolator.blended(body), frame.partialTick);
                  Footing stand = frame.footing();
                  double yO = stand != null ? stand.yo() : frame.drawnPosition.y;
                  double y = stand != null ? stand.y() : frame.drawnPosition.y;
                  float yaw = stand != null ? Mth.rotLerp(frame.partialTick, stand.yawO(), stand.yaw()) : 0.0F;
                  if (AttitudeSolver.pose(
                     st, cfg, frame.write, boneName, bone, pt, yO, y, yaw, frame.modelToStand(), entity == null ? Double.NaN : entity.getBbHeight()
                  )) {
                     if (body != null && FaunaLayers.drawing(FaunaLayers.RIG)) {
                        draw(body, st, Mth.lerp(pt, st.pitchO, st.pitch), Mth.lerp(pt, st.rollO, st.roll));
                     }
                  }
               }
            }
         }
      }
   }

   public static void applyBody(RigFrame frame) {
      AttitudeComponent st = AttitudeComponent.of(frame.body);
      if (st != null) {
         AttitudeSolver.applyBody(st, frame.steps.body, frame.partialTick, frame.write, frame.skeleton);
      }
   }

   public static Map<String, float[]> bodyWrites(FaunaBase body) {
      AttitudeComponent st = AttitudeComponent.of(body);
      return st == null ? Map.of() : st.bodyWrites;
   }

   private static void draw(FaunaBase body, AttitudeComponent st, double pitch, double roll) {
      int id = body.getId();
      Footing foot = body.footing();

      for (int i = 0; i < st.probes.length; i++) {
         Attitude.Probe p = st.probes[i];
         if (p != null) {
            boolean found = !Double.isNaN(st.grounds[i]);
            double y = found ? st.grounds[i] : st.centreY;
            cross(foot, id, p.x(), y, p.z(), 0.25F, found ? 0.2F : 1.0F, found ? 1.0F : (st.voids[i] ? 0.85F : 0.2F), 0.2F);
            line(foot, id, p.x(), st.centreY - st.bands[i], p.z(), p.x(), st.centreY + st.starts[i], p.z(), 0.3F, 0.3F, 0.6F);
         }
      }

      double py = Double.isNaN(st.cross.height()) ? st.centreY : st.cross.height();
      float yaw = foot.yaw();
      double sin = Math.sin(Math.toRadians(yaw));
      double cos = Math.cos(Math.toRadians(yaw));
      double halfF = Math.max(st.forwardArm, st.backArm);
      double halfR = st.sideArm;
      double[][] corners = new double[][]{{halfR, halfF}, {-halfR, halfF}, {-halfR, -halfF}, {halfR, -halfF}};
      double[] wx = new double[4];
      double[] wy = new double[4];
      double[] wz = new double[4];

      for (int ix = 0; ix < 4; ix++) {
         double r = corners[ix][0];
         double f = corners[ix][1];
         wx[ix] = st.centreX + f * -sin + r * -cos;
         wz[ix] = st.centreZ + f * cos + r * -sin;
         wy[ix] = py - f * Math.tan(pitch) + r * Math.tan(roll);
      }

      for (int ix = 0; ix < 4; ix++) {
         int j = (ix + 1) % 4;
         line(foot, id, wx[ix], wy[ix], wz[ix], wx[j], wy[j], wz[j], 1.0F, 0.0F, 1.0F);
      }

      cross(foot, id, st.centreX, py, st.centreZ, 0.2F, 1.0F, 0.0F, 1.0F);
   }

   private static void cross(Footing foot, int id, double x, double y, double z, float size, float r, float g, float b) {
      Vec3 at = foot.toWorld(new Vec3(x, y, z));
      LegReachDebugRenderer.cross(id, at.x(), at.y, at.z(), size, r, g, b);
   }

   private static void line(Footing foot, int id, double x0, double y0, double z0, double x1, double y1, double z1, float r, float g, float b) {
      Vec3 from = foot.toWorld(new Vec3(x0, y0, z0));
      Vec3 to = foot.toWorld(new Vec3(x1, y1, z1));
      LegReachDebugRenderer.line(id, from.x, from.y, from.z, to.x, to.y, to.z, r, g, b);
   }

   public static String snapshot(FaunaBase body) {
      AttitudeComponent st = AttitudeComponent.of(body);
      if (st == null) {
         return "no attitude has run for this entity (no steps.attitude block, or no root chain)";
      } else {
         StringBuilder sb = new StringBuilder();
         sb.append(
            String.format(
               Locale.ROOT,
               "gate=%s forced=%s%s | writes: %s | probes fwd=%.2f back=%.2f side=%.2f box reach=%.2f max slope=%.0f° | %s",
               st.gate,
               AttitudeSolver.forced(),
               st.falling
                  ? (
                     st.dropping
                        ? " ALOFT, walked off (no rays, height carried with the entity, feet let go)"
                        : " ALOFT (no rays, height carried with the entity)"
                  )
                  : "",
               st.writes == null ? "?" : st.writes,
               st.forwardArm,
               st.backArm,
               st.sideArm,
               st.reach,
               Math.toDegrees(st.maxSlope),
               st.reused > 0 ? "still: answers reused " + st.reused + " ticks" : "cast this tick"
            )
         );
         sb.append(
            String.format(
               Locale.ROOT,
               "\n  cross pitch=%s (%s) roll=%s (%s) height=%s | gradient (%.3f, %.3f) per block",
               deg(st.cross.pitch()),
               st.cross.along(),
               deg(st.cross.roll()),
               st.cross.across(),
               Double.isNaN(st.cross.height()) ? " - " : String.format(Locale.ROOT, "%.2f", st.cross.height()),
               st.cross.gradX(),
               st.cross.gradZ()
            )
         );
         sb.append(
            String.format(
               Locale.ROOT,
               "\n  lean v=%.3f ω=%s asked=%s | body (eased) pitch=%s roll=%s lean=%s height=%s | jitter pitch %s/tick | hold %s",
               st.speed,
               deg(st.yawRate),
               deg(st.leanRaw),
               deg(st.pitch),
               deg(st.roll),
               deg(st.lean),
               Double.isNaN(st.height) ? " - " : String.format(Locale.ROOT, "%.2f", st.height),
               deg(st.jitterPitch),
               LimbDebug.shift ? "on" : "off"
            )
         );
         sb.append(
            String.format(
               Locale.ROOT,
               "\n  wrote=%s rot=(%s, %s, %s) pos=(%.2f, %.2f, %.2f) px",
               st.wrote,
               deg(st.write.rotX()),
               deg(st.write.rotY()),
               deg(st.write.rotZ()),
               st.write.posX(),
               st.write.posY(),
               st.write.posZ()
            )
         );
         sb.append(String.format(Locale.ROOT, "\n  centre (%.2f, %.2f, %.2f):", st.centreX, st.centreY, st.centreZ));

         for (int i = 0; i < st.probes.length; i++) {
            Attitude.Probe p = st.probes[i];
            if (p == null) {
               sb.append(' ').append(PROBE_NAMES[i]).append("[not asked]");
            } else {
               sb.append(
                  String.format(
                     Locale.ROOT,
                     " %s[x%.2f z%.2f %s dig ≤%.2f down %.2f]",
                     PROBE_NAMES[i],
                     p.x(),
                     p.z(),
                     Double.isNaN(st.grounds[i])
                        ? (st.voids[i] ? "VOID" : "WALL, abstains")
                        : String.format(Locale.ROOT, "ground=%.2f (%+.2f)", st.grounds[i], st.grounds[i] - st.centreY),
                     st.ups[i],
                     st.bands[i]
                  )
               );
            }
         }

         return sb.toString();
      }
   }

   private static String deg(double rad) {
      return Double.isNaN(rad) ? " - " : String.format(Locale.ROOT, "%+.1f°", Math.toDegrees(rad));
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
