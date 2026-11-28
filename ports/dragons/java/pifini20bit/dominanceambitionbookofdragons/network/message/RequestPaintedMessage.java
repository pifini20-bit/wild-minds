package pifini20bit.dominanceambitionbookofdragons.network.message;

import com.wildminds.liveengine.platform.net.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;

public class RequestPaintedMessage {
   public static void encode(RequestPaintedMessage message, FriendlyByteBuf buffer) {
   }

   public static RequestPaintedMessage decode(FriendlyByteBuf buffer) {
      return new RequestPaintedMessage();
   }

   public static void handle(RequestPaintedMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         ServerPlayer player = context.sender();
         if (player != null) {
            ControlNetwork.sendToPlayer(PaintedDragonsMessage.of(player), player);
         }
      });
   }
}
