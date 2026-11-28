package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.LockComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageLock {
   private final int targetId;

   public ControlMessageLock(int targetId) {
      this.targetId = targetId;
   }

   public static void encode(ControlMessageLock message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.targetId);
   }

   public static ControlMessageLock decode(FriendlyByteBuf buffer) {
      return new ControlMessageLock(buffer.readVarInt());
   }

   public static void handle(ControlMessageLock message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(context.sender());
         LockComponent lock = body == null ? null : body.componentRegistry.get(LockComponent.class);
         if (lock != null) {
            lock.lock(context.sender(), message.targetId);
         }
      });
   }
}
