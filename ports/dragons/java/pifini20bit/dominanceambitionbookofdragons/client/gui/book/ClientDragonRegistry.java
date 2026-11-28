package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import java.util.Collections;
import java.util.List;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncTamedDragonsMessage;

public class ClientDragonRegistry {
   private static List<SyncTamedDragonsMessage.TamedDragonRecord> dragons = Collections.emptyList();
   private static int version;

   public static void update(List<SyncTamedDragonsMessage.TamedDragonRecord> incoming) {
      dragons = List.copyOf(incoming);
      version++;
   }

   public static int version() {
      return version;
   }

   public static List<SyncTamedDragonsMessage.TamedDragonRecord> getDragons() {
      return dragons;
   }
}
