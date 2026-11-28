package com.wildminds.liveengine.render;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;
import com.wildminds.liveengine.anim.clip.ClipPlayer;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.Track;
import com.wildminds.liveengine.anim.core.eyes.Eyes;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.chassis.FaunaAnimator;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.FaunaHeadTrackingSystem;
import com.wildminds.liveengine.fauna.api.PoseFlag;

final class EyesPass implements RigPass {
   private static final Map<Integer, Map<String, float[]>> MEMORY = new ConcurrentHashMap<>();

   @Override
   public String name() {
      return "eyes";
   }

   static void forget(int entityId) {
      MEMORY.remove(entityId);
   }

   @Override
   public void solve(RigFrame frame) {
      if (frame.body instanceof FaunaBase body) {
         Eyes.Spec spec = frame.spec.eyes();
         if (!spec.isEmpty() && !body.hasFaunaPose(PoseFlag.SLEEPING) && !body.getSyncedIsIncapacitated()) {
            Eyes.solve(
               new EyesPass.Look(body),
               spec,
               frame.skeleton,
               frame.write,
               frame.spec.chain("head"),
               frame.spec.prefixes(),
               frame.partialTick,
               MEMORY.computeIfAbsent(body.getId(), id -> new HashMap<>()),
               RigGeometry::boxes
            );
         }
      }
   }

   private record Look(FaunaBase body) implements Eyes.Body {
      @Override
      public int id() {
         return this.body.getId();
      }

      @Override
      public float ticks(float partialTick) {
         return this.body.tickCount + partialTick;
      }

      @Override
      public float mood(float partialTick) {
         return this.body.eyeState().mood(partialTick);
      }

      @Override
      public float[] look(float partialTick) {
         FaunaHeadTrackingSystem head = this.body.getHeadTrackingSystem();
         boolean ridden = this.body.getControllingPassenger() instanceof Player;
         float yaw = this.body.getNetworkHeadYaw();
         float pitch = this.body.getNetworkHeadPitch();
         if (ridden) {
            yaw = head == null ? 0.0F : head.getSmoothedHeadYaw();
            pitch = head == null ? 0.0F : head.getSmoothedHeadPitch();
         }

         return new float[]{yaw, pitch};
      }

      @Override
      public boolean focused() {
         FaunaHeadTrackingSystem.LookPriority rung = this.body.getNetworkLookRung();
         return rung != FaunaHeadTrackingSystem.LookPriority.NONE && rung != FaunaHeadTrackingSystem.LookPriority.AMBIENT;
      }

      @Override
      public float[] headLook(String prefix, float partialTick) {
         return this.body.getHeadTrackingSystem().gazes().angles(prefix, partialTick);
      }

      @Override
      public int keyed(String pupil) {
         ClipPlayer player = FaunaAnimator.playerOf(this.body);
         if (player == null) {
            return 0;
         } else {
            int keyed = 0;

            for (Clip playing : player.playing()) {
               for (Track track : playing.tracks()) {
                  if (pupil.equals(track.bone())) {
                     if (track.moves()) {
                        keyed |= 1;
                     }

                     if (track.scales()) {
                        keyed |= 2;
                     }
                  }
               }
            }

            return keyed;
         }
      }
   }
}
