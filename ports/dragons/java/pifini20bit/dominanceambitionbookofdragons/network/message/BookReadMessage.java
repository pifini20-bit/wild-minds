package pifini20bit.dominanceambitionbookofdragons.network.message;

import com.wildminds.liveengine.platform.net.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class BookReadMessage {
   private final DragonType type;

   public BookReadMessage(DragonType type) {
      this.type = type;
   }

   public static void encode(BookReadMessage message, FriendlyByteBuf buffer) {
      buffer.writeEnum(message.type);
   }

   public static BookReadMessage decode(FriendlyByteBuf buffer) {
      return new BookReadMessage((DragonType)buffer.readEnum(DragonType.class));
   }

   public static void handle(BookReadMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         ServerPlayer player = context.sender();
         if (player != null) {
            DiscoveryStore.get(player).ifPresent(data -> data.markRead(message.type));
         }
      });
   }
}
