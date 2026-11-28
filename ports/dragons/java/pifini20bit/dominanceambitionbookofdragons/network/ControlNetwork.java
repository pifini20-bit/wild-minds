package pifini20bit.dominanceambitionbookofdragons.network;

import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.net.Channel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import pifini20bit.dominanceambitionbookofdragons.network.message.BookReadMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.BookStripMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.DiscoveryLevelUpdateMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.DragonPageMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.GiveDragonMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.OpenDragonGUIFromBookMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.OpenDragonGUIMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.PaintedDragonsMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.PinDragonMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.PinnedPlacesMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.ReleaseDragonMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.RemovePaintedMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.RenameDragonMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.RequestDragonPageMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.RequestPaintedMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.RequestTamedDragonsMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.SaveNotesMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.StripLineMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncDiscoveryDataMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncTamedDragonsMessage;

public class ControlNetwork {
   private static final String PROTOCOL_VERSION = "7";
   private static final Channel INSTANCE = Services.network()
      .channel(ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "main"), "7", false);

   public static void register() {
      INSTANCE.toServer(
         "open_dragon_gui_from_book",
         OpenDragonGUIFromBookMessage.class,
         OpenDragonGUIFromBookMessage::encode,
         OpenDragonGUIFromBookMessage::decode,
         OpenDragonGUIFromBookMessage::handle
      );
      INSTANCE.toClient(
         "sync_discovery_data",
         SyncDiscoveryDataMessage.class,
         SyncDiscoveryDataMessage::encode,
         SyncDiscoveryDataMessage::decode,
         SyncDiscoveryDataMessage::handle
      );
      INSTANCE.toClient(
         "discovery_level_update",
         DiscoveryLevelUpdateMessage.class,
         DiscoveryLevelUpdateMessage::encode,
         DiscoveryLevelUpdateMessage::decode,
         DiscoveryLevelUpdateMessage::handle
      );
      INSTANCE.toClient(
         "sync_tamed_dragons", SyncTamedDragonsMessage.class, SyncTamedDragonsMessage::encode, SyncTamedDragonsMessage::decode, SyncTamedDragonsMessage::handle
      );
      INSTANCE.toServer("open_dragon_gui", OpenDragonGUIMessage.class, OpenDragonGUIMessage::encode, OpenDragonGUIMessage::decode, OpenDragonGUIMessage::handle);
      INSTANCE.toServer("save_notes", SaveNotesMessage.class, SaveNotesMessage::encode, SaveNotesMessage::decode, SaveNotesMessage::handle);
      INSTANCE.toServer("book_read", BookReadMessage.class, BookReadMessage::encode, BookReadMessage::decode, BookReadMessage::handle);
      INSTANCE.toServer(
         "request_tamed_dragons",
         RequestTamedDragonsMessage.class,
         RequestTamedDragonsMessage::encode,
         RequestTamedDragonsMessage::decode,
         RequestTamedDragonsMessage::handle
      );
      INSTANCE.toServer(
         "request_dragon_page",
         RequestDragonPageMessage.class,
         RequestDragonPageMessage::encode,
         RequestDragonPageMessage::decode,
         RequestDragonPageMessage::handle
      );
      INSTANCE.toClient("dragon_page", DragonPageMessage.class, DragonPageMessage::encode, DragonPageMessage::decode, DragonPageMessage::handle);
      INSTANCE.toServer("release_dragon", ReleaseDragonMessage.class, ReleaseDragonMessage::encode, ReleaseDragonMessage::decode, ReleaseDragonMessage::handle);
      INSTANCE.toServer("give_dragon", GiveDragonMessage.class, GiveDragonMessage::encode, GiveDragonMessage::decode, GiveDragonMessage::handle);
      INSTANCE.toServer("rename_dragon", RenameDragonMessage.class, RenameDragonMessage::encode, RenameDragonMessage::decode, RenameDragonMessage::handle);
      INSTANCE.toClient("strip_line", StripLineMessage.class, StripLineMessage::encode, StripLineMessage::decode, StripLineMessage::handle);
      INSTANCE.toClient("book_strip", BookStripMessage.class, BookStripMessage::encode, BookStripMessage::decode, BookStripMessage::handle);
      INSTANCE.toServer(
         "request_painted", RequestPaintedMessage.class, RequestPaintedMessage::encode, RequestPaintedMessage::decode, RequestPaintedMessage::handle
      );
      INSTANCE.toClient(
         "painted_dragons", PaintedDragonsMessage.class, PaintedDragonsMessage::encode, PaintedDragonsMessage::decode, PaintedDragonsMessage::handle
      );
      INSTANCE.toServer("pin_dragon", PinDragonMessage.class, PinDragonMessage::encode, PinDragonMessage::decode, PinDragonMessage::handle);
      INSTANCE.toClient("pinned_places", PinnedPlacesMessage.class, PinnedPlacesMessage::encode, PinnedPlacesMessage::decode, PinnedPlacesMessage::handle);
      INSTANCE.toServer("remove_painted", RemovePaintedMessage.class, RemovePaintedMessage::encode, RemovePaintedMessage::decode, RemovePaintedMessage::handle);
   }

   public static <MSG> void sendToServer(MSG message) {
      INSTANCE.sendToServer(message);
   }

   public static <MSG> void sendToAllClients(MSG message) {
      INSTANCE.sendToAll(message);
   }

   public static <MSG> void sendToClientsTracking(MSG message, Entity entityToTrack) {
      INSTANCE.sendToTracking(message, entityToTrack);
   }

   public static <MSG> void sendToClientsTrackingAndSelf(MSG message, Entity entityToTrack) {
      INSTANCE.sendToTrackingAndSelf(message, entityToTrack);
   }

   public static <MSG> void sendToClientsNear(MSG message, ServerLevel level, double x, double y, double z, double radius) {
      INSTANCE.sendToNear(message, level, x, y, z, radius);
   }

   public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
      INSTANCE.sendToPlayer(message, player);
   }
}
