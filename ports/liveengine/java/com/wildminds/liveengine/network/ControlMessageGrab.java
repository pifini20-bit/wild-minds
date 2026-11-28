package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.GripComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageGrab {
   private final boolean down;

   public ControlMessageGrab(boolean down) {
      this.down = down;
   }

   public static void encode(ControlMessageGrab message, FriendlyByteBuf buffer) {
      buffer.writeBoolean(message.down);
   }

   public static ControlMessageGrab decode(FriendlyByteBuf buffer) {
      return new ControlMessageGrab(buffer.readBoolean());
   }

   public static void handle(ControlMessageGrab message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(context.sender());
         if (body != null) {
            GripComponent grip = body.grip();
            if (grip != null) {
               grip.riderKey(message.down);
            }
         }
      });
   }
}
