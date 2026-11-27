package com.wildminds.test;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * The test world spawns no monsters of its own. The arenas float high over the ground, and the big ones shade the
 * smaller ones under them; in that shade zombies spawned in broad day and killed (or chased off the edge) the villagers
 * of other tests. No test wants creatures it did not put there.
 */
public final class QuietWorld implements ModInitializer {
   @Override
   public void onInitialize() {
      ServerLifecycleEvents.SERVER_STARTED.register(server -> server.overworld().getGameRules().set(GameRules.SPAWN_MOBS, false, server));
   }
}
