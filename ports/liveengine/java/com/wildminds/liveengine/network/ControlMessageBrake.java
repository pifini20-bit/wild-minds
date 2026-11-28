package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.RiderInputComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageBrake {
   private final boolean isBraking;

   public ControlMessageBrake(boolean isBraking) {
      this.isBraking = isBraking;
   }

   public static void encode(ControlMessageBrake message, FriendlyByteBuf buffer) {
      buffer.writeBoolean(message.isBraking);
   }

   public static ControlMessageBrake decode(FriendlyByteBuf buffer) {
      return new ControlMessageBrake(buffer.readBoolean());
   }

   public static void handle(ControlMessageBrake message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(context.sender());
         if (body != null) {
            RiderInputComponent riderInput = body.componentRegistry.get(RiderInputComponent.class);
            if (riderInput != null) {
               riderInput.setBraking(message.isBraking);
            }
         }
      });
   }
}
