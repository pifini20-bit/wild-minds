package com.wildminds.liveengine.render;

import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.LegTurnComponent;

final class LegTurnPass implements RigPass {
   @Override
   public String name() {
      return "leg_turn";
   }

   @Override
   public void solve(RigFrame frame) {
      if (frame.body instanceof FaunaBase body) {
         LegTurnComponent turn = body.componentRegistry.get(LegTurnComponent.class);
         if (turn != null) {
            turn.turn().write(frame.write, frame.spec.prefixes(), frame.partialTick, turn::writtenOn);
         }
      }
   }
}
