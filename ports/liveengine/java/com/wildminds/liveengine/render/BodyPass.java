package com.wildminds.liveengine.render;

import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;

final class BodyPass implements RigPass {
   @Override
   public String name() {
      return "body";
   }

   @Override
   public void solve(RigFrame frame) {
      AttitudePass.applyBody(frame);
   }
}
