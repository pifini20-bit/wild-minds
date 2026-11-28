package com.wildminds.liveengine.platform.fabric;

import javax.annotation.Nullable;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Mob;
import com.wildminds.liveengine.platform.LoaderServices;
import com.wildminds.liveengine.platform.Platform;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.net.NetworkFactory;
import com.wildminds.liveengine.platform.registry.ItemFactory;
import com.wildminds.liveengine.platform.registry.MenuFactory;
import com.wildminds.liveengine.platform.registry.RegistryFactory;
import com.wildminds.liveengine.platform.world.ChunkTickets;

/** The Live Engine's loader services on Fabric (with the NeoForge shim's mod loading and registers). */
public final class FabricServices implements LoaderServices {
   @Nullable
   private static volatile MinecraftServer server;
   private final Platform platform = new FabricPlatform();
   private final NetworkFactory network = new FabricNetwork();
   private final RegistryFactory registries = new FabricRegistration();
   private final ItemFactory items = new FabricItems();
   private final MenuFactory menus = new FabricMenus();
   private final ChunkTickets chunkTickets = new FabricChunkTickets();

   static {
      ServerLifecycleEvents.SERVER_STARTING.register(s -> server = s);
      ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
   }

   /** The running server, if any. */
   @Nullable
   static MinecraftServer server() {
      return server;
   }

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
      return this.chunkTickets;
   }

   @Override
   public ClientServices client() {
      return Client.SERVICES;
   }

   /** Forge's despawn event has no Fabric counterpart: nobody answers it. */
   @Override
   public boolean despawnEventAnswered(Mob mob) {
      return false;
   }

   private static final class Client {
      static final ClientServices SERVICES = new FabricClientServices();
   }
}
