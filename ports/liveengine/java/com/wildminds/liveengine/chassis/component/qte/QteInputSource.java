package com.wildminds.liveengine.chassis.component.qte;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.RiderInputComponent;
import com.wildminds.liveengine.qte.QteInput;

public final class QteInputSource {
   private QteInputSource() {
   }

   public static QteInput read(FaunaBase body) {
      RiderInputComponent input = body.componentRegistry.get(RiderInputComponent.class);
      if (input == null) {
         return QteInput.NONE;
      } else {
         float axisX = Mth.clamp(input.getStrafe(), -1.0F, 1.0F);
         float axisY = Mth.clamp(input.getForward(), -1.0F, 1.0F);
         boolean primary = input.boostHeld();
         boolean secondary = input.sprintHeld();
         int pressed = input.tameKey();
         int presses = input.tameKeyPresses();
         input.drainTameKey();
         return new QteInput(axisX, axisY, primary, secondary, pressed, presses);
      }
   }
}
