package com.wildminds.liveengine.chassis;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import com.wildminds.liveengine.platform.event.CommonEvents;

public final class PerchMemory {
   private static final String KEY = "liberanimalium:perched";
   private static final int EVERY = 100;

   private PerchMemory() {
   }

   public static void init() {
      CommonEvents.SERVER_TICK_END.register(PerchMemory::tick);
      CommonEvents.PLAYER_LOGOUT.register(PerchMemory::forget);
      CommonEvents.PLAYER_LOGIN.register(PerchMemory::restore);
   }

   private static void tick(MinecraftServer server) {
      if (server.getTickCount() % 100 == 0) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            CompoundTag data = player.getPersistentData();
            net.minecraft.world.level.storage.TagValueOutput out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
               net.minecraft.util.ProblemReporter.DISCARDING, player.registryAccess());
            if (player.getFirstPassenger() instanceof FaunaBase perched && perched.saveAsPassenger(out)) {
               data.put("liberanimalium:perched", out.buildResult());
            } else {
               data.remove("liberanimalium:perched");
            }
         }
      }
   }

   private static void forget(ServerPlayer player) {
      player.getPersistentData().remove("liberanimalium:perched");
   }

   private static void restore(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      if (data.contains("liberanimalium:perched")) {
         CompoundTag pet = data.getCompoundOrEmpty("liberanimalium:perched");
         data.remove("liberanimalium:perched");
         ServerLevel level = player.level();
         Entity body = EntityType.loadEntityRecursive(
            net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, player.registryAccess(), pet),
            level, net.minecraft.world.entity.EntitySpawnReason.LOAD, loaded -> {
            loaded.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
            return loaded;
         });
         if (body != null && level.getEntity(body.getUUID()) == null) {
            level.addFreshEntity(body);
         }
      }
   }
}
