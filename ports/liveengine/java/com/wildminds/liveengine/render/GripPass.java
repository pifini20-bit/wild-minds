package com.wildminds.liveengine.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Quaternionf;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.body.grip.GripSpec;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.GripComponent;
import com.wildminds.liveengine.chassis.component.LimbReachComponent;
import com.wildminds.liveengine.debug.client.GripWatch;

final class GripPass implements RigPass {
   @Override
   public String name() {
      return "grip";
   }

   @Override
   public void solve(RigFrame frame) {
      if (frame.body instanceof FaunaBase body) {
         GripComponent grip = body.grip();
         if (grip != null) {
            GripSpec spec = grip.spec();
            if (spec.grips()) {
               float weight = grip.shownWeight(frame.partialTick);
               if (!(weight <= 0.0F)) {
                  float forced = GripWatch.weight;
                  if (!Float.isNaN(forced)) {
                     weight = forced;
                  }

                  Quaternionf attitude = frame.modelToWorld.getNormalizedRotation(new Quaternionf());
                  if (grip.box(frame.partialTick, attitude) != null) {
                     LimbReachComponent reach = LimbReachComponent.of(body);
                     if (reach != null) {
                        for (String bone : reach.applyGrip(
                           frame.skeleton,
                           frame.drawnPosition,
                           frame.modelToWorld,
                           spec,
                           () -> grip.box(frame.partialTick, attitude),
                           weight,
                           grip.closing(),
                           frame.partialTick
                        )) {
                           FaunaProceduralAnimator.capture(frame, bone);
                        }

                        LocalPlayer me = Minecraft.getInstance().player;
                        if (me != null) {
                           grip.reportStance(me.getId());
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
