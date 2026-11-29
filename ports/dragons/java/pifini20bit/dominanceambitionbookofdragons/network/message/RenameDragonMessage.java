package pifini20bit.dominanceambitionbookofdragons.network.message;

import java.util.UUID;
import com.wildminds.liveengine.platform.net.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryProvider;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.component.RegistryComponent;
import pifini20bit.dominanceambitionbookofdragons.network.Strip;

public class RenameDragonMessage {
   public static final int MAX_LENGTH = 24;
   private final UUID dragonUUID;
   private final String name;

   public RenameDragonMessage(UUID dragonUUID, String name) {
      this.dragonUUID = dragonUUID;
      this.name = name;
   }

   public static void encode(RenameDragonMessage message, FriendlyByteBuf buffer) {
      buffer.writeUUID(message.dragonUUID);
      buffer.writeUtf(message.name, 96);
   }

   public static RenameDragonMessage decode(FriendlyByteBuf buffer) {
      return new RenameDragonMessage(buffer.readUUID(), buffer.readUtf(96));
   }

   public static void handle(RenameDragonMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         ServerPlayer player = context.sender();
         if (player != null) {
            DragonBase dragon = null;

            for (ServerLevel level : player.level().getServer().getAllLevels()) {
               if (level.getEntity(message.dragonUUID) instanceof DragonBase found) {
                  dragon = found;
               }
            }

            if (dragon != null && dragon.isTame() && dragon.isOwnedBy(player)) {
               String name = ChatFormatting.stripFormatting(message.name);
               name = name == null ? "" : name.trim();
               if (name.length() > 24) {
                  name = name.substring(0, 24);
               }

               dragon.setCustomName(name.isEmpty() ? null : Component.literal(name));
               RegistryComponent registry = (RegistryComponent)dragon.componentRegistry.get(RegistryComponent.class);
               if (registry != null) {
                  registry.updateRegistryPosition();
               }

               DragonDiscoveryProvider.syncTamedDragons(player);
            } else {
               Strip.say(player, Component.translatable("book.dominanceambitionbookofdragons.dragon.rename_away"));
            }
         }
      });
   }
}
