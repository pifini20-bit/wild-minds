package com.wildminds.test;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * The test world spawns no monsters of its own. The arenas float high over the ground, and the big ones shade the
 * smaller ones under them; in that shade zombies spawned in broad day and killed (or chased off the edge) the villagers
 * of other tests. No test wants creatures it did not put there.
 *
 * <p>Nor does any test want a coronation it did not ask for: the arenas stand close together, so a bell in one gathers
 * the villagers of others into a town, which would crown one of them and call the rest to the bell. Only the settlements
 * the crown's own tests name may be capitals. Nor a house it did not ask for: every bell of the (bedless) arenas would
 * vote for one for its homeless; only the bells the growth tests name vote of their own accord. Nor border posts it did
 * not ask for: only the settlements the territory tests name set them. And the growing villages build from the test
 * builds of the library only (the mod's own styles' buildings are tested on their own, by the style tests). Nor roads
 * between arenas, nor camps and ruins about them: only the settlements the realm tests name have those. Nor a storm, a
 * raid or a falling star it did not ask for: the world's mind (the World Engine) begins no event of its own accord;
 * the world tests begin theirs, each with a mind of its own.
 */
public final class QuietWorld implements ModInitializer {
   @Override
   public void onInitialize() {
      com.wildminds.village.Crown.ONLY = java.util.concurrent.ConcurrentHashMap.newKeySet();
      com.wildminds.village.Growth.ONLY = java.util.concurrent.ConcurrentHashMap.newKeySet();
      com.wildminds.village.Land.POSTS_ONLY = java.util.concurrent.ConcurrentHashMap.newKeySet();
      com.wildminds.village.Library.ONLY = name -> name.startsWith("test_");
      com.wildminds.village.Routes.ONLY = java.util.concurrent.ConcurrentHashMap.newKeySet();
      com.wildminds.village.Wilds.ONLY = java.util.concurrent.ConcurrentHashMap.newKeySet();
      com.wildminds.world.WorldMinds.QUIET = true;
      ServerLifecycleEvents.SERVER_STARTED.register(server -> {
         server.overworld().getGameRules().set(GameRules.SPAWN_MOBS, false, server);
         // (the test world is kept from one run to the next: what was being built in it last time is forgotten)
         com.wildminds.village.Growth.forgetAll(server.overworld());
         com.wildminds.village.Land.forgetAll(server.overworld());
         com.wildminds.village.Realm.forgetAll(server.overworld());
         com.wildminds.village.Routes.forgetAll(server.overworld());
         com.wildminds.village.Wilds.forgetAll(server.overworld());
         com.wildminds.world.WorldMinds.forget(server.overworld());
      });
   }
}
