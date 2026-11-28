package com.wildminds.liveengine.platform.forge;

import java.util.function.Consumer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements.SpawnPredicate;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import com.wildminds.port.forge.event.AddPackFindersEvent;
import com.wildminds.port.forge.event.entity.EntityAttributeCreationEvent;
import com.wildminds.port.forge.event.entity.SpawnPlacementRegisterEvent;
import com.wildminds.port.forge.event.entity.SpawnPlacementRegisterEvent.Operation;
import com.wildminds.port.forge.eventbus.api.SubscribeEvent;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber.Bus;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.world.GameRegistrar;

@EventBusSubscriber(
   modid = "liveengine",
   bus = Bus.MOD
)
public final class ForgeModBridge {
   private ForgeModBridge() {
   }

   @SubscribeEvent
   public static void onEntityAttributes(EntityAttributeCreationEvent event) {
      GameRegistrar.AttributeSink sink = event::put;

      for (Consumer<GameRegistrar.AttributeSink> listener : CommonEvents.ENTITY_ATTRIBUTES.all()) {
         listener.accept(sink);
      }
   }

   @SubscribeEvent
   public static void onSpawnPlacements(final SpawnPlacementRegisterEvent event) {
      GameRegistrar.SpawnPlacementSink sink = new GameRegistrar.SpawnPlacementSink() {
         @Override
         public <T extends Mob> void registerOnGround(EntityType<T> type, Types heightmap, SpawnPredicate<T> predicate) {
            event.register(type, Type.ON_GROUND, heightmap, predicate, Operation.REPLACE);
         }
      };

      for (Consumer<GameRegistrar.SpawnPlacementSink> listener : CommonEvents.SPAWN_PLACEMENTS.all()) {
         listener.accept(sink);
      }
   }

   @SubscribeEvent
   public static void onAddPackFinders(final AddPackFindersEvent event) {
      GameRegistrar.PackSourceSink sink = new GameRegistrar.PackSourceSink() {
         @Override
         public PackType getPackType() {
            return event.getPackType();
         }

         @Override
         public void addRepositorySource(RepositorySource source) {
            event.addRepositorySource(source);
         }
      };

      for (Consumer<GameRegistrar.PackSourceSink> listener : CommonEvents.PACK_SOURCES.all()) {
         listener.accept(sink);
      }
   }
}
