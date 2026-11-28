package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FaunaMultipartComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class PartSyncPayload {
   private final int bodyId;
   private final long tick;
   private final short[] offsets;

   public PartSyncPayload(int bodyId, long tick, short[] offsets) {
      this.bodyId = bodyId;
      this.tick = tick;
      this.offsets = offsets;
   }

   public static void encode(PartSyncPayload message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.bodyId);
      buffer.writeVarLong(message.tick);
      buffer.writeVarInt(message.offsets.length);

      for (short offset : message.offsets) {
         buffer.writeShort(offset);
      }
   }

   public static PartSyncPayload decode(FriendlyByteBuf buffer) {
      int bodyId = buffer.readVarInt();
      long tick = buffer.readVarLong();
      int length = buffer.readVarInt();
      short[] offsets = new short[Math.max(0, length)];

      for (int i = 0; i < offsets.length; i++) {
         offsets[i] = buffer.readShort();
      }

      return new PartSyncPayload(bodyId, tick, offsets);
   }

   public static void handle(PartSyncPayload message, PacketContext context) {
      context.enqueueWork(() -> {
         ServerPlayer sender = context.sender();
         if (sender != null) {
            if (sender.level().getEntity(message.bodyId) instanceof FaunaBase body) {
               FaunaMultipartComponent multipart = body.componentRegistry.get(FaunaMultipartComponent.class);
               if (multipart != null) {
                  multipart.accept(sender.getId(), message.tick, message.offsets);
               }
            }
         }
      });
   }
}
