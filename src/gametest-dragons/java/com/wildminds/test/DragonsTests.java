package com.wildminds.test;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.genetics.core.GeneticsSequenceBuffer;
import pifini20bit.dominanceambitionbookofdragons.entity.ModEntities;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.villager.ModVillagers;

/**
 * The Dragons port (only in the -Pdragons build): every dragon spawns and lives on the Live Engine, the mod's data loads
 * in 26.2's formats (recipes, advancements, loot, structures, the hooligan's trade sets, tags), the ids 1.4.2 renamed
 * still resolve, the sealed asset container opens, a hooligan offers 1.20.1's trades and a dispenser saddles a tame
 * dragon.
 */
public class DragonsTests {
   static final String NS = "dominanceambitionbookofdragons";

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath(NS, path);
   }

   static List<EntityType<? extends DragonBase>> dragons() {
      return List.of(
         ModEntities.NIGHTFURY.get(), ModEntities.DEADLYNADDER.get(), ModEntities.SKRILL.get(), ModEntities.MONSTROUSNIGHTMARE.get(),
         ModEntities.GRONCKLE.get(), ModEntities.HIDEOUS_ZIPPLEBACK.get(), ModEntities.WHISPERING_DEATH.get(),
         ModEntities.TERRIBLE_TERROR.get(), ModEntities.HOBGOBBLER.get(), ModEntities.SPEED_STINGER.get());
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 40)
   public void dragonsDataLoadsInTheNewFormats(GameTestHelper helper) {
      MinecraftServer server = helper.getLevel().getServer();
      long recipes = server.getRecipeManager().getRecipes().stream().filter(r -> r.id().identifier().getNamespace().equals(NS)).count();
      HerdTests.check(helper, recipes >= 46, "the 46 recipes load (" + recipes + ")");
      HerdTests.check(helper, server.getAdvancements().get(id("dragon_tamer")) != null, "advancements load");
      HerdTests.check(helper, server.getAdvancements().get(id("recipes/ball_plush")) != null, "recipe advancements load");
      for (String table : new String[]{"entities/gronckle", "chests/stoker_den", "blocks/placeable_gronckle_scales"}) {
         LootTable loot = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id(table)));
         HerdTests.check(helper, loot != LootTable.EMPTY, "loot table " + table + " loads");
      }
      for (String structure : new String[]{"roost_cave", "roost_cliff", "roost_glade", "roost_wetland", "roost_barrens"}) {
         HerdTests.check(helper, server.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(ResourceKey.create(Registries.STRUCTURE, id(structure))).isPresent(),
            "structure " + structure + " loads");
      }
      for (int level = 1; level <= 5; level++) {
         var set = server.registryAccess().lookupOrThrow(Registries.TRADE_SET).get(ResourceKey.create(Registries.TRADE_SET, id("hooligan/level_" + level)));
         HerdTests.check(helper, set.isPresent(), "the hooligan's level " + level + " trade set loads");
         TradeSet trades = set.get().value();
         HerdTests.check(helper, trades.getTrades().size() == 2, "with its two trades (" + trades.getTrades().size() + ")");
      }
      for (EntityType<? extends DragonBase> type : dragons()) {
         HerdTests.check(helper, type.builtInRegistryHolder().is(EntityTypeTags.CAN_EQUIP_SADDLE), BuiltInRegistries.ENTITY_TYPE.getKey(type) + " can be saddled by a dispenser");
      }
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 20)
   public void renamedIdsAndTheSealedAssetsResolve(GameTestHelper helper) {
      HerdTests.check(helper, BuiltInRegistries.ENTITY_TYPE.getValue(id("hiddeous_zippleback")) == ModEntities.HIDEOUS_ZIPPLEBACK.get(),
         "the misspelt zippleback id is the zippleback");
      HerdTests.check(helper, BuiltInRegistries.ITEM.getValue(id("hiddeouszippleback_scales")) == BuiltInRegistries.ITEM.getValue(id("hideouszippleback_scales")),
         "and its scales the zippleback's scales");
      HerdTests.check(helper, BuiltInRegistries.ITEM.getValue(id("hideouszippleback_scales")) != Items.AIR, "which are an item");
      int sealed = GeneticsSequenceBuffer.paths(NS).size();
      HerdTests.check(helper, sealed == 640, "the sealed container opens with its 640 assets (" + sealed + ")");
      HerdTests.check(helper, GeneticsSequenceBuffer.has(NS, "sounds/item/dragon_whistle1.ogg"), "a whistle's sound among them");
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 220)
   public void everyDragonSpawnsAndLives(GameTestHelper helper) {
      Arena a = new Arena(helper, 60, 40, Blocks.STONE);
      ServerLevel level = helper.getLevel();
      List<DragonBase> spawned = new ArrayList<>();
      int i = 0;
      for (EntityType<? extends DragonBase> type : dragons()) {
         DragonBase dragon = type.create(level, EntitySpawnReason.COMMAND);
         HerdTests.check(helper, dragon != null, "a " + BuiltInRegistries.ENTITY_TYPE.getKey(type) + " is made");
         Vec3 at = a.at(-32 + (i % 5) * 16, -12 + (i / 5) * 24);
         dragon.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
         dragon.setPersistenceRequired();
         HerdTests.check(helper, level.addFreshEntity(dragon), "and added to the level");
         spawned.add(dragon);
         i++;
      }
      helper.runAfterDelay(200, () -> {
         for (DragonBase dragon : spawned) {
            String name = BuiltInRegistries.ENTITY_TYPE.getKey(dragon.getType()).toString();
            HerdTests.check(helper, dragon.isAlive() && !dragon.isRemoved(), name + " lives 200 ticks (health " + dragon.getHealth() + ")");
            HerdTests.check(helper, dragon.getHealth() > 0.0F, name + " has its health");
            dragon.discard();
         }
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 40)
   public void aHooliganOffersItsTrades(GameTestHelper helper) {
      Arena a = new Arena(helper, 50);
      ServerLevel level = helper.getLevel();
      Villager villager = net.minecraft.world.entity.EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
      Vec3 at = a.at(0, 0);
      villager.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
      villager.setVillagerData(villager.getVillagerData().withProfession(ModVillagers.HOOLIGAN.holder()).withLevel(1));
      level.addFreshEntity(villager);
      List<MerchantOffer> offers = villager.getOffers();
      HerdTests.check(helper, offers.size() == 2, "a novice hooligan offers two trades (" + offers.size() + ")");
      HerdTests.check(helper, offers.stream().anyMatch(o -> o.getResult().is(BuiltInRegistries.ITEM.getValue(id("book_of_dragons")))
         && o.getBaseCostA().is(Items.IRON_INGOT) && o.getMaxUses() == 1), "the Book of Dragons for an iron ingot, once");
      HerdTests.check(helper, offers.stream().anyMatch(o -> o.getResult().is(Items.IRON_AXE) && o.getBaseCostA().is(Items.EMERALD)
         && o.getBaseCostA().getCount() == 4 && o.getMaxUses() == 12), "an iron axe for four emeralds, twelve times");
      villager.discard();
      a.done();
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 60)
   public void aDispenserSaddlesATameDragon(GameTestHelper helper) {
      Arena a = new Arena(helper, 70, 16, Blocks.STONE);
      ServerLevel level = helper.getLevel();
      ServerPlayer owner = TestPlayers.inLevel(helper, GameType.SURVIVAL, 6.5, 71.0, 6.5, "rider");
      BlockPos dispenser = helper.absolutePos(new BlockPos(0, 71, 0));
      level.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST), 3);
      ((DispenserBlockEntity) level.getBlockEntity(dispenser)).setItem(0, new ItemStack(Items.SADDLE));
      DragonBase dragon = ModEntities.GRONCKLE.get().create(level, EntitySpawnReason.COMMAND);
      Vec3 in = Vec3.atBottomCenterOf(dispenser.east());
      dragon.snapTo(in.x, in.y, in.z, 0.0F, 0.0F);
      dragon.setPersistenceRequired();
      level.addFreshEntity(dragon);
      // a dragon is tame once owned and its taming ritual done (DragonBase.isTame; the debug stick's way)
      dragon.tame(owner);
      dragon.adopt(owner.getUUID());
      HerdTests.check(helper, dragon.isSaddleable(), "a tame gronckle can be saddled (rideable " + dragon.supportsRiding() + ")");
      helper.runAfterDelay(5, () -> level.setBlock(dispenser.below(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
      helper.runAfterDelay(20, () -> {
         HerdTests.check(helper, dragon.isSaddled(), "the dispenser saddled it");
         HerdTests.check(helper, ((DispenserBlockEntity) level.getBlockEntity(dispenser)).getItem(0).isEmpty(), "and its saddle was used");
         dragon.discard();
         level.setBlock(dispenser, Blocks.AIR.defaultBlockState(), 3);
         level.setBlock(dispenser.below(), Blocks.AIR.defaultBlockState(), 3);
         owner.discard();
         a.done();
         helper.succeed();
      });
   }
}
