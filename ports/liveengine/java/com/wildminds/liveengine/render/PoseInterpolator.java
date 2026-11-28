package com.wildminds.liveengine.render;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.sample.PoseCadence;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.util.PerfClock;

public final class PoseInterpolator {
   private static volatile PoseInterpolator.Path path = PoseInterpolator.Path.TICK;
   public static final PerfClock.Section CLOCK = PerfClock.client("anim.pose");
   private static final Map<Integer, PoseInterpolator.State> STATES = new ConcurrentHashMap<>();

   private PoseInterpolator() {
   }

   public static PoseInterpolator.Path path() {
      return path;
   }

   public static void path(PoseInterpolator.Path value) {
      path = value == null ? PoseInterpolator.Path.TICK : value;
   }

   private static void readMarks(Bone[] bones, byte[] marks) {
      for (int i = 0; i < bones.length; i++) {
         marks[i] = (byte)bones[i].changed();
      }
   }

   private static void restoreMarks(Bone[] bones, byte[] marks) {
      for (int i = 0; i < bones.length; i++) {
         bones[i].changed(marks[i]);
      }
   }

   public static boolean evaluate(FaunaBase body, Skeleton model, float partialTick) {
      return evaluate(body.getId(), body.tickCount, forced(body), model, partialTick);
   }

   private static boolean forced(FaunaBase body) {
      return body.isVehicle();
   }

   public static boolean blended(FaunaBase body) {
      return path == PoseInterpolator.Path.TICK && !forced(body);
   }

   public static boolean evaluate(int entityId, int tickCount, boolean forced, Skeleton model, float partialTick) {
      if (path == PoseInterpolator.Path.TICK && model != null) {
         long t0 = CLOCK.start();

         boolean var8;
         try {
            PoseInterpolator.State state = STATES.computeIfAbsent(entityId, id -> new PoseInterpolator.State());
            state.resolve(model);
            if (!state.cadence.due(tickCount, state.bones.length, forced)) {
               state.cadence.blend(partialTick, state.scratch);
               write(state.bones, state.scratch);
               restoreMarks(state.bones, state.marks);
               return false;
            }

            if (state.cadence.primed()) {
               state.cadence.authoritative(state.scratch);
               write(state.bones, state.scratch);
               restoreMarks(state.bones, state.marks);
            }

            var8 = true;
         } finally {
            CLOCK.end(t0);
         }

         return var8;
      } else {
         return true;
      }
   }

   public static void captured(FaunaBase body, Skeleton model, float partialTick) {
      captured(body.getId(), body.tickCount, forced(body), model, partialTick);
   }

   public static void captured(int entityId, int tickCount, boolean forced, Skeleton model, float partialTick) {
      if (path == PoseInterpolator.Path.TICK && model != null) {
         PoseInterpolator.State state = STATES.get(entityId);
         if (state != null && state.forModel == model) {
            long t0 = CLOCK.start();

            try {
               read(state.bones, state.scratch);
               readMarks(state.bones, state.marks);
               state.cadence.capture(state.scratch, state.bones.length, tickCount);
               if (!forced) {
                  state.cadence.blend(partialTick, state.scratch);
                  write(state.bones, state.scratch);
                  restoreMarks(state.bones, state.marks);
                  return;
               }
            } finally {
               CLOCK.end(t0);
            }
         }
      }
   }

   public static void refreshMarks(int entityId, Skeleton model) {
      if (path == PoseInterpolator.Path.TICK && model != null) {
         PoseInterpolator.State state = STATES.get(entityId);
         if (state != null && state.forModel == model) {
            readMarks(state.bones, state.marks);
         }
      }
   }

   public static void forget(int entityId) {
      STATES.remove(entityId);
   }

   public static void clear() {
      STATES.clear();
   }

   public static int tracked() {
      return STATES.size();
   }

   private static void read(Bone[] bones, float[] out) {
      int i = 0;

      for (Bone b : bones) {
         out[i++] = b.getRotX();
         out[i++] = b.getRotY();
         out[i++] = b.getRotZ();
         out[i++] = b.getPosX();
         out[i++] = b.getPosY();
         out[i++] = b.getPosZ();
         out[i++] = b.getScaleX();
         out[i++] = b.getScaleY();
         out[i++] = b.getScaleZ();
      }
   }

   private static void write(Bone[] bones, float[] in) {
      int i = 0;

      for (Bone b : bones) {
         b.setRotX(in[i++]);
         b.setRotY(in[i++]);
         b.setRotZ(in[i++]);
         b.setPosX(in[i++]);
         b.setPosY(in[i++]);
         b.setPosZ(in[i++]);
         b.setScaleX(in[i++]);
         b.setScaleY(in[i++]);
         b.setScaleZ(in[i++]);
      }
   }

   public static enum Path {
      TICK,
      FRAME;
   }

   private static final class State {
      final PoseCadence cadence = new PoseCadence();
      Skeleton forModel;
      Bone[] bones = new Bone[0];
      float[] scratch = new float[0];
      byte[] marks = new byte[0];

      void resolve(Skeleton model) {
         if (model != this.forModel) {
            this.forModel = model;
            this.bones = model.getBonesByName().values().toArray(new Bone[0]);
            this.scratch = new float[this.bones.length * 9];
            this.marks = new byte[this.bones.length];
            this.cadence.reset();
         }
      }
   }
}
