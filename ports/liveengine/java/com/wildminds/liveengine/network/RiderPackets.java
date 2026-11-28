package com.wildminds.liveengine.network;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import com.wildminds.liveengine.chassis.FaunaBase;

public final class RiderPackets {
   private RiderPackets() {
   }

   @Nullable
   public static FaunaBase driven(@Nullable ServerPlayer sender) {
      if (sender != null && sender.getVehicle() instanceof FaunaBase body) {
         return body.getControllingPassenger() == sender ? body : null;
      } else {
         return null;
      }
   }

   @Nullable
   public static FaunaBase ridden(@Nullable ServerPlayer sender) {
      if (sender != null && sender.getVehicle() instanceof FaunaBase body) {
         return body.ridingPlayer() == sender ? body : null;
      } else {
         return null;
      }
   }
}
