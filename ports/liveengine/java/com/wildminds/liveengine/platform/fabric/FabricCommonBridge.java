package com.wildminds.liveengine.platform.fabric;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import com.wildminds.port.neoforged.bus.api.IEventBus;
import com.wildminds.port.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.event.AddServerReloadListenersEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityMountEvent;
import com.wildminds.liveengine.body.part.FaunaPartEntity;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.world.GameRegistrar;

/**
 * The engine's common events (CommonEvents), fired from Fabric's events and the NeoForge shim's (Forge's
 * ForgeCommonBridge and ForgeModBridge did this from Forge's buses). The few with neither are fired by the engine's
 * Fabric mixins ({@code mixin/fabric}).
 */
public final class FabricCommonBridge {
   private FabricCommonBridge() {
   }

   /** The pack sources the mods add for a kind of pack (Forge's AddPackFindersEvent), see PackRepositorySourcesMixin. */
   public static List<net.minecraft.server.packs.repository.RepositorySource> packSources(net.minecraft.server.packs.PackType type) {
      List<net.minecraft.server.packs.repository.RepositorySource> sources = new java.util.ArrayList<>();
      GameRegistrar.PackSourceSink sink = new GameRegistrar.PackSourceSink() {
         @Override
         public net.minecraft.server.packs.PackType getPackType() {
            return type;
         }

         @Override
         public void addRepositorySource(net.minecraft.server.packs.repository.RepositorySource source) {
            sources.add(source);
         }
      };
      for (Consumer<GameRegistrar.PackSourceSink> l : CommonEvents.PACK_SOURCES.all()) l.accept(sink);
      return sources;
   }

   static void init(IEventBus modBus) {
      ServerTickEvents.END_SERVER_TICK.register(server -> {
         for (Consumer<MinecraftServer> l : CommonEvents.SERVER_TICK_END.all()) l.accept(server);
      });
      ServerTickEvents.END_LEVEL_TICK.register(level -> {
         for (Consumer<Level> l : CommonEvents.LEVEL_TICK_END.all()) l.accept(level);
      });
      ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
         for (Consumer<MinecraftServer> l : CommonEvents.SERVER_STOPPING.all()) l.accept(server);
      });
      ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
         // Forge's Entity.onAddedToWorld, called as the level starts tracking the entity (both sides)
         if (entity instanceof FaunaBase body) body.onAddedToWorld();
         for (CommonEvents.EntityJoin l : CommonEvents.ENTITY_JOIN.all()) l.onJoin(entity, level, false);
      });
      ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
         for (CommonEvents.EntityLeave l : CommonEvents.ENTITY_LEAVE.all()) l.onLeave(entity, level);
      });
      NeoForge.EVENT_BUS.addListener(EntityMountEvent.class, event -> {
         for (CommonEvents.Mount l : CommonEvents.MOUNT.all())
            l.onMount(event.getEntityMounting(), event.getEntityBeingMounted(), event.getLevel(), event.isMounting());
      });
      // Forge's LivingHurtEvent carried the amount before armour and enchantments (0 once a shield took it)
      ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseAmount, damageTaken, blocked) -> {
         for (CommonEvents.LivingDamaged l : CommonEvents.LIVING_DAMAGED.all()) l.onDamaged(entity, source, blocked ? 0.0F : baseAmount);
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
         for (CommonEvents.LivingDied l : CommonEvents.LIVING_DIED.all()) l.onDied(entity, source);
      });
      ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
         for (Consumer<ServerPlayer> l : CommonEvents.PLAYER_LOGIN.all()) l.accept(handler.player);
      });
      ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
         for (Consumer<ServerPlayer> l : CommonEvents.PLAYER_LOGOUT.all()) l.accept(handler.player);
      });
      ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
         for (Consumer<ServerPlayer> l : CommonEvents.PLAYER_RESPAWN.all()) l.accept(newPlayer);
      });
      ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
         for (CommonEvents.ChunkChange l : CommonEvents.CHUNK_LOAD.all()) l.onChunk(level, chunk);
      });
      ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
         for (CommonEvents.ChunkChange l : CommonEvents.CHUNK_UNLOAD.all()) l.onChunk(level, chunk);
      });
      ServerLevelEvents.UNLOAD.register((server, level) -> {
         for (Consumer<net.minecraft.world.level.LevelAccessor> l : CommonEvents.LEVEL_UNLOAD.all()) l.accept(level);
      });
      CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
         for (Runnable l : CommonEvents.TAGS_UPDATED.all()) l.run();
      });
      ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
         for (Consumer<List<ServerPlayer>> l : CommonEvents.DATA_SYNC.all()) l.accept(List.of(player));
      });
      PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
         for (CommonEvents.BlockBroken l : CommonEvents.BLOCK_BROKEN.all()) l.onBroken(level, pos, player);
      });
      UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
         for (CommonEvents.UseBlock l : CommonEvents.USE_BLOCK.all()) l.onUseBlock(player, level, hand, hit);
         return InteractionResult.PASS;
      });
      // a body part is used as its body (Forge: EntityInteract / EntityInteractSpecific at HIGHEST)
      UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
         if (entity instanceof FaunaPartEntity part && part.getParent() instanceof FaunaBase body) {
            Vec3 at = hit != null ? part.onBody(hit.getLocation().subtract(part.position())) : Vec3.ZERO;
            return body.interact(player, hand, at);
         }
         return InteractionResult.PASS;
      });
      CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
         for (CommonEvents.CommandRegistration l : CommonEvents.COMMANDS.all()) l.register(dispatcher, context);
      });
      NeoForge.EVENT_BUS.addListener(AddServerReloadListenersEvent.class, event -> {
         int[] n = {0};
         CommonEvents.ReloadListenerSink sink = listener -> event.addListener(
            net.minecraft.resources.Identifier.fromNamespaceAndPath("liveengine", "listener_" + n[0]++), listener);
         for (Consumer<CommonEvents.ReloadListenerSink> l : CommonEvents.RELOAD_LISTENERS.all()) l.accept(sink);
      });
      // registration-time sinks, once every register is filled (the shim's common setup)
      modBus.addListener(FMLCommonSetupEvent.class, event -> {
         Map<EntityType<? extends LivingEntity>, AttributeSupplier> attributes = new HashMap<>();
         for (Consumer<GameRegistrar.AttributeSink> l : CommonEvents.ENTITY_ATTRIBUTES.all()) l.accept(attributes::put);
         attributes.forEach(FabricDefaultAttributeRegistry::register);
         GameRegistrar.SpawnPlacementSink placements = new GameRegistrar.SpawnPlacementSink() {
            @Override
            public <T extends Mob> void registerOnGround(EntityType<T> type, Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate) {
               SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND, heightmap, predicate);
            }
         };
         for (Consumer<GameRegistrar.SpawnPlacementSink> l : CommonEvents.SPAWN_PLACEMENTS.all()) l.accept(placements);
      });
   }
}
