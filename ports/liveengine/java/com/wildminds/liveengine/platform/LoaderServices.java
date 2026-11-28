package com.wildminds.liveengine.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.net.NetworkFactory;
import com.wildminds.liveengine.platform.registry.ItemFactory;
import com.wildminds.liveengine.platform.registry.MenuFactory;
import com.wildminds.liveengine.platform.registry.RegistryFactory;
import com.wildminds.liveengine.platform.world.ChunkTickets;

public interface LoaderServices {
   Platform platform();

   NetworkFactory network();

   RegistryFactory registries();

   ItemFactory items();

   MenuFactory menus();

   ChunkTickets chunkTickets(ResourceLocation var1);

   ClientServices client();

   boolean despawnEventAnswered(Mob var1);
}
