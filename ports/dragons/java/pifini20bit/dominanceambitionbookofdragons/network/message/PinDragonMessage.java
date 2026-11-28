package pifini20bit.dominanceambitionbookofdragons.network.message;

import java.util.UUID;
import com.wildminds.liveengine.platform.net.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;

public class PinDragonMessage {
   private final UUID dragon;
   private final boolean pin;

   public PinDragonMessage(UUID dragon, boolean pin) {
      this.dragon = dragon;
      this.pin = pin;
   }

   public static void encode(PinDragonMessage message, FriendlyByteBuf buffer) {
      buffer.writeUUID(message.dragon);
      buffer.writeBoolean(message.pin);
   }

   public static PinDragonMessage decode(FriendlyByteBuf buffer) {
      return new PinDragonMessage(buffer.readUUID(), buffer.readBoolean());
   }

   public static void handle(PinDragonMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         ServerPlayer player = context.sender();
         if (player != null) {
            DiscoveryStore.get(player).ifPresent(data -> data.setPinned(message.dragon, message.pin));
            PinnedPlacesMessage.send(player);
         }
      });
   }
}
