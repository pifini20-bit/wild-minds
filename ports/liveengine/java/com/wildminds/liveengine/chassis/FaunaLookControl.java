package com.wildminds.liveengine.chassis;

import net.minecraft.world.entity.ai.control.LookControl;
import com.wildminds.liveengine.body.state.TransportMode;

public class FaunaLookControl extends LookControl {
   private final FaunaBase body;

   public FaunaLookControl(FaunaBase body) {
      super(body);
      this.body = body;
   }

   protected boolean resetXRotOnTick() {
      return !this.body.isFlying() && this.body.getTransportMode() != TransportMode.AQUATIC;
   }
}
