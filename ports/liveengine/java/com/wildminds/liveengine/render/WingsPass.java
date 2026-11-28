package com.wildminds.liveengine.render;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.anim.core.wings.WingsStage;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.body.anim.DriveStage;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FaunaFlightRotationComponent;
import com.wildminds.liveengine.chassis.component.RollComponent;
import com.wildminds.liveengine.config.RideSettings;

final class WingsPass implements RigPass {
   private static final Map<Integer, WingsStage.State> STATES = new ConcurrentHashMap<>();

   static void forget(int entityId) {
      STATES.remove(entityId);
   }

   static void forgetAll() {
      STATES.clear();
   }

   @Override
   public String name() {
      return "wings";
   }

   @Override
   public void solve(RigFrame frame) {
      FaunaBase body = (FaunaBase)frame.body;
      FaunaFlightRotationComponent rotation = body.componentRegistry.get(FaunaFlightRotationComponent.class);
      if (rotation != null) {
         WingsStage.State s = STATES.computeIfAbsent(body.getId(), id -> new WingsStage.State());
         WingsStage.solve(
            new WingsPass.Flier(body, rotation, frame),
            s,
            frame.write,
            FaunaProceduralAnimator.first(frame, "left_wing"),
            FaunaProceduralAnimator.first(frame, "right_wing"),
            frame.partialTick
         );
      }
   }

   private record Flier(FaunaBase body, FaunaFlightRotationComponent rotation, RigFrame frame) implements WingsStage.Body {
      @Override
      public int tick() {
         return this.body.tickCount;
      }

      @Override
      public boolean rolling() {
         return this.rotation.isRolling();
      }

      @Override
      public boolean gliding() {
         return this.body.isFlying() && !this.body.isAccelerating() && !this.body.isBoosting() && !this.body.getStateContext().isDiveBreaking();
      }

      @Override
      public boolean bankCountered() {
         return !this.body.isActivelyRolling() || !RideSettings.isBarrelRollEnabled();
      }

      @Override
      public double glideShare() {
         return DriveStage.drives(this.body) ? DriveStage.weight(this.body, "glide") : 1.0;
      }

      @Override
      public boolean rollingOver() {
         RollComponent rolls = this.body.componentRegistry.get(RollComponent.class);
         return rolls != null && rolls.rollingOver();
      }

      @Override
      public float roll(float partialTick) {
         return Mth.wrapDegrees(this.rotation.getRoll(partialTick) + this.rotation.getStrafeLean(partialTick)) * (float) (Math.PI / 180.0);
      }

      @Override
      public float diveShare() {
         if (DriveStage.drives(this.body)) {
            return (float)DriveStage.weight(this.body, "dive");
         } else {
            String layer = this.frame.spec.wings().diveLayer();
            return layer == null ? 0.0F : (float)this.body.getBoneAccessCache().getSmoothedRotation(layer).x;
         }
      }

      @Override
      public boolean divingHard() {
         return !DriveStage.drives(this.body) && this.body.getStateContext().getCalculatedPitch() >= 70.0F;
      }
   }
}
