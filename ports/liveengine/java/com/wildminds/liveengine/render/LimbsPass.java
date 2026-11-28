package com.wildminds.liveengine.render;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.body.grip.Grip;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.LimbReachComponent;

final class LimbsPass implements RigPass {
   @Override
   public String name() {
      return "limbs";
   }

   @Override
   public void solve(RigFrame frame) {
      if (frame.body instanceof FaunaBase) {
         if (!RigLod.of((FaunaBase)frame.body).legsActive()) {
            return;
         }
      } else if (frame.body.animEntity() != null && !RigLod.of(frame.body.animEntity()).legsActive()) {
         return;
      }

      Entity carried = frame.body.animEntity();
      if (carried == null || (!carried.isPassenger() || carried.getVehicle() instanceof Player) && !Grip.held(carried)) {
         LimbReachComponent reach = LimbReachComponent.of(frame.body);
         if (reach != null) {
            for (String bone : reach.applyReach(frame.skeleton, frame.drawnStand(), frame.modelToStand(), frame.partialTick)) {
               FaunaProceduralAnimator.capture(frame, bone);
            }
         }
      }
   }
}
