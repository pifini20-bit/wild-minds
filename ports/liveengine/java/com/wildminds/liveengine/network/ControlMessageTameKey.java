package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.RiderInputComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageTameKey {
   private final int dir;

   public ControlMessageTameKey(int dir) {
      this.dir = dir;
   }

   public static void encode(ControlMessageTameKey message, FriendlyByteBuf buffer) {
      buffer.writeByte(message.dir);
   }

   public static ControlMessageTameKey decode(FriendlyByteBuf buffer) {
      return new ControlMessageTameKey(buffer.readByte());
   }

   public static void handle(ControlMessageTameKey message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.ridden(context.sender());
         if (body != null) {
            RiderInputComponent riderInput = body.componentRegistry.get(RiderInputComponent.class);
            if (riderInput != null) {
               riderInput.pressTameKey(message.dir);
            }
         }
      });
   }
}
