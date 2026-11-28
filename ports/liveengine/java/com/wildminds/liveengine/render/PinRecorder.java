package com.wildminds.liveengine.render;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.body.BodyPlan;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FaunaFlightRotationComponent;
import com.wildminds.liveengine.platform.Logs;

public final class PinRecorder {
   private static final Logger LOGGER = Logs.get();
   private static final Map<Integer, PinRecorder.Recording> RECORDINGS = new ConcurrentHashMap<>();
   private static volatile Path last;
   private static volatile int lastRows;
   static final RigPass IN = new RigPass() {
      @Override
      public String name() {
         return "pin_in";
      }

      @Override
      public void solve(RigFrame frame) {
         Entity self = frame.body.animEntity();
         PinRecorder.Recording r = self == null ? null : PinRecorder.RECORDINGS.get(self.getId());
         if (r != null && frame.skeleton != null) {
            synchronized (PinRecorder.class) {
               if (!r.opened) {
                  PinRecorder.open(r, frame, self);
               }

               r.authored = PinRecorder.orientations(r, frame.skeleton, null);
               r.authoredTick = self.tickCount;
            }
         }
      }
   };
   static final RigPass OUT = new RigPass() {
      @Override
      public String name() {
         return "pin_out";
      }

      @Override
      public void solve(RigFrame frame) {
         Entity self = frame.body.animEntity();
         PinRecorder.Recording r = self == null ? null : PinRecorder.RECORDINGS.get(self.getId());
         if (r != null && frame.skeleton != null) {
            synchronized (PinRecorder.class) {
               if (!r.opened) {
                  PinRecorder.open(r, frame, self);
               }

               if (r.csv != null) {
                  PinRecorder.write(r, frame, self);
               }
            }
         }
      }
   };

   private PinRecorder() {
   }

   public static synchronized void start(int entityId, String label) {
      stop(entityId);
      RECORDINGS.put(entityId, new PinRecorder.Recording(label));
   }

   public static synchronized void stop(int entityId) {
      PinRecorder.Recording r = RECORDINGS.remove(entityId);
      if (r != null) {
         WatchFiles.close(r.csv);
         last = r.path;
         lastRows = r.rows;
      }
   }

   public static synchronized void stop() {
      for (Integer id : List.copyOf(RECORDINGS.keySet())) {
         stop(id);
      }
   }

   public static boolean recording(int entityId) {
      return RECORDINGS.containsKey(entityId);
   }

   public static Path file() {
      return last;
   }

   public static int rows() {
      return lastRows;
   }

   private static void open(PinRecorder.Recording r, RigFrame frame, Entity self) {
      r.opened = true;
      BodyPlan plan = self instanceof FaunaBase body ? body.bodyPlan() : null;
      List<String> prefixes = plan == null ? frame.spec.prefixes() : plan.prefixes();
      List<String> out = new ArrayList<>();

      for (String chain : new String[]{"root", "spine", "neck", "head", "tail", "tail_fork"}) {
         List<String> names = plan == null ? frame.spec.chain(chain) : plan.chain(chain);

         for (String prefix : prefixes) {
            for (String bone : names) {
               String full = prefix + bone;
               if (frame.skeleton.getBoneOrNull(full) != null && !out.contains(full)) {
                  out.add(full);
               }
            }
         }
      }

      r.bones = List.copyOf(out);
      StringBuilder header = new StringBuilder(
         "tick,partial,mode,x,y,z,body_yaw,transport,grounded,flying,aquatic,asleep,ridden,speed,omega_x,omega_y,omega_z,look_yaw,look_pitch,attitude_pitch,attitude_roll,in_tick"
      );

      for (String b : r.bones) {
         for (String c : new String[]{"iqx", "iqy", "iqz", "iqw", "oqx", "oqy", "oqz", "oqw", "wx", "wy", "wz"}) {
            header.append(',').append(b).append('.').append(c);
         }
      }

      WatchFiles.Opened opened = WatchFiles.open("pins", r.name, self.getId(), header.toString(), LOGGER, "[Pin]");
      r.csv = opened == null ? null : opened.writer();
      r.path = opened == null ? null : opened.path();
   }

   private static float[] orientations(PinRecorder.Recording r, Skeleton skeleton, RigFrame world) {
      float[] out = new float[r.bones.size() * (world == null ? 4 : 7)];
      int k = 0;
      Matrix4f accum = new Matrix4f();
      Quaternionf q = new Quaternionf();

      for (String name : r.bones) {
         Bone bone = skeleton.getBoneOrNull(name);
         accum.identity();
         if (bone != null) {
            for (Bone a : BoneFk.ancestorsTopDown(bone, skeleton)) {
               BoneFk.mulLocal(accum, a);
            }
         }

         BoneFk.orthonormalRotation(accum, q);
         out[k++] = q.x;
         out[k++] = q.y;
         out[k++] = q.z;
         out[k++] = q.w;
         if (world != null) {
            Vector3f joint = bone == null
               ? new Vector3f()
               : accum.transformPosition(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F, new Vector3f());
            world.modelToWorld.transformPosition(joint);
            out[k++] = (float)(joint.x + world.drawnPosition.x);
            out[k++] = (float)(joint.y + world.drawnPosition.y);
            out[k++] = (float)(joint.z + world.drawnPosition.z);
         }
      }

      return out;
   }

   private static void write(PinRecorder.Recording r, RigFrame frame, Entity self) {
      FaunaBase body = self instanceof FaunaBase b ? b : null;
      float[] drawn = orientations(r, frame.skeleton, frame);
      StringBuilder row = new StringBuilder(256 + r.bones.size() * 96);
      double speed = Math.hypot(self.getX() - self.xo, self.getZ() - self.zo);
      Vec3 omega = Vec3.ZERO;
      float lookYaw = 0.0F;
      float lookPitch = 0.0F;
      if (body != null) {
         FaunaFlightRotationComponent rot = body.componentRegistry.get(FaunaFlightRotationComponent.class);
         if (rot != null) {
            omega = rot.getLocalOmegaAtLag(0, frame.partialTick);
         }

         lookYaw = body.getHeadTrackingSystem().getSmoothedHeadYaw();
         lookPitch = body.getHeadTrackingSystem().getSmoothedHeadPitch();
      }

      row.append(self.tickCount)
         .append(',')
         .append(f(frame.partialTick))
         .append(',')
         .append("axial")
         .append(',')
         .append(f(self.getX()))
         .append(',')
         .append(f(self.getY()))
         .append(',')
         .append(f(self.getZ()))
         .append(',')
         .append(f(body == null ? self.getYRot() : body.yBodyRot))
         .append(',')
         .append(body == null ? "-" : body.getTransportMode())
         .append(',')
         .append(self.onGround())
         .append(',')
         .append(body != null && body.isFlying())
         .append(',')
         .append(body != null && body.isAquatic())
         .append(',')
         .append(body != null && body.asleep())
         .append(',')
         .append(self.isVehicle())
         .append(',')
         .append(f(speed))
         .append(',')
         .append(f(omega.x))
         .append(',')
         .append(f(omega.y))
         .append(',')
         .append(f(omega.z))
         .append(',')
         .append(f(lookYaw))
         .append(',')
         .append(f(lookPitch))
         .append(',')
         .append(f(body == null ? 0.0 : AttitudePass.pitchDegrees(body)))
         .append(',')
         .append(f(body == null ? 0.0 : Math.toDegrees(AttitudePass.rollRadians(body))))
         .append(',')
         .append(r.authoredTick);

      for (int i = 0; i < r.bones.size(); i++) {
         for (int c = 0; c < 4; c++) {
            row.append(',').append(i * 4 + c < r.authored.length ? f(r.authored[i * 4 + c]) : "");
         }

         for (int c = 0; c < 7; c++) {
            row.append(',').append(f(drawn[i * 7 + c]));
         }
      }

      try {
         r.csv.write(row.append('\n').toString());
         r.rows++;
      } catch (IOException var13) {
         LOGGER.warn("[Pin] write failed", var13);
         WatchFiles.close(r.csv);
         r.csv = null;
      }
   }

   private static String f(double v) {
      return String.format(Locale.ROOT, "%.5f", v);
   }

   private static final class Recording {
      final String name;
      BufferedWriter csv;
      Path path;
      int rows;
      List<String> bones = List.of();
      float[] authored = new float[0];
      int authoredTick = Integer.MIN_VALUE;
      boolean opened;

      Recording(String name) {
         this.name = name;
      }
   }
}
