package com.wildminds.liveengine.platform.forge;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.VillagerTrades.ItemListing;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import com.wildminds.port.forge.common.ForgeHooks;
import com.wildminds.port.forge.event.AddReloadListenerEvent;
import com.wildminds.port.forge.event.OnDatapackSyncEvent;
import com.wildminds.port.forge.event.RegisterCommandsEvent;
import com.wildminds.port.forge.event.TagsUpdatedEvent;
import com.wildminds.port.forge.event.TickEvent.LevelTickEvent;
import com.wildminds.port.forge.event.TickEvent.Phase;
import com.wildminds.port.forge.event.TickEvent.ServerTickEvent;
import com.wildminds.port.forge.event.entity.EntityJoinLevelEvent;
import com.wildminds.port.forge.event.entity.EntityLeaveLevelEvent;
import com.wildminds.port.forge.event.entity.EntityMountEvent;
import com.wildminds.port.forge.event.entity.living.AnimalTameEvent;
import com.wildminds.port.forge.event.entity.living.LivingDeathEvent;
import com.wildminds.port.forge.event.entity.living.LivingHurtEvent;
import com.wildminds.port.forge.event.entity.player.AdvancementEvent.AdvancementEarnEvent;
import com.wildminds.port.forge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import com.wildminds.port.forge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import com.wildminds.port.forge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import com.wildminds.port.forge.event.entity.player.PlayerInteractEvent.EntityInteract;
import com.wildminds.port.forge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import com.wildminds.port.forge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import com.wildminds.port.forge.event.level.BlockEvent.BreakEvent;
import com.wildminds.port.forge.event.level.BlockEvent.EntityPlaceEvent;
import com.wildminds.port.forge.event.level.ChunkEvent.Load;
import com.wildminds.port.forge.event.level.ChunkEvent.Unload;
import com.wildminds.port.forge.event.level.ExplosionEvent.Detonate;
import com.wildminds.port.forge.event.server.ServerStoppingEvent;
import com.wildminds.port.forge.event.village.VillagerTradesEvent;
import com.wildminds.port.forge.eventbus.api.EventPriority;
import com.wildminds.port.forge.eventbus.api.SubscribeEvent;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber.Bus;
import com.wildminds.liveengine.body.part.FaunaPartEntity;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.world.GameRegistrar;

@EventBusSubscriber(
   modid = "liveengine",
   bus = Bus.FORGE
)
public final class ForgeCommonBridge {
   private ForgeCommonBridge() {
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         for (Consumer<MinecraftServer> listener : CommonEvents.SERVER_TICK_END.all()) {
            listener.accept(event.getServer());
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         for (Consumer<Level> listener : CommonEvents.LEVEL_TICK_END.all()) {
            listener.accept(event.level);
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent event) {
      for (Consumer<MinecraftServer> listener : CommonEvents.SERVER_STOPPING.all()) {
         listener.accept(event.getServer());
      }
   }

   @SubscribeEvent
   public static void onEntityJoin(EntityJoinLevelEvent event) {
      for (CommonEvents.EntityJoin listener : CommonEvents.ENTITY_JOIN.all()) {
         listener.onJoin(event.getEntity(), event.getLevel(), event.loadedFromDisk());
      }
   }

   @SubscribeEvent
   public static void onEntityLeave(EntityLeaveLevelEvent event) {
      for (CommonEvents.EntityLeave listener : CommonEvents.ENTITY_LEAVE.all()) {
         listener.onLeave(event.getEntity(), event.getLevel());
      }
   }

   @SubscribeEvent
   public static void onMount(EntityMountEvent event) {
      for (CommonEvents.Mount listener : CommonEvents.MOUNT.all()) {
         listener.onMount(event.getEntityMounting(), event.getEntityBeingMounted(), event.getLevel(), event.isMounting());
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      for (CommonEvents.LivingDamaged listener : CommonEvents.LIVING_DAMAGED.all()) {
         listener.onDamaged(event.getEntity(), event.getSource(), event.getAmount());
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      for (CommonEvents.LivingDied listener : CommonEvents.LIVING_DIED.all()) {
         listener.onDied(event.getEntity(), event.getSource());
      }
   }

   @SubscribeEvent
   public static void onAnimalTame(AnimalTameEvent event) {
      for (CommonEvents.AnimalTamed listener : CommonEvents.ANIMAL_TAMED.all()) {
         listener.onTamed(event.getAnimal(), event.getTamer());
      }
   }

   @SubscribeEvent
   public static void onAdvancementEarned(AdvancementEarnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         for (CommonEvents.AdvancementEarned listener : CommonEvents.ADVANCEMENT_EARNED.all()) {
            listener.onEarned(player, event.getAdvancement().getId());
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLoggedIn(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         for (Consumer<ServerPlayer> listener : CommonEvents.PLAYER_LOGIN.all()) {
            listener.accept(player);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         for (Consumer<ServerPlayer> listener : CommonEvents.PLAYER_LOGOUT.all()) {
            listener.accept(player);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         for (Consumer<ServerPlayer> listener : CommonEvents.PLAYER_RESPAWN.all()) {
            listener.accept(player);
         }
      }
   }

   @SubscribeEvent
   public static void onVillagerTrades(VillagerTradesEvent event) {
      VillagerProfession profession = event.getType();
      Int2ObjectMap<List<ItemListing>> trades = event.getTrades();
      GameRegistrar.TradeSink sink = (type, level, listing) -> {
         if (type == profession) {
            ((List)trades.get(level)).add(listing);
         }
      };

      for (Consumer<GameRegistrar.TradeSink> listener : CommonEvents.VILLAGER_TRADES.all()) {
         listener.accept(sink);
      }
   }

   @SubscribeEvent
   public static void onChunkLoad(Load event) {
      for (CommonEvents.ChunkChange listener : CommonEvents.CHUNK_LOAD.all()) {
         listener.onChunk(event.getLevel(), event.getChunk());
      }
   }

   @SubscribeEvent
   public static void onChunkUnload(Unload event) {
      for (CommonEvents.ChunkChange listener : CommonEvents.CHUNK_UNLOAD.all()) {
         listener.onChunk(event.getLevel(), event.getChunk());
      }
   }

   @SubscribeEvent
   public static void onLevelUnload(com.wildminds.port.forge.event.level.LevelEvent.Unload event) {
      for (Consumer<LevelAccessor> listener : CommonEvents.LEVEL_UNLOAD.all()) {
         listener.accept(event.getLevel());
      }
   }

   @SubscribeEvent
   public static void onTagsUpdated(TagsUpdatedEvent event) {
      for (Runnable listener : CommonEvents.TAGS_UPDATED.all()) {
         listener.run();
      }
   }

   @SubscribeEvent
   public static void onDatapackSync(OnDatapackSyncEvent event) {
      List<ServerPlayer> players = event.getPlayer() != null ? List.of(event.getPlayer()) : List.copyOf(event.getPlayerList().getPlayers());

      for (Consumer<List<ServerPlayer>> listener : CommonEvents.DATA_SYNC.all()) {
         listener.accept(players);
      }
   }

   @SubscribeEvent
   public static void onExplosionDetonate(Detonate event) {
      for (CommonEvents.Detonation listener : CommonEvents.EXPLOSION.all()) {
         listener.onDetonate(event.getLevel(), event.getExplosion(), event.getAffectedBlocks(), event.getAffectedEntities());
      }
   }

   @SubscribeEvent
   public static void onBlockPlaced(EntityPlaceEvent event) {
      for (CommonEvents.BlockChange listener : CommonEvents.BLOCK_PLACED.all()) {
         listener.onBlock(event.getLevel(), event.getPos());
      }
   }

   @SubscribeEvent
   public static void onBlockBroken(BreakEvent event) {
      for (CommonEvents.BlockBroken listener : CommonEvents.BLOCK_BROKEN.all()) {
         listener.onBroken(event.getLevel(), event.getPos(), event.getPlayer());
      }
   }

   @SubscribeEvent
   public static void onRightClickBlock(RightClickBlock event) {
      for (CommonEvents.UseBlock listener : CommonEvents.USE_BLOCK.all()) {
         listener.onUseBlock(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteract(EntityInteract event) {
      if (event.getTarget() instanceof FaunaPartEntity part && part.getParent() != null) {
         event.setCancellationResult(event.getEntity().interactOn(part.getParent(), event.getHand()));
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteractSpecific(EntityInteractSpecific event) {
      if (event.getTarget() instanceof FaunaPartEntity part && part.getParent() != null) {
         FaunaBase body = (FaunaBase)part.getParent();
         Vec3 at = part.onBody(event.getLocalPos());
         InteractionResult result = ForgeHooks.onInteractEntityAt(event.getEntity(), body, at, event.getHand());
         event.setCancellationResult(result != null ? result : body.interactAt(event.getEntity(), at, event.getHand()));
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      for (CommonEvents.CommandRegistration listener : CommonEvents.COMMANDS.all()) {
         listener.register(event.getDispatcher(), event.getBuildContext());
      }
   }

   @SubscribeEvent
   public static void onAddReloadListeners(AddReloadListenerEvent event) {
      CommonEvents.ReloadListenerSink sink = event::addListener;

      for (Consumer<CommonEvents.ReloadListenerSink> listener : CommonEvents.RELOAD_LISTENERS.all()) {
         listener.accept(sink);
      }
   }
}
