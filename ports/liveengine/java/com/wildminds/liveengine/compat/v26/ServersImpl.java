package com.wildminds.liveengine.compat.v26;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ServersImpl {
   private ServersImpl() {
   }

   public static float averageTickMillis(MinecraftServer server) {
      return server.getAverageTickTimeNanos() / 1_000_000.0F;
   }

   public static boolean hasAdvancement(ServerPlayer player, Identifier id) {
      net.minecraft.advancements.AdvancementHolder advancement = player.level().getServer().getAdvancements().get(id);
      return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
   }
}
