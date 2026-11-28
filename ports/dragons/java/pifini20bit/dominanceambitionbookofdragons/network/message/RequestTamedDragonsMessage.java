package pifini20bit.dominanceambitionbookofdragons.network.message;

import com.wildminds.liveengine.platform.net.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryProvider;

public class RequestTamedDragonsMessage {
   public static void encode(RequestTamedDragonsMessage message, FriendlyByteBuf buffer) {
   }

   public static RequestTamedDragonsMessage decode(FriendlyByteBuf buffer) {
      return new RequestTamedDragonsMessage();
   }

   public static void handle(RequestTamedDragonsMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         ServerPlayer player = context.sender();
         if (player != null) {
            DragonDiscoveryProvider.syncTamedDragons(player);
         }
      });
   }
}
