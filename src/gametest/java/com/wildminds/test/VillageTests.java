package com.wildminds.test;

import com.wildminds.job.Workstations;
import com.wildminds.village.Workshops;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Villages: the game's village house pools, as a world starts, hold Wild Minds' five workshops in each of their styles
 * (through Moog's Structure Lib); and a workshop placed over a drop stands on its footings, carried down to the ground
 * by the library's pillar processor, its workstation facing its door and a bed in it.
 */
public class VillageTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   @GameTest(environment = "wildminds-test:day")
   public void workshopsAreAmongTheVillagesHouses(GameTestHelper helper) {
      var pools = helper.getLevel().registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
      for (String style : Workshops.STYLES) {
         var pool = pools.getValue(Identifier.withDefaultNamespace("village/" + style + "/houses"));
         check(helper, pool != null, "the game's " + style + " houses");
         long ours = pool.getTemplates().stream().map(p -> Workshops.location(p.getFirst())).distinct()
            .filter(l -> l.startsWith("wildminds:village/" + style + "/")).count();
         check(helper, ours == Workshops.HOUSES.size(), style + " villages have the " + Workshops.HOUSES.size() + " workshops among their houses: " + ours);
         long weight = pool.getTemplates().stream().filter(p -> Workshops.location(p.getFirst()).startsWith("wildminds:")).mapToInt(p -> p.getSecond()).sum();
         check(helper, weight == 2L * Workshops.HOUSES.size(), "each as likely as one of the game's houses: " + weight);
      }

      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:day")
   public void aWorkshopStandsOnFootingsCarriedDownToTheGround(GameTestHelper helper) {
      Arena a = new Arena(helper, 355);
      ServerLevel level = helper.getLevel();
      StructureTemplate bakery = level.getStructureManager().get(Identifier.fromNamespaceAndPath("wildminds", "village/plains/bakery")).orElseThrow();
      BlockPos at = helper.absolutePos(new BlockPos(-4, a.y + 4, -4));
      StructurePlaceSettings settings = new StructurePlaceSettings();
      level.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST)
         .getValue(Identifier.fromNamespaceAndPath("wildminds", "footing"))
         .list().forEach(settings::addProcessor);
      bakery.placeInWorld(level, at, at, settings, level.getRandom(), 2);
      var oven = level.getBlockState(at.offset(6, 1, 4));
      check(helper, oven.is(Workstations.BREAD_OVEN), "its workstation: " + oven);
      check(helper, oven.getValue(HorizontalDirectionalBlock.FACING) == Direction.WEST, "facing its door");
      check(helper, level.getBlockState(at.offset(2, 1, 6)).is(net.minecraft.tags.BlockTags.BEDS), "a bed in it");
      check(helper, level.getBlockState(at.offset(6, 1, 3)).is(Blocks.BARREL), "a barrel by the oven (its workshop store)");
      for (BlockPos corner : new BlockPos[]{at.offset(1, 0, 1), at.offset(7, 0, 7)}) {
         for (int dy = 1; dy <= 3; dy++) {
            check(helper, level.getBlockState(corner.below(dy)).is(Blocks.COBBLESTONE), "its footing carried down to the ground under "
               + helper.relativePos(corner) + ", " + dy + " down: " + level.getBlockState(corner.below(dy)));
         }
      }

      for (BlockPos p : BlockPos.betweenClosed(at.offset(0, -3, 0), at.offset(8, 7, 8))) {
         level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
      }

      a.done();
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 4000)
   public void aVillageVotesBuildsAHouseLaysAPathAndANewcomerMovesIn(GameTestHelper helper) {
      Arena a = new Arena(helper, 330, 30, Blocks.GRASS_BLOCK);
      ServerLevel level = helper.getLevel();
      BlockPos bell = helper.absolutePos(new BlockPos(0, a.y + 1, 0));
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      level.setBlock(helper.absolutePos(new BlockPos(4, a.y + 1, -4)), Blocks.LECTERN.defaultBlockState(), 3);
      java.util.List<net.minecraft.world.entity.npc.villager.Villager> people = new java.util.ArrayList<>();
      for (int i = 0; i < 3; i++) {
         var v = a.put(net.minecraft.world.entity.EntityTypes.VILLAGER, -2 + 2 * i, 2, m -> true);
         v.setVillagerData(v.getVillagerData().withProfession(net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION
            .getOrThrow(net.minecraft.world.entity.npc.villager.VillagerProfession.MASON)).withLevel(2));
         v.setVillagerXp(20);
         v.refreshBrain(level);
         people.add(v);
      }

      double speed = com.wildminds.Config.get.villages.buildSpeed;
      com.wildminds.Config.get.villages.buildSpeed = 8.0;
      com.wildminds.village.Growth.RIGGED = true;
      BlockPos[] site = new BlockPos[1];
      helper.runAfterDelay(3990, () -> check(helper, false, "timed out: projects " + com.wildminds.village.Growth.projects(level) + " need "
         + com.wildminds.village.Growth.need(level, bell) + " meeting " + people.stream().map(v -> v.getBrain().getMemory(
            net.minecraft.world.entity.ai.memory.MemoryModuleType.MEETING_POINT).map(g -> helper.relativePos(g.pos()).toShortString()).orElse("-")).toList()
         + " at " + people.stream().map(v -> helper.relativePos(v.blockPosition()).toShortString()).toList()));
      helper.onEachTick(() -> {
         if (site[0] == null) {
            com.wildminds.village.Growth.projects(level).stream().filter(p -> p.bell().equals(bell)).findFirst().ifPresent(p -> site[0] = p.site());
            if (site[0] == null && helper.getTick() % 300 == 40) {
               // (gathered about the bell, they are called to vote; as they would be at their meeting)
               people.forEach(v -> v.snapTo(bell.getX() + 0.5 + v.getRandom().nextInt(5) - 2, bell.getY(), bell.getZ() + 2.5, 0.0F, 0.0F));
               com.wildminds.village.Growth.callVote(level, bell);
            }

            return;
         }

         java.util.UUID newcomer = com.wildminds.village.Growth.ARRIVED.get(site[0]);
         if (newcomer == null) {
            return;
         }

         com.wildminds.Config.get.villages.buildSpeed = speed;
         com.wildminds.village.Growth.RIGGED = null;
         boolean bed = false;
         for (BlockPos p : BlockPos.betweenClosed(site[0].offset(-5, 0, -5), site[0].offset(5, 3, 5))) {
            bed |= level.getBlockState(p).is(net.minecraft.tags.BlockTags.BEDS);
         }

         check(helper, bed, "a house was built, with a bed in it, at " + helper.relativePos(site[0]));
         check(helper, level.getBlockState(com.wildminds.village.Growth.doorOf(level, bell)).getBlock() instanceof net.minecraft.world.level.block.DoorBlock,
            "with its door, toward the bell");
         Integer laid = com.wildminds.village.Growth.LAID.get(site[0]);
         check(helper, laid != null && laid > 0, "a path laid from its door to the bell (Moog's Paths): " + laid + " blocks");
         check(helper, level.getEntity(newcomer) instanceof net.minecraft.world.entity.npc.villager.Villager v && v.isAlive(), "and a newcomer came");
         level.getEntity(newcomer).discard();
         people.forEach(net.minecraft.world.entity.Entity::discard);
         level.setBlock(bell, Blocks.AIR.defaultBlockState(), 3);
         level.setBlock(helper.absolutePos(new BlockPos(4, a.y + 1, -4)), Blocks.AIR.defaultBlockState(), 3);
         a.done();
         helper.succeed();
      });
   }
}
