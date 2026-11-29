package pifini20bit.dominanceambitionbookofdragons.network.message;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.net.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientPins;
import pifini20bit.dominanceambitionbookofdragons.client.gui.hud.PinnedHud;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryData;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryEntry;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.PaintMarks;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonNames;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;

public class PinnedPlacesMessage {
   private static final int EVERY_TICKS = 20;
   private final List<PinnedPlacesMessage.Place> places;

   public PinnedPlacesMessage(List<PinnedPlacesMessage.Place> places) {
      this.places = places;
   }

   public static void init() {
      CommonEvents.LEVEL_TICK_END.register(PinnedPlacesMessage::onLevelTick);
   }

   private static void onLevelTick(Level level) {
      if (level instanceof ServerLevel server && server.getServer().overworld() == server && server.getGameTime() % 20L == 0L) {
         for (ServerPlayer player : server.getServer().getPlayerList().getPlayers()) {
            boolean any = DiscoveryStore.get(player).map(data -> !data.pinned().isEmpty()).orElse(false);
            if (any) {
               send(player);
            }
         }
      }
   }

   public static void send(ServerPlayer player) {
      MinecraftServer server = player.level().getServer();
      if (server != null) {
         List<UUID> pinned = DiscoveryStore.get(player).map(data -> data.pinned()).orElse(List.of());
         DragonRegistryData registry = DragonRegistryData.get(server);
         List<PinnedPlacesMessage.Place> out = new ArrayList<>();

         for (UUID id : pinned) {
            PinnedPlacesMessage.Place place = place(server, registry, player, id);
            if (place != null) {
               out.add(place);
            } else {
               DiscoveryStore.get(player).ifPresent(data -> data.setPinned(id, false));
            }
         }

         ControlNetwork.sendToPlayer(new PinnedPlacesMessage(out), player);
      }
   }

   private static PinnedPlacesMessage.Place place(MinecraftServer server, DragonRegistryData registry, ServerPlayer player, UUID id) {
      DragonRegistryEntry entry = registry.getDragon(id);
      if (entry != null && player.getUUID().equals(entry.getOwnerUUID())) {
         DragonBase body = find(server, id);
         if (body != null) {
            return new PinnedPlacesMessage.Place(
               id,
               entry.getType().name(),
               DragonNames.of(body),
               -1,
               true,
               false,
               body.getX(),
               body.getY(),
               body.getZ(),
               body.level().dimension().identifier().toString()
            );
         } else {
            boolean kept = registry.isStored(id);
            boolean known = !kept && entry.getLastKnownPos() != null && entry.getDimension() != null;
            BlockPos at = entry.getLastKnownPos();
            return new PinnedPlacesMessage.Place(
               id,
               entry.getType().name(),
               entry.getCustomName(),
               -1,
               known,
               kept,
               known ? at.getX() + 0.5 : 0.0,
               known ? at.getY() : 0.0,
               known ? at.getZ() + 0.5 : 0.0,
               known ? entry.getDimension().identifier().toString() : ""
            );
         }
      } else {
         PaintMarks.Mark mark = registry.painted().mark(id);
         return mark != null && mark.painters.contains(player.getUUID())
            ? new PinnedPlacesMessage.Place(id, mark.species, "", mark.rgb, true, false, mark.x, mark.y, mark.z, mark.dimension)
            : null;
      }
   }

   private static DragonBase find(MinecraftServer server, UUID id) {
      for (ServerLevel level : server.getAllLevels()) {
         if (level.getEntity(id) instanceof DragonBase dragon) {
            return dragon;
         }
      }

      return null;
   }

   public static void encode(PinnedPlacesMessage message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.places.size());

      for (PinnedPlacesMessage.Place p : message.places) {
         buffer.writeUUID(p.dragon());
         buffer.writeUtf(p.species(), 64);
         buffer.writeUtf(p.name(), 128);
         buffer.writeInt(p.rgb());
         buffer.writeBoolean(p.known());
         buffer.writeBoolean(p.kept());
         buffer.writeDouble(p.x());
         buffer.writeDouble(p.y());
         buffer.writeDouble(p.z());
         buffer.writeUtf(p.dimension(), 128);
      }
   }

   public static PinnedPlacesMessage decode(FriendlyByteBuf buffer) {
      int count = Math.min(buffer.readVarInt(), 6);
      List<PinnedPlacesMessage.Place> places = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         places.add(
            new PinnedPlacesMessage.Place(
               buffer.readUUID(),
               buffer.readUtf(64),
               buffer.readUtf(128),
               buffer.readInt(),
               buffer.readBoolean(),
               buffer.readBoolean(),
               buffer.readDouble(),
               buffer.readDouble(),
               buffer.readDouble(),
               buffer.readUtf(128)
            )
         );
      }

      return new PinnedPlacesMessage(places);
   }

   public static void handle(PinnedPlacesMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         if (Services.platform().isClient()) {
            PinnedHud.update(message.places);
            ClientPins.sync(message.places);
         }
      });
   }

   public record Place(UUID dragon, String species, String name, int rgb, boolean known, boolean kept, double x, double y, double z, String dimension) {
   }
}
