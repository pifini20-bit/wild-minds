package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.RollComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageDodge {
   private final int side;
   private final float gain;

   public ControlMessageDodge(int side, float gain) {
      this.side = side;
      this.gain = gain;
   }

   public static void encode(ControlMessageDodge message, FriendlyByteBuf buffer) {
      buffer.writeByte(message.side);
      buffer.writeFloat(message.gain);
   }

   public static ControlMessageDodge decode(FriendlyByteBuf buffer) {
      return new ControlMessageDodge(buffer.readByte(), buffer.readFloat());
   }

   public static void handle(ControlMessageDodge message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(context.sender());
         if (body != null) {
            RollComponent roll = body.componentRegistry.get(RollComponent.class);
            if (roll != null) {
               roll.serverDodge(message.side, message.gain);
            }
         }
      });
   }
}
