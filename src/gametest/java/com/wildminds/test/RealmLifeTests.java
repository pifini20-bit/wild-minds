package com.wildminds.test;

import com.wildminds.Config;
import com.wildminds.village.Growth;
import com.wildminds.village.Land;
import com.wildminds.village.Library;
import com.wildminds.village.Pyramid;
import com.wildminds.village.Realm;
import com.wildminds.village.RealmMap;
import com.wildminds.village.Routes;
import com.wildminds.village.Wilds;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The realm's life (2.7): a settlement rises only on what is beneath it (farms; settlements of its kingdom about a town,
 * towns about a city); a hamlet without farms wants a homestead before all else; every kingdom builds homesteads, its
 * shrines, inns, guildhalls, temples and manors, and has its landmarks, bandit camps and ruins; a settlement's road runs to
 * the nearest greater one of its kingdom, and a caravan sets out along it; the realm's map shows them; a camp's bandits
 * gather when a player comes, and, dead, the camp is cleared (a ruin, its spawner broken), and its people say so.
 */
public class RealmLifeTests {
   static final String[] STYLES = {"plains", "taiga", "snowy", "desert", "savanna"};

   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   static String lacks(ServerLevel level, UUID id, String rank) {
      return Pyramid.lacks(level, Realm.byId(level, id), rank, Realm.settlements(level));
   }

   /** The middle of the chunk {@code dx} chunks east of the test's, far out, at {@code y} over it. */
   static BlockPos far(GameTestHelper helper, int dx, int y) {
      BlockPos o = helper.absolutePos(new BlockPos(0, y, 0)).offset(dx, 0, 0);
      return new BlockPos((o.getX() >> 4 << 4) + 8, o.getY(), (o.getZ() >> 4 << 4) + 8);
   }

   /** The chunks from ({@code x0}, {@code z0}) to ({@code x1}, {@code z1}) (blocks) loaded now and held; how to let them go. */
   static Runnable hold(ServerLevel level, int x0, int z0, int x1, int z1) {
      List<long[]> held = new ArrayList<>();
      for (int x = x0 >> 4; x <= x1 >> 4; x++) {
         for (int z = z0 >> 4; z <= z1 >> 4; z++) {
            level.getChunk(x, z);
            TestChunks.hold(level, x, z);
            held.add(new long[] {x, z});
         }
      }

      return () -> held.forEach(c -> TestChunks.release(level, (int)c[0], (int)c[1]));
   }

   static int count(StructureTemplate t, Block b) {
      return t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), b).size();
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 60)
   public void aSettlementRisesOnlyOnFarmsAndOnNeighboursOfItsKingdom(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos a = far(helper, 40000, 230);
      Runnable release = hold(level, a.getX(), a.getZ(), a.getX(), a.getZ());
      Realm.Settlement s = Realm.foundAs(level, a, Realm.Kingdom.ALDERMERE);
      Realm.rank(level, s.id(), "hamlet");
      List<UUID> made = new ArrayList<>(List.of(s.id()));
      List<BlockPos> composters = new ArrayList<>();
      Pyramid.ON = true;
      String noFarms = lacks(level, s.id(), "village");
      for (int i = 0; i < 2; i++) {
         composters.add(a.offset(-3 + i * 2, 0, 3));
         level.setBlock(composters.getLast(), Blocks.COMPOSTER.defaultBlockState(), 3);
      }

      // (a farm is a farmer's workstation, counted once the game has it as one, a tick on)
      helper.runAfterDelay(5, () -> {
         check(helper, noFarms != null && noFarms.contains("2 more farms"), "a hamlet without farms is held back: " + noFarms);
         String two = lacks(level, s.id(), "village");
         check(helper, two == null, "two farms, and it may be a village: " + two);
         String town = lacks(level, s.id(), "town");
         check(helper, town != null && town.contains("1 more farm"), "a town wants three: " + town);
         composters.add(a.offset(3, 0, 3));
         level.setBlock(composters.getLast(), Blocks.COMPOSTER.defaultBlockState(), 3);
      });
      helper.runAfterDelay(10, () -> {
         String alone = lacks(level, s.id(), "town");
         check(helper, alone != null && alone.contains("settlements of its kingdom"), "three farms, but alone it is no town: " + alone);
         Realm.Settlement east = Realm.foundAs(level, a.offset(300, 0, 0), Realm.Kingdom.ALDERMERE);
         Realm.Settlement west = Realm.foundAs(level, a.offset(-300, 0, 0), Realm.Kingdom.ALDERMERE);
         made.add(east.id());
         made.add(west.id());
         String neighboured = lacks(level, s.id(), "town");
         check(helper, neighboured == null, "with two of its kingdom about it, a town: " + neighboured);
         String city = lacks(level, s.id(), "city");
         check(helper, city != null && city.contains("1 more farm"), "a city wants four farms: " + city);
         composters.add(a.offset(3, 0, -3));
         level.setBlock(composters.getLast(), Blocks.COMPOSTER.defaultBlockState(), 3);
      });
      helper.runAfterDelay(15, () -> {
         try {
            String hamlets = lacks(level, s.id(), "city");
            check(helper, hamlets != null && hamlets.contains("towns of its kingdom"), "a city wants towns about it, not hamlets: " + hamlets);
            Realm.rank(level, made.get(1), "town");
            Realm.rank(level, made.get(2), "town");
            String towns = lacks(level, s.id(), "city");
            check(helper, towns == null, "with two towns about it, a city: " + towns);
            int was = Config.get.villages.maxCities;
            Config.get.villages.maxCities = 0;
            String full = lacks(level, s.id(), "city");
            Config.get.villages.maxCities = was;
            check(helper, full != null && full.contains("cities enough"), "but not past the kingdom's cities: " + full);
         } finally {
            Pyramid.ON = null;
            made.forEach(id -> Realm.unfound(level, id));
            composters.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 3));
            release.run();
         }

         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 20)
   public void everyKingdomBuildsHomesteadsHallsAndTemplesAndHasItsWilds(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      for (String style : STYLES) {
         List<Library.Entry> mine = Library.every().stream().filter(e -> e.styles().contains(style)).toList();
         Library.Entry home = mine.stream().filter(e -> e.kind().equals(Library.HOMESTEAD)).findFirst().orElse(null);
         check(helper, home != null, style + " has a homestead");
         StructureTemplate t = level.getStructureManager().get(home.template(style)).orElse(null);
         check(helper, t != null, style + "'s homestead has its template");
         int farmland = count(t, Blocks.FARMLAND);
         int water = count(t, Blocks.WATER);
         check(helper, farmland >= 16 && water >= 1 && count(t, Blocks.COMPOSTER) >= 1 && home.beds() >= 2,
            style + "'s homestead is a house of two beds with a watered field: " + farmland + " farmland, " + water + " water, " + home.beds() + " beds");
         for (String role : List.of("shrine", "inn", "guildhall", "temple", "manor")) {
            check(helper, mine.stream().anyMatch(e -> role.equals(e.role())), style + " builds a " + role);
         }

         check(helper, mine.stream().anyMatch(e -> e.kind().equals(Library.LANDMARK)), style + " has its landmarks");
         Library.Entry camp = mine.stream().filter(e -> e.kind().equals(Library.CAMP)).findFirst().orElse(null);
         StructureTemplate ct = camp == null ? null : level.getStructureManager().get(camp.template(style)).orElse(null);
         check(helper, ct != null && count(ct, Blocks.CHEST) >= 1 && count(ct, Blocks.CAMPFIRE) >= 1, style + " has a bandit camp, a fire and a chest of loot");
         Library.Entry ruin = mine.stream().filter(e -> e.kind().equals(Library.RUIN)).findFirst().orElse(null);
         StructureTemplate rt = ruin == null ? null : level.getStructureManager().get(ruin.template(style)).orElse(null);
         check(helper, rt != null && count(rt, Blocks.SPAWNER) == 1 && count(rt, Blocks.CHEST) >= 1, style + " has a ruin, a spawner and a chest beneath it");
      }

      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 40)
   public void aHamletWithoutFarmsWantsAHomesteadBeforeAllElse(GameTestHelper helper) {
      Arena a = new Arena(helper, 318, 14, Blocks.GRASS_BLOCK);
      ServerLevel level = helper.getLevel();
      BlockPos bell = helper.absolutePos(new BlockPos(0, a.y + 1, 0));
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      // (beds to spare, even if one is taken meanwhile: nobody wants for a home)
      List<BlockPos> beds = new ArrayList<>();
      for (int i = 0; i < 3; i++) {
         BlockPos head = helper.absolutePos(new BlockPos(-6 + 6 * i, a.y + 1, 6));
         level.setBlock(head, Blocks.BED.white().defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD), 3);
         level.setBlock(head.south(), Blocks.BED.white().defaultBlockState().setValue(BedBlock.PART, BedPart.FOOT), 3);
         beds.add(head);
      }
      List<Villager> people = new ArrayList<>();
      for (int i = 0; i < 4; i++) {
         Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, -3 + 2 * i, -3, m -> true);
         v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
         people.add(v);
      }

      Realm.Settlement s = Realm.found(level, bell);
      Realm.rank(level, s.id(), "hamlet");
      helper.runAfterDelay(5, () -> {
         Predicate<String> only = Library.ONLY;
         Growth.Need need;
         Growth.Need unbound;
         int farms;
         try {
            Pyramid.ON = true;
            // (the library's homesteads let in for it, as the game has them)
            Library.ONLY = name -> only == null || only.test(name) || Library.every().stream().anyMatch(e -> e.name().equals(name) && e.kind().equals(Library.HOMESTEAD));
            farms = Pyramid.farms(level, bell);
            need = Growth.need(level, bell);
            Pyramid.ON = false;
            unbound = Growth.need(level, bell);
         } finally {
            Library.ONLY = only;
            Pyramid.ON = null;
         }

         try {
            check(helper, farms == 0, "no farms about it: " + farms);
            check(helper, need != null && Growth.FARM.equals(need.why()), "it wants a farm first: " + (need == null ? null : need.why()));
            Library.Entry e = Library.every().stream().filter(x -> x.name().equals(need.piece())).findFirst().orElse(null);
            check(helper, e != null && e.kind().equals(Library.HOMESTEAD) && e.styles().contains("plains"), "a homestead of its own style: " + need.piece());
            check(helper, need.movers().size() == 2, "a family of two to work it: " + need.movers().size());
            check(helper, unbound == null || !Growth.FARM.equals(unbound.why()), "without the pyramid, no farm first: " + (unbound == null ? null : unbound.why()));
         } finally {
            Realm.unfound(level, s.id());
            people.forEach(Entity::discard);
            for (BlockPos head : beds) {
               level.setBlock(head, Blocks.AIR.defaultBlockState(), 3);
               level.setBlock(head.south(), Blocks.AIR.defaultBlockState(), 3);
            }

            level.setBlock(bell, Blocks.AIR.defaultBlockState(), 3);
            a.done();
         }

         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 40)
   public void aHamletsRoadRunsToItsTownACaravanSetsOutAndTheMapShowsThem(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos a0 = far(helper, 60000, 0);
      Runnable release = hold(level, a0.getX() - 32, a0.getZ() - 32, a0.getX() + 96 + 32, a0.getZ() + 32);
      int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, a0.getX(), a0.getZ());
      BlockPos a = new BlockPos(a0.getX(), ground, a0.getZ());
      BlockPos b = a.offset(96, 0, 0);
      level.setBlock(a, Blocks.BELL.defaultBlockState(), 3);
      level.setBlock(b, Blocks.BELL.defaultBlockState(), 3);
      Realm.Settlement hamlet = Realm.foundAs(level, a, Realm.Kingdom.ALDERMERE);
      Realm.Settlement town = Realm.foundAs(level, b, Realm.Kingdom.ALDERMERE);
      Realm.rank(level, hamlet.id(), "hamlet");
      Realm.rank(level, town.id(), "town");
      WanderingTrader[] m = new WanderingTrader[1];
      try {
         Routes.ONLY.add(hamlet.id());
         Routes.plan(level);
         Routes.Route r = Routes.routes(level).stream().filter(x -> x.from().equals(hamlet.id())).findFirst().orElse(null);
         check(helper, r != null && r.to().equals(town.id()), "the hamlet's road is planned to the town: " + r);
         check(helper, Routes.routes(level).stream().noneMatch(x -> x.from().equals(town.id())), "and none from the town to the hamlet");
         for (int i = 0; i < 6 && !Routes.routes(level).stream().filter(x -> x.from().equals(hamlet.id())).findFirst().orElseThrow().done(); i++) {
            Routes.lay(level);
         }

         Routes.Route laid = Routes.routes(level).stream().filter(x -> x.from().equals(hamlet.id())).findFirst().orElseThrow();
         check(helper, laid.done() && laid.trail().size() >= 6, "laid all the way, leg by leg: " + laid.done() + ", " + laid.trail().size() + " waypoints");
         int path = 0;
         for (int x = 8; x <= 88; x++) {
            for (int z = -2; z <= 2; z++) {
               BlockPos p = a.offset(x, -1, z);
               if (level.getBlockState(p).is(Blocks.DIRT_PATH) || level.getBlockState(p.below()).is(Blocks.DIRT_PATH)) {
                  path++;
               }
            }
         }

         check(helper, path >= 60, "a road of the plains between them: " + path + " path blocks");
         m[0] = Routes.setOut(level, laid, 0, 1);
         check(helper, m[0] != null && m[0].getCustomName() != null && m[0].getCustomName().getString().equals("Caravan for " + town.name()),
            "a caravan sets out for the town: " + (m[0] == null ? null : m[0].getCustomName()));
         List<Donkey> pack = level.getEntitiesOfClass(Donkey.class, m[0].getBoundingBox().inflate(6.0), l -> l.getLeashHolder() == m[0] && l.hasChest());
         check(helper, pack.size() == 2, "its two pack donkeys on their leads, laden: " + pack.size());
         check(helper, Routes.caravan(hamlet.id()) != null, "and it is the hamlet's caravan");

         // ---- the realm's map
         RealmMap.Data map = RealmMap.of(level, a);
         check(helper, map.cells().length == map.w() * map.h() && map.w() == RealmMap.RADIUS * 2 / RealmMap.CELL, "the map is " + map.w() + " cells across");
         RealmMap.Place hp = map.places().stream().filter(p -> p.name().equals(hamlet.name())).findFirst().orElse(null);
         RealmMap.Place tp = map.places().stream().filter(p -> p.name().equals(town.name())).findFirst().orElse(null);
         check(helper, hp != null && hp.rank() == 0 && hp.kingdom() == Realm.Kingdom.ALDERMERE.ordinal() + 1 && tp != null && tp.rank() == 2,
            "both on the map by their ranks: " + hp + ", " + tp);
         check(helper, map.roads().stream().anyMatch(x -> x.done() && x.trail().length == laid.trail().size() * 2), "and the road between them");
         int i = (a.getX() - map.x0()) / RealmMap.CELL;
         int j = (a.getZ() - map.z0()) / RealmMap.CELL;
         int cell = map.cells()[j * map.w() + i] & 0xFF;
         check(helper, !Land.on() || (cell & 64) != 0 && (cell >> 3 & 7) == Realm.Kingdom.ALDERMERE.ordinal() + 1, "its bell in Aldermere's held land: " + cell);
         check(helper, (cell & 7) == RealmMap.PLAIN, "on the plains: " + (cell & 7));
         RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
         RealmMap.Data.CODEC.encode(buf, map);
         RealmMap.Data back = RealmMap.Data.CODEC.decode(buf);
         check(helper, back.places().equals(map.places()) && back.roads().size() == map.roads().size() && java.util.Arrays.equals(back.cells(), map.cells())
            && back.px() == map.px(), "and it comes to the client as it was sent");
      } finally {
         Routes.ONLY.remove(hamlet.id());
         Routes.forgetAll(level);
         if (m[0] != null) {
            m[0].discard();
         }

         level.getEntitiesOfClass(Donkey.class, new net.minecraft.world.phys.AABB(a).inflate(16.0)).forEach(Entity::discard);
         Realm.unfound(level, hamlet.id());
         Realm.unfound(level, town.id());
         release.run();
      }

      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 400)
   public void aCampsBanditsGatherAndDieAndTheRuinFallsQuietAndItsPeopleSaySo(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos a0 = far(helper, 80000, 0);
      Runnable bellChunks = hold(level, a0.getX() - 16, a0.getZ() - 16, a0.getX() + 16, a0.getZ() + 16);
      Runnable wilds = hold(level, a0.getX() + 72, a0.getZ() - 56, a0.getX() + 264, a0.getZ() + 56);
      int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, a0.getX(), a0.getZ());
      BlockPos bell = new BlockPos(a0.getX(), ground, a0.getZ());
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      // (the wilds a little higher than the flat world's grass, room below for the ruin's crypt)
      for (int x = 96; x <= 248; x++) {
         for (int z = -40; z <= 40; z++) {
            level.setBlock(bell.offset(x, 11, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
         }
      }
      // (one with a camp about it: two in five have)
      Realm.Settlement s = null;
      for (int i = 0; i < 40 && (s == null || !Wilds.wants(s).contains(Library.CAMP)); i++) {
         if (s != null) {
            Realm.unfound(level, s.id());
         }

         s = Realm.foundAs(level, bell, Realm.Kingdom.ALDERMERE);
      }

      Realm.rank(level, s.id(), "town");
      Realm.Settlement town = Realm.byId(level, s.id());
      int placed = Wilds.place(level, town);
      Wilds.Feature camp = Wilds.features(level).stream().filter(f -> f.settlement().equals(town.id()) && f.kind().equals(Library.CAMP)).findFirst().orElse(null);
      Wilds.Feature ruin = Wilds.features(level).stream().filter(f -> f.settlement().equals(town.id()) && f.kind().equals(Library.RUIN)).findFirst().orElse(null);
      Runnable done = () -> {
         Wilds.forgetAll(level);
         Realm.unfound(level, town.id());
         level.setBlock(bell, Blocks.AIR.defaultBlockState(), 3);
         bellChunks.run();
         wilds.run();
      };
      if (camp == null || ruin == null) {
         done.run();
         check(helper, false, "a camp and a ruin set down about the town (" + placed + "): " + camp + ", " + ruin);
      }

      double campOut = Math.sqrt(camp.centre().distSqr(bell));
      double ruinOut = Math.sqrt(ruin.centre().distSqr(bell));
      check(helper, Land.at(level, camp.centre()) == null && campOut > 112 && campOut < 190, "the camp out in the wild, beyond the town's land: " + campOut);
      check(helper, level.getBlockState(ruin.centre()).is(Blocks.SPAWNER) && ruinOut > 150, "the ruin further out, its spawner below: " + ruinOut);
      var guardians = level.getEntitiesOfClass(com.wildminds.guardian.RuinGuardian.class, new net.minecraft.world.phys.AABB(ruin.origin()).inflate(24.0));
      check(helper, guardians.size() == 1 && guardians.getFirst().isDormant(), "the ruin has its guardian, kneeling asleep before it: " + guardians.size());
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.CREATIVE, 0.5, 2.0, 0.5, "adventurer");
      p.setPos(camp.centre().getX() + 6.5, camp.centre().getY() + 1, camp.centre().getZ() + 0.5);
      Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
      v.snapTo(bell.getX() + 2.5, bell.getY(), bell.getZ() + 0.5, 0.0F, 0.0F);
      v.setPersistenceRequired();
      level.addFreshEntity(v);
      v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
      String before = Wilds.heard(level, v, "are there any bandits about");
      check(helper, before != null && before.contains("brigands camped") && before.contains("east"), "its people warn of the camp: " + before);
      String sights = Wilds.heard(level, v, "any ruins near here");
      check(helper, sights != null && sights.contains("ruined tower"), "and tell of the ruin: " + sights);
      int[] stage = new int[1];
      HerdTests.poll(helper, 1, 390, () -> {
         Wilds.Feature c = Wilds.features(level).stream().filter(f -> f.settlement().equals(town.id()) && f.kind().equals(Library.CAMP)).findFirst().orElseThrow();
         Wilds.Feature r = Wilds.features(level).stream().filter(f -> f.settlement().equals(town.id()) && f.kind().equals(Library.RUIN)).findFirst().orElseThrow();
         switch (stage[0]) {
            case 0 -> {
               if (c.guards().size() == 4) {
                  // the bandits gathered, a fourth near a town; slain
                  for (UUID id : c.guards()) {
                     Entity e = level.getEntity(id);
                     check(helper, e != null && e.isAlive(), "each bandit about the fire");
                     e.discard();
                  }

                  stage[0] = 1;
               }
            }
            case 1 -> {
               if (c.cleared()) {
                  level.setBlock(r.centre(), Blocks.AIR.defaultBlockState(), 3);
                  stage[0] = 2;
               }
            }
            default -> {
               if (r.cleared()) {
                  try {
                     String after = Wilds.heard(level, v, "are there any bandits about");
                     check(helper, after != null && after.contains("cleared it out"), "the camp, cleared, its people say so: " + after);
                     String quiet = Wilds.heard(level, v, "any ruins near here");
                     check(helper, quiet != null && quiet.contains("lies quiet"), "and the ruin lies quiet: " + quiet);
                     check(helper, Library.RUIN.equals(Wilds.CLEARED.get(town.id())), "the ruin the last cleared: " + Wilds.CLEARED.get(town.id()));
                  } finally {
                     v.discard();
                     done.run();
                  }

                  helper.succeed();
                  return true;
               }
            }
         }

         return false;
      });
      helper.runAfterDelay(395, () -> {
         Wilds.Feature c = Wilds.features(level).stream().filter(f -> f.kind().equals(Library.CAMP)).findFirst().orElse(null);
         String why = "timed out at stage " + stage[0] + ": camp " + c + (c == null ? "" : "; ticking " + level.isPositionEntityTicking(c.centre())
            + "; players " + level.players().stream().map(pl -> pl.getName().getString() + "@" + pl.blockPosition()).toList());
         v.discard();
         done.run();
         check(helper, false, why);
      });
   }
}
