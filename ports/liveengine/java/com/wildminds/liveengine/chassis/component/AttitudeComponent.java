package com.wildminds.liveengine.chassis.component;

import com.wildminds.liveengine.anim.core.limb.AttitudeState;
import com.wildminds.liveengine.anim.rig.RiggedBody;
import com.wildminds.liveengine.chassis.FaunaBase;

public final class AttitudeComponent extends AttitudeState implements IFaunaComponent {
   public static AttitudeComponent of(FaunaBase body) {
      return body == null ? null : body.componentRegistry.get(AttitudeComponent.class);
   }

   public static AttitudeComponent of(RiggedBody body) {
      if (body instanceof FaunaBase fauna) {
         return of(fauna);
      } else {
         return body != null && body.animAttitude() instanceof AttitudeComponent ac ? ac : null;
      }
   }

   @Override
   public void onAttach(FaunaBase host) {
   }
}
