package com.wildminds.liveengine.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.forge.ForgeServices;
import com.wildminds.liveengine.platform.net.NetworkFactory;
import com.wildminds.liveengine.platform.registry.ItemFactory;
import com.wildminds.liveengine.platform.registry.MenuFactory;
import com.wildminds.liveengine.platform.registry.RegistryFactory;
import com.wildminds.liveengine.platform.world.ChunkTickets;

public final class Services {
   public static final LoaderServices LOADER = new ForgeServices();

   private Services() {
   }

   public static Platform platform() {
      return LOADER.platform();
   }

   public static NetworkFactory network() {
      return LOADER.network();
   }

   public static RegistryFactory registries() {
      return LOADER.registries();
   }

   public static ItemFactory items() {
      return LOADER.items();
   }

   public static MenuFactory menus() {
      return LOADER.menus();
   }

   public static ChunkTickets chunkTickets(ResourceLocation id) {
      return LOADER.chunkTickets(id);
   }

   public static ClientServices client() {
      return LOADER.client();
   }

   public static boolean despawnEventAnswered(Mob mob) {
      return LOADER.despawnEventAnswered(mob);
   }
}
