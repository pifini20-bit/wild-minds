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

   /** A road (to a new house) goes round a wall, through its gap, bridges a stream in planks and is laid as a dirt path. */
   @GameTest(environment = "wildminds-test:day", maxTicks = 40)
   public void aRoadGoesRoundAWallAndBridgesAStream(GameTestHelper helper) {
      Arena a = new Arena(helper, 300, 14, Blocks.GRASS_BLOCK);
      ServerLevel level = helper.getLevel();
      BlockPos c = helper.absolutePos(new BlockPos(0, 300, 0));
      // a wall across the floor, with a gap at its far end; and a stream beyond it, on stone
      for (int z = -14; z <= 10; z++) {
         for (int dy = 1; dy <= 3; dy++) {
            level.setBlock(c.offset(0, dy, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
         }
      }

      for (int z = -14; z <= 14; z++) {
         level.setBlock(c.offset(6, -1, z), Blocks.STONE.defaultBlockState(), 2);
         level.setBlock(c.offset(6, 0, z), Blocks.WATER.defaultBlockState(), 2);
      }

      BlockPos from = c.offset(-12, 0, 0);
      BlockPos bell = c.offset(12, 0, 0);
      java.util.List<BlockPos> way = com.wildminds.village.Roads.find(level, from, bell, from, 0, pos -> true);
      check(helper, way.size() >= 2, "a way is found (" + way.size() + " steps; from " + from.getY() + " height there "
         + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, from.getX() + 1, from.getZ())
         + " block " + level.getBlockState(from.east()) + ", at the bell " + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bell.getX(), bell.getZ()) + ")");
      check(helper, way.stream().noneMatch(w -> w.getX() == c.getX() && w.getZ() - c.getZ() <= 10), "round the wall, through its gap: "
         + way.stream().filter(w -> w.getX() == c.getX()).map(w -> w.getZ() - c.getZ()).toList());
      check(helper, way.getLast().closerThan(bell, 3.5), "to the bell (" + helper.relativePos(way.getLast()) + ")");
      int laid = com.wildminds.village.Roads.lay(level, way, "plains", pos -> true);
      // and given only a strip of ground the wall's gap lies outside, no way is found: a road never leaves its ground
      check(helper, com.wildminds.village.Roads.find(level, from, bell, from, 0, pos -> Math.abs(pos.getZ() - c.getZ()) <= 5).isEmpty(),
         "no road found outside the ground given (the gap is beyond it)");
      int paths = 0;
      int planks = 0;
      for (BlockPos p : BlockPos.betweenClosed(c.offset(-14, 0, -14), c.offset(14, 0, 14))) {
         paths += level.getBlockState(p).is(Blocks.DIRT_PATH) ? 1 : 0;
         planks += level.getBlockState(p).is(Blocks.OAK_PLANKS) ? 1 : 0;
      }

      check(helper, laid > 0 && paths >= 20, "laid as a dirt path (" + laid + " blocks changed, " + paths + " of path)");
      check(helper, planks > 0, "with a plank bridge over the stream (" + planks + ")");
      for (int z = -14; z <= 14; z++) {
         level.setBlock(c.offset(6, -1, z), Blocks.AIR.defaultBlockState(), 2);
      }

      a.done();
      helper.succeed();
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
         long weight = pool.getTemplates().stream().filter(p -> Workshops.location(p.getFirst()).startsWith("wildminds:village/")).mapToInt(p -> p.getSecond()).sum();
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

   /** The growth tests run side by side: the build speed and the rigged vote are theirs while any of them runs. */
   private static final java.util.concurrent.atomic.AtomicInteger BUILDING = new java.util.concurrent.atomic.AtomicInteger();
   private static double speed = 1.0;

   static void building() {
      if (BUILDING.getAndIncrement() == 0) {
         speed = com.wildminds.Config.get.villages.buildSpeed;
      }

      com.wildminds.Config.get.villages.buildSpeed = 8.0;
      com.wildminds.village.Growth.RIGGED = true;
   }

   static void built() {
      if (BUILDING.decrementAndGet() == 0) {
         com.wildminds.Config.get.villages.buildSpeed = speed;
         com.wildminds.village.Growth.RIGGED = null;
      }
   }

   /** The beds about {@code site} (as the village's homes): where, and what stands there. */
   static String beds(ServerLevel level, BlockPos site) {
      return level.getPoiManager().findAll(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME), b -> true, site, 10,
         net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).map(b -> b.toShortString() + "/" + level.getBlockState(b).getBlock().getDescriptionId())
         .toList().toString();
   }

   /** A wall about the arena's edge (barrier, two high), so nobody wanders off it and falls; or taken down again. */
   static void wall(ServerLevel level, BlockPos middle, int radius, boolean up) {
      for (int x = -radius; x <= radius; x++) {
         for (int z = -radius; z <= radius; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != radius) {
               continue;
            }

            for (int y = 1; y <= 2; y++) {
               level.setBlock(middle.offset(x, y, z), (up ? Blocks.BARRIER : Blocks.AIR).defaultBlockState(), 2);
            }
         }
      }
   }

   /** The settlement of {@code bell} forgotten (so no test after finds it, its land in their way). */
   static void unsettle(ServerLevel level, BlockPos bell) {
      for (com.wildminds.village.Realm.Settlement s : com.wildminds.village.Realm.settlements(level)) {
         if (s.bell().closerThan(bell, 32.0)) {
            com.wildminds.village.Realm.unfound(level, s.id());
         }
      }
   }

   /** The house built at {@code site} taken down again (its beds and all), so no other test finds it. */
   static void clearHouse(ServerLevel level, BlockPos site) {
      clearHouse(level, site, 6);
   }

   static void clearHouse(ServerLevel level, BlockPos site, int r) {
      for (BlockPos p : BlockPos.betweenClosed(site.offset(-r, 0, -r), site.offset(r, 14, r))) {
         if (!level.getBlockState(p).isAir()) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
         }
      }
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 4000)
   public void aVillageVotesBuildsAHouseLaysAPathAndANewcomerMovesIn(GameTestHelper helper) {
      // (work going begging, and no bed for anyone who would come: a house; a traveller comes from another settlement for
      // the work, and moves in)
      Arena a = new Arena(helper, 340, 30, Blocks.GRASS_BLOCK);
      ServerLevel level = helper.getLevel();
      wall(level, helper.absolutePos(new BlockPos(0, a.y, 0)), 30, true);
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
         // (wood and stone of their own for it: no waiting on a supplier of another test's)
         com.wildminds.job.Work.of(v).supplies().put("wood", 300);
         com.wildminds.job.Work.of(v).supplies().put("stone", 300);
         v.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.MEETING_POINT, net.minecraft.core.GlobalPos.of(level.dimension(), bell));
         people.add(v);
      }

      building();
      BlockPos[] site = new BlockPos[1];
      helper.runAfterDelay(3990, () -> check(helper, false, "timed out (" + built0() + "): project " + com.wildminds.village.Growth.projects(level).stream()
         .filter(p -> p.bell().equals(bell)).toList() + "; vote " + com.wildminds.village.Growth.RESULTS.get(bell) + "; builders "
         + people.stream().map(com.wildminds.village.Growth::building).toList() + "; need "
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

         // (the test world is crowded: a jobless villager of a test nearby may take the workstation a while, or a child
         // of one below have no bed, when the vote is called. So the house may be for a traveller come for the work, for
         // one of them with no bed, or for the children to grow into; whichever, it is built, joined to the bell by a path,
         // and settled)
         String settled = com.wildminds.village.Growth.SETTLED.get(site[0]);
         if (settled == null) {
            return;
         }

         java.util.UUID newcomer = com.wildminds.village.Growth.ARRIVED.get(site[0]);
         java.util.List<java.util.UUID> moved = com.wildminds.village.Growth.MOVED.get(site[0]);
         if (newcomer == null && moved != null && !moved.isEmpty()) {
            newcomer = moved.getFirst();
         }

         built();
         boolean bed = false;
         for (BlockPos p : BlockPos.betweenClosed(site[0].offset(-5, 0, -5), site[0].offset(5, 3, 5))) {
            bed |= level.getBlockState(p).is(net.minecraft.tags.BlockTags.BEDS);
         }

         check(helper, bed, "a house was built, with a bed in it, at " + helper.relativePos(site[0]));
         check(helper, level.getBlockState(com.wildminds.village.Growth.doorOf(level, bell)).getBlock() instanceof net.minecraft.world.level.block.DoorBlock,
            "with its door, toward the bell");
         Integer laid = com.wildminds.village.Growth.LAID.get(site[0]);
         check(helper, laid != null && laid > 0, "a path laid from its door to the bell: " + laid + " blocks");
         if (!settled.equals("room to grow")) {
            check(helper, newcomer != null && level.getEntity(newcomer) instanceof net.minecraft.world.entity.npc.villager.Villager v && v.isAlive(),
               "and someone came to live there (" + settled + ")");
            check(helper, ((net.minecraft.world.entity.npc.villager.Villager)level.getEntity(newcomer)).getBrain().getMemory(
               net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME).map(g -> g.pos().closerThan(site[0], 7.0)).orElse(false), "and moved into it: "
               + ((net.minecraft.world.entity.npc.villager.Villager)level.getEntity(newcomer)).getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME)
               + "; beds " + beds(level, site[0]));
            if (!people.contains(level.getEntity(newcomer))) {
               level.getEntity(newcomer).discard();
            }
         }

         clearHouse(level, site[0]);
         people.forEach(net.minecraft.world.entity.Entity::discard);
         unsettle(level, bell);
         level.setBlock(bell, Blocks.AIR.defaultBlockState(), 3);
         level.setBlock(helper.absolutePos(new BlockPos(4, a.y + 1, -4)), Blocks.AIR.defaultBlockState(), 3);
         wall(level, helper.absolutePos(new BlockPos(0, a.y, 0)), 30, false);
         a.done();
         helper.succeed();
      });
   }

   static String built0() {
      built();
      return "speed restored";
   }

   /**
    * Newlyweds with no home of their own: the village votes to build them one. Its builder (the carpenter) has stone but
    * no wood, and waits for the lumberjack to bring it; the couple lend a hand; when it is done they move in, each to a
    * bed of it.
    */
   @GameTest(environment = "wildminds-test:work", maxTicks = 6000)
   public void newlywedsGetAHomeBuiltWithWoodTheLumberjackBringsAndMoveIn(GameTestHelper helper) {
      Arena a = new Arena(helper, 90, 30, Blocks.GRASS_BLOCK);
      ServerLevel level = helper.getLevel();
      wall(level, helper.absolutePos(new BlockPos(0, a.y, 0)), 30, true);
      BlockPos bell = helper.absolutePos(new BlockPos(0, a.y + 1, 0));
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      BlockPos block = helper.absolutePos(new BlockPos(-6, a.y + 1, -6));
      level.setBlock(block, com.wildminds.job.Workstations.CHOPPING_BLOCK.defaultBlockState(), 3);
      var one = a.put(net.minecraft.world.entity.EntityTypes.VILLAGER, -2, 2, m -> true);
      var two = a.put(net.minecraft.world.entity.EntityTypes.VILLAGER, 0, 2, m -> true);
      com.wildminds.villager.Families.married(level, one, two);
      var carpenter = JobTests.worker(helper, a, com.wildminds.job.Workstations.CARPENTER, 2, 2);
      carpenter.setVillagerXp(20);
      com.wildminds.job.Work.of(carpenter).supplies().put("stone", 300);
      var lumberjack = JobTests.worker(helper, a, com.wildminds.job.Workstations.LUMBERJACK, -6, -4);
      lumberjack.setVillagerXp(20);
      JobTests.claim(helper, lumberjack, block);
      com.wildminds.job.Work.of(lumberjack).carry().put("wood", 400);
      java.util.List<net.minecraft.world.entity.npc.villager.Villager> people = java.util.List.of(one, two, carpenter, lumberjack);
      // (all of the village: they meet at its bell)
      people.forEach(v -> v.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.MEETING_POINT,
         net.minecraft.core.GlobalPos.of(level.dimension(), bell)));
      building();
      BlockPos[] site = new BlockPos[1];
      boolean[] seen = new boolean[3];
      helper.runAfterDelay(5990, () -> check(helper, false, "timed out (" + built0() + "): project " + com.wildminds.village.Growth.projects(level).stream()
         .filter(p -> p.bell().equals(bell)).toList() + "; vote " + com.wildminds.village.Growth.RESULTS.get(bell)
         + " need " + com.wildminds.village.Growth.need(level, bell) + "; builder " + com.wildminds.village.Growth.building(carpenter) + "; lumberjack "
         + com.wildminds.job.Workshop.doing(lumberjack) + " carries " + com.wildminds.job.Work.of(lumberjack).carry() + "; seen " + seen[0] + seen[1] + seen[2]));
      helper.onEachTick(() -> {
         if (site[0] == null) {
            com.wildminds.village.Growth.projects(level).stream().filter(p -> p.bell().equals(bell)).findFirst().ifPresent(p -> {
               site[0] = p.site();
               check(helper, com.wildminds.village.Growth.WED.equals(p.why()) && p.movers().containsAll(java.util.List.of(one.getUUID(), two.getUUID())),
                  "built for the newlyweds: " + p);
            });
            if (site[0] == null && helper.getTick() % 300 == 40) {
               people.forEach(v -> v.snapTo(bell.getX() + 0.5 + v.getRandom().nextInt(5) - 2, bell.getY(), bell.getZ() + 2.5, 0.0F, 0.0F));
               com.wildminds.village.Growth.callVote(level, bell);
            }

            return;
         }

         // waiting for the lumberjack's wood, and brought it; the couple helping
         seen[0] |= String.valueOf(com.wildminds.village.Growth.building(carpenter)).startsWith("Waiting for wood from " + com.wildminds.villager.Names.of(lumberjack));
         seen[1] |= String.valueOf(com.wildminds.job.Workshop.doing(lumberjack)).startsWith("Taking wood to " + com.wildminds.villager.Names.of(carpenter));
         seen[2] |= "Helping build the new house".equals(com.wildminds.village.Growth.building(one)) || "Helping build the new house".equals(
            com.wildminds.village.Growth.building(two));
         java.util.List<java.util.UUID> moved = com.wildminds.village.Growth.MOVED.get(site[0]);
         if (moved == null) {
            return;
         }

         built();
         check(helper, seen[0] && seen[1], "the builder waited for wood, and the lumberjack brought it: " + seen[0] + seen[1]);
         check(helper, seen[2], "the couple lent a hand");
         check(helper, moved.contains(one.getUUID()) && moved.contains(two.getUUID()), "they moved in: " + moved + " (alive " + one.isAlive() + "/" + two.isAlive()
            + " at " + helper.relativePos(one.blockPosition()) + ", " + helper.relativePos(two.blockPosition()) + ")");
         for (var v : java.util.List.of(one, two)) {
            BlockPos home = v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME).map(g -> g.pos()).orElse(null);
            check(helper, home != null && home.closerThan(site[0], 7.0) && level.getBlockState(home).is(net.minecraft.tags.BlockTags.BEDS),
               "each to a bed of it: " + home + "; beds " + beds(level, site[0]) + "; moved " + moved);
         }

         people.forEach(net.minecraft.world.entity.Entity::discard);
         clearHouse(level, site[0]);
         unsettle(level, bell);
         level.setBlock(bell, Blocks.AIR.defaultBlockState(), 3);
         level.setBlock(block, Blocks.AIR.defaultBlockState(), 3);
         wall(level, helper.absolutePos(new BlockPos(0, a.y, 0)), 30, false);
         a.done();
         helper.succeed();
      });
   }
}
