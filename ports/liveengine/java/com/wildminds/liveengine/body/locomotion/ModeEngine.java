package com.wildminds.liveengine.body.locomotion;

import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.IFaunaComponent;

public interface ModeEngine extends IFaunaComponent {
   LocomotionMode mode();

   void tick(SteeringIntent var1);

   @Override
   default void onAttach(FaunaBase host) {
   }

   @Override
   default void serverTick() {
   }
}
