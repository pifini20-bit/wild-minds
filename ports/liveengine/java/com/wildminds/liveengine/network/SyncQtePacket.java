package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.net.PacketContext;
import com.wildminds.liveengine.qte.QteRenderState;
import com.wildminds.liveengine.qte.QteType;
import com.wildminds.liveengine.qte.client.ClientQteState;

public class SyncQtePacket {
   private final int entityId;
   private final boolean active;
   private final int typeOrdinal;
   private final float[] data;

   public SyncQtePacket(int entityId, boolean active, QteRenderState state) {
      this.entityId = entityId;
      this.active = active;
      this.typeOrdinal = state != null ? state.type().ordinal() : 0;
      this.data = state != null ? state.data() : new float[0];
   }

   private SyncQtePacket(int entityId, boolean active, int typeOrdinal, float[] data) {
      this.entityId = entityId;
      this.active = active;
      this.typeOrdinal = typeOrdinal;
      this.data = data;
   }

   public static void encode(SyncQtePacket message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.entityId);
      buffer.writeBoolean(message.active);
      buffer.writeByte(message.typeOrdinal);
      buffer.writeVarInt(message.data.length);

      for (float f : message.data) {
         buffer.writeFloat(f);
      }
   }

   public static SyncQtePacket decode(FriendlyByteBuf buffer) {
      int entityId = buffer.readVarInt();
      boolean active = buffer.readBoolean();
      int typeOrdinal = buffer.readByte();
      int len = buffer.readVarInt();
      float[] data = new float[len];

      for (int i = 0; i < len; i++) {
         data[i] = buffer.readFloat();
      }

      return new SyncQtePacket(entityId, active, typeOrdinal, data);
   }

   public static void handle(SyncQtePacket message, PacketContext context) {
      context.enqueueWork(() -> {
         if (Services.platform().isClient()) {
            handleClient(message);
         }
      });
   }

   private static void handleClient(SyncQtePacket message) {
      if (!message.active) {
         ClientQteState.clear(message.entityId);
      } else {
         QteType type = QteType.values()[message.typeOrdinal];
         ClientQteState.set(message.entityId, new QteRenderState(type, message.data));
      }
   }
}
