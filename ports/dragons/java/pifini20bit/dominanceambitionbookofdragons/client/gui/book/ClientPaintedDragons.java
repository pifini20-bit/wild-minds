package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.util.Util;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.PaintedDragonsMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.RequestPaintedMessage;

public final class ClientPaintedDragons {
   private static final long ASK_EVERY_MS = 2000L;
   private static List<PaintedDragonsMessage.Row> rows = List.of();
   private static long serverNow;
   private static long receivedAt;
   private static long asked = Long.MIN_VALUE;
   private static int version;

   private ClientPaintedDragons() {
   }

   public static void update(long now, List<PaintedDragonsMessage.Row> incoming) {
      boolean changed = incoming.size() != rows.size();
      rows = List.copyOf(incoming);
      serverNow = now;
      receivedAt = Util.getMillis();
      if (changed) {
         version++;
      }
   }

   public static void clear() {
      rows = List.of();
      asked = Long.MIN_VALUE;
      version++;
   }

   public static void remove(UUID dragon) {
      List<PaintedDragonsMessage.Row> kept = new ArrayList<>(rows);
      if (kept.removeIf(row -> row.dragon().equals(dragon))) {
         rows = List.copyOf(kept);
         version++;
      }
   }

   public static List<PaintedDragonsMessage.Row> rows() {
      return rows;
   }

   public static int version() {
      return version;
   }

   public static long serverNow() {
      return serverNow + (Util.getMillis() - receivedAt) / 50L;
   }

   public static void ask() {
      long now = Util.getMillis();
      if (asked == Long.MIN_VALUE || now - asked >= 2000L) {
         asked = now;
         ControlNetwork.sendToServer(new RequestPaintedMessage());
      }
   }
}
