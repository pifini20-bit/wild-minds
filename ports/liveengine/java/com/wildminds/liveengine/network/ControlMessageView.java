package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.LockComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageView {
   private final boolean on;
   private final float yaw;
   private final float pitch;

   public ControlMessageView(boolean on, float yaw, float pitch) {
      this.on = on;
      this.yaw = yaw;
      this.pitch = pitch;
   }

   public static void encode(ControlMessageView message, FriendlyByteBuf buffer) {
      buffer.writeBoolean(message.on);
      buffer.writeFloat(message.yaw);
      buffer.writeFloat(message.pitch);
   }

   public static ControlMessageView decode(FriendlyByteBuf buffer) {
      return new ControlMessageView(buffer.readBoolean(), buffer.readFloat(), buffer.readFloat());
   }

   public static void handle(ControlMessageView message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(context.sender());
         LockComponent lock = body == null ? null : body.componentRegistry.get(LockComponent.class);
         if (lock != null) {
            lock.view(context.sender(), message.on, message.yaw, message.pitch);
         }
      });
   }
}
