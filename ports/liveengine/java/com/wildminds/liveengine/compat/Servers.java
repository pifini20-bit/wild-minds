package com.wildminds.liveengine.compat;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import com.wildminds.liveengine.compat.v26.ServersImpl;

public final class Servers {
   private Servers() {
   }

   public static float averageTickMillis(MinecraftServer server) {
      return ServersImpl.averageTickMillis(server);
   }

   public static boolean hasAdvancement(ServerPlayer player, Identifier id) {
      return ServersImpl.hasAdvancement(player, id);
   }
}
