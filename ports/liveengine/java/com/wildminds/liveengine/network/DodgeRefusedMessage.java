package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.net.PacketContext;
import com.wildminds.liveengine.ride.client.RideClientEvents;

public class DodgeRefusedMessage {
   private final int bodyId;

   public DodgeRefusedMessage(int bodyId) {
      this.bodyId = bodyId;
   }

   public static void encode(DodgeRefusedMessage message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.bodyId);
   }

   public static DodgeRefusedMessage decode(FriendlyByteBuf buffer) {
      return new DodgeRefusedMessage(buffer.readVarInt());
   }

   public static void handle(DodgeRefusedMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         if (Services.platform().isClient()) {
            RideClientEvents.dodgeRefused(message.bodyId);
         }
      });
   }
}
