package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageDismount {
   public static void encode(ControlMessageDismount message, FriendlyByteBuf buffer) {
   }

   public static ControlMessageDismount decode(FriendlyByteBuf buffer) {
      return new ControlMessageDismount();
   }

   public static void handle(ControlMessageDismount message, PacketContext context) {
      context.enqueueWork(() -> {
         ServerPlayer player = context.sender();
         if (player != null) {
            if (player.getVehicle() instanceof FaunaBase) {
               player.stopRiding();
            }
         }
      });
   }
}
