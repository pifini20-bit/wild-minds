package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FinComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageFins {
   private final boolean held;

   public ControlMessageFins(boolean held) {
      this.held = held;
   }

   public static void encode(ControlMessageFins message, FriendlyByteBuf buffer) {
      buffer.writeBoolean(message.held);
   }

   public static ControlMessageFins decode(FriendlyByteBuf buffer) {
      return new ControlMessageFins(buffer.readBoolean());
   }

   public static void handle(ControlMessageFins message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(context.sender());
         FinComponent fins = body == null ? null : body.componentRegistry.get(FinComponent.class);
         if (fins != null) {
            fins.hold(context.sender(), message.held);
         }
      });
   }
}
