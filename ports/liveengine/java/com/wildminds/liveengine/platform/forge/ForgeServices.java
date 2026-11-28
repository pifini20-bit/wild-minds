package com.wildminds.liveengine.platform.forge;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import com.wildminds.port.forge.event.ForgeEventFactory;
import com.wildminds.port.forge.eventbus.api.Event.Result;
import com.wildminds.liveengine.platform.LoaderServices;
import com.wildminds.liveengine.platform.Platform;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.net.NetworkFactory;
import com.wildminds.liveengine.platform.registry.ItemFactory;
import com.wildminds.liveengine.platform.registry.MenuFactory;
import com.wildminds.liveengine.platform.registry.RegistryFactory;
import com.wildminds.liveengine.platform.world.ChunkTickets;

public final class ForgeServices implements LoaderServices {
   private final Platform platform = new ForgePlatform();
   private final NetworkFactory network = new ForgeNetwork();
   private final RegistryFactory registries = new ForgeRegistration();
   private final ItemFactory items = new ForgeItems();
   private final MenuFactory menus = new ForgeMenus();

   @Override
   public Platform platform() {
      return this.platform;
   }

   @Override
   public NetworkFactory network() {
      return this.network;
   }

   @Override
   public RegistryFactory registries() {
      return this.registries;
   }

   @Override
   public ItemFactory items() {
      return this.items;
   }

   @Override
   public MenuFactory menus() {
      return this.menus;
   }

   @Override
   public ChunkTickets chunkTickets(Identifier id) {
      return new ForgeChunkTickets(id);
   }

   @Override
   public ClientServices client() {
      return ForgeServices.Client.SERVICES;
   }

   @Override
   public boolean despawnEventAnswered(Mob mob) {
      Result result = ForgeEventFactory.canEntityDespawn(mob, (ServerLevel)mob.level());
      if (result == Result.ALLOW) {
         mob.discard();
         return true;
      } else {
         return result == Result.DENY;
      }
   }

   private static final class Client {
      static final ClientServices SERVICES = new ForgeClientServices();
   }
}
