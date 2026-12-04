package pifini20bit.dominanceambitionbookofdragons.datagen.data;

import java.util.List;
import java.util.stream.Collectors;
import com.wildminds.liveengine.platform.event.CommonEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncDiscoveryDataMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncTamedDragonsMessage;

public class DragonDiscoveryProvider {
   public static void init() {
      CommonEvents.PLAYER_RESPAWN.register(DragonDiscoveryProvider::onPlayerRespawn);
      CommonEvents.PLAYER_LOGIN.register(DragonDiscoveryProvider::onPlayerLogin);
   }

   public static void onPlayerRespawn(ServerPlayer serverPlayer) {
      DiscoveryStore.get(serverPlayer).ifPresent(data -> ControlNetwork.sendToPlayer(new SyncDiscoveryDataMessage(data), serverPlayer));
      syncTamedDragons(serverPlayer);
   }

   public static void onPlayerLogin(ServerPlayer serverPlayer) {
      DiscoveryStore.get(serverPlayer).ifPresent(data -> ControlNetwork.sendToPlayer(new SyncDiscoveryDataMessage(data), serverPlayer));
      syncTamedDragons(serverPlayer);
   }

   public static void syncTamedDragons(ServerPlayer serverPlayer) {
      MinecraftServer server = serverPlayer.level().getServer();
      if (server != null) {
         int BONDED_THRESHOLD = 900;
         List<SyncTamedDragonsMessage.TamedDragonRecord> records = DragonRegistryData.get(server)
            .getDragonsByOwner(serverPlayer.getUUID())
            .stream()
            .map(
               e -> new SyncTamedDragonsMessage.TamedDragonRecord(
                  e.getDragonUUID(),
                  e.getCustomName(),
                  e.getAffection() >= 900,
                  e.getAffection() >= 1000,
                  e.getLastKnownPos().getX(),
                  e.getLastKnownPos().getZ(),
                  e.getType().name(),
                  e.getAffection(),
                  e.getTamedAt()
               )
            )
            .collect(Collectors.toList());
         ControlNetwork.sendToPlayer(new SyncTamedDragonsMessage(records), serverPlayer);
      }
   }
}
