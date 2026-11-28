package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import com.wildminds.liveengine.fauna.debug.FaunaDebug;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.net.PacketContext;

public class FaunaDebugToggleMessage {
   private final boolean enabled;

   public FaunaDebugToggleMessage(boolean enabled) {
      this.enabled = enabled;
   }

   public static void encode(FaunaDebugToggleMessage msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.enabled);
   }

   public static FaunaDebugToggleMessage decode(FriendlyByteBuf buf) {
      return new FaunaDebugToggleMessage(buf.readBoolean());
   }

   public static void handle(FaunaDebugToggleMessage msg, PacketContext ctx) {
      if (!Services.platform().isProduction()) {
         ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.sender();
            if (player != null) {
               FaunaDebug.setEnabled(player.getUUID(), msg.enabled);
            }
         });
      }
   }
}
