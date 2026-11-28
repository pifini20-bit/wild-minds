package com.wildminds.liveengine.platform.fabric;

import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import com.wildminds.liveengine.platform.net.PacketContext;

/** The client's half of the engine's channels (loaded only on the client). */
final class FabricClientNetwork {
   static final PacketContext CONTEXT = new PacketContext() {
      @Override
      public void enqueueWork(Runnable work) {
         Minecraft.getInstance().execute(work);
      }

      @Nullable
      @Override
      public ServerPlayer sender() {
         return null;
      }
   };

   private FabricClientNetwork() {
   }

   static void receive(CustomPacketPayload.Type<FabricNetwork.Message> type, Consumer<FabricNetwork.Message> handler) {
      ClientPlayNetworking.registerGlobalReceiver(type, (m, context) -> handler.accept(m));
   }

   static void send(FabricNetwork.Message message) {
      ClientPlayNetworking.send(message);
   }
}
