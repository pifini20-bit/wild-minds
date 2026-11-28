package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageSecondaryAbility {
   public static void encode(ControlMessageSecondaryAbility message, FriendlyByteBuf buffer) {
   }

   public static ControlMessageSecondaryAbility decode(FriendlyByteBuf buffer) {
      return new ControlMessageSecondaryAbility();
   }

   public static void handle(ControlMessageSecondaryAbility message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(context.sender());
         if (body != null) {
            body.activateSecondaryAbility(context.sender());
         }
      });
   }
}
