package pifini20bit.dominanceambitionbookofdragons.network.message;

import java.util.UUID;
import com.wildminds.liveengine.platform.net.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryData;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;

public class RemovePaintedMessage {
   private final UUID dragon;

   public RemovePaintedMessage(UUID dragon) {
      this.dragon = dragon;
   }

   public static void encode(RemovePaintedMessage message, FriendlyByteBuf buffer) {
      buffer.writeUUID(message.dragon);
   }

   public static RemovePaintedMessage decode(FriendlyByteBuf buffer) {
      return new RemovePaintedMessage(buffer.readUUID());
   }

   public static void handle(RemovePaintedMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         ServerPlayer player = context.sender();
         if (player != null && player.level().getServer() != null) {
            DragonRegistryData.get(player.level().getServer()).painted().letGo(message.dragon, player.getUUID());
            boolean pinned = DiscoveryStore.get(player).map(data -> data.isPinned(message.dragon)).orElse(false);
            if (pinned) {
               DiscoveryStore.get(player).ifPresent(data -> data.setPinned(message.dragon, false));
               PinnedPlacesMessage.send(player);
            }

            ControlNetwork.sendToPlayer(PaintedDragonsMessage.of(player), player);
         }
      });
   }
}
