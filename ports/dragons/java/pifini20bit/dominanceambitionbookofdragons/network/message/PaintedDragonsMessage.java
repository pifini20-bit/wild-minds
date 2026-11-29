package pifini20bit.dominanceambitionbookofdragons.network.message;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.net.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientPaintedDragons;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryData;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryEntry;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.PaintMarks;

public class PaintedDragonsMessage {
   private final long now;
   private final List<PaintedDragonsMessage.Row> rows;

   public PaintedDragonsMessage(long now, List<PaintedDragonsMessage.Row> rows) {
      this.now = now;
      this.rows = rows;
   }

   public static PaintedDragonsMessage of(ServerPlayer player) {
      MinecraftServer server = player.level().getServer();
      long now = player.level().getGameTime();
      List<PaintedDragonsMessage.Row> rows = new ArrayList<>();
      if (server != null) {
         DragonRegistryData registry = DragonRegistryData.get(server);

         for (PaintMarks.Mark mark : registry.painted().of(player.getUUID(), now)) {
            DragonRegistryEntry owned = registry.getDragon(mark.dragon);
            if (owned != null && player.getUUID().equals(owned.getOwnerUUID())) {
               registry.painted().forget(mark.dragon, player.getUUID());
            } else {
               rows.add(
                  new PaintedDragonsMessage.Row(
                     mark.dragon,
                     mark.species,
                     mark.rgb,
                     mark.glow,
                     mark.paintedAt,
                     mark.until,
                     mark.ended,
                     mark.endedAt,
                     mark.gone,
                     mark.x,
                     mark.y,
                     mark.z,
                     mark.dimension
                  )
               );
            }
         }
      }

      return new PaintedDragonsMessage(now, rows);
   }

   public static void encode(PaintedDragonsMessage message, FriendlyByteBuf buffer) {
      buffer.writeVarLong(message.now);
      buffer.writeVarInt(message.rows.size());

      for (PaintedDragonsMessage.Row r : message.rows) {
         buffer.writeUUID(r.dragon());
         buffer.writeUtf(r.species(), 64);
         buffer.writeInt(r.rgb());
         buffer.writeBoolean(r.glow());
         buffer.writeVarLong(r.paintedAt());
         buffer.writeVarLong(r.until());
         buffer.writeUtf(r.ended(), 16);
         buffer.writeVarLong(r.endedAt());
         buffer.writeVarLong(r.gone());
         buffer.writeDouble(r.x());
         buffer.writeDouble(r.y());
         buffer.writeDouble(r.z());
         buffer.writeUtf(r.dimension(), 128);
      }
   }

   public static PaintedDragonsMessage decode(FriendlyByteBuf buffer) {
      long now = buffer.readVarLong();
      int count = Math.min(buffer.readVarInt(), 32);
      List<PaintedDragonsMessage.Row> rows = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         rows.add(
            new PaintedDragonsMessage.Row(
               buffer.readUUID(),
               buffer.readUtf(64),
               buffer.readInt(),
               buffer.readBoolean(),
               buffer.readVarLong(),
               buffer.readVarLong(),
               buffer.readUtf(16),
               buffer.readVarLong(),
               buffer.readVarLong(),
               buffer.readDouble(),
               buffer.readDouble(),
               buffer.readDouble(),
               buffer.readUtf(128)
            )
         );
      }

      return new PaintedDragonsMessage(now, rows);
   }

   public static void handle(PaintedDragonsMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         if (Services.platform().isClient()) {
            ClientPaintedDragons.update(message.now, message.rows);
         }
      });
   }

   public record Row(
      UUID dragon,
      String species,
      int rgb,
      boolean glow,
      long paintedAt,
      long until,
      String ended,
      long endedAt,
      long gone,
      double x,
      double y,
      double z,
      String dimension
   ) {
      public boolean on() {
         return this.ended.isEmpty();
      }
   }
}
