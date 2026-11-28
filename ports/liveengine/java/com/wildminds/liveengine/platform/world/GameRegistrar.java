package com.wildminds.liveengine.platform.world;

import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements.SpawnPredicate;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class GameRegistrar {
   private GameRegistrar() {
   }

   @FunctionalInterface
   public interface AttributeSink {
      void put(EntityType<? extends LivingEntity> var1, AttributeSupplier var2);
   }

   public interface PackSourceSink {
      PackType getPackType();

      void addRepositorySource(RepositorySource var1);
   }

   public interface SpawnPlacementSink {
      <T extends Mob> void registerOnGround(EntityType<T> var1, Types var2, SpawnPredicate<T> var3);
   }

   @FunctionalInterface
   public interface TradeSink {
      void add(VillagerProfession var1, int var2, ItemListing var3);
   }

   /** A trade a villager may offer (1.20.1's VillagerTrades.ItemListing; 26.2's trades are data, see the Dragons port). */
   @FunctionalInterface
   public interface ItemListing {
      @javax.annotation.Nullable
      net.minecraft.world.item.trading.MerchantOffer getOffer(net.minecraft.world.entity.Entity trader, net.minecraft.util.RandomSource random);
   }
}
