package com.wildminds.test;

import com.wildminds.liveengine.FaunaMind;
import com.wildminds.village.Library;
import com.wildminds.village.Realm;
import com.wildminds.village.Routes;
import com.wildminds.village.Wilds;
import com.wildminds.world.Storyteller;
import com.wildminds.world.Telling;
import com.wildminds.world.WorldEvents;
import com.wildminds.world.WorldMinds;
import com.wildminds.worldengine.Behavior;
import com.wildminds.worldengine.Drive;
import com.wildminds.worldengine.Drives;
import com.wildminds.worldengine.Representation;
import com.wildminds.worldengine.Reservoirs;
import com.wildminds.worldengine.Temper;
import com.wildminds.worldengine.Trait;
import com.wildminds.worldengine.WorldMind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The World Engine (2.8): the world's temper is its seed's (and may be set); a pressure built high wins it, its event
 * runs its course, and then it rests; dangers spare newcomers and those having a hard time; and each of Wild Minds'
 * events, begun: a falling star leaves star-iron in a crater out in the wild, a herd passes by bound past its player and
 * those out of sight pass on, a settlement's crops come up, a camp's bandits march on its settlement and, dead, the camp
 * is cleared, a caravan sets out on the road; and what the world remembers is saved and comes back. Each test has a world
 * mind of its own (the world's own, in the tests, begins nothing), in an environment of their own, so they do not run
 * beside the realm's tests (whose camps and roads they would share).
 */
public class WorldTests {
   /** A temper of the middle way, without caprice (its bids do not waver). */
   static final float[] EVEN = {0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.0F};

   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   /** {@code step} each tick from {@code from} to {@code to}. */
   static void every(GameTestHelper helper, int from, int to, Runnable step) {
      for (int t = from; t <= to; t++) {
         helper.runAfterDelay(t, step::run);
      }
   }

   /** An event that does nothing, but says when it began and ended, and runs its course when told. */
   static final class Fake implements Behavior {
      int started;
      int stopped;
      boolean over;
      Representation about;

      @Override
      public boolean start(WorldMind mind, Drive drive) {
         this.started++;
         this.about = drive.subject();
         return true;
      }

      @Override
      public void tick(WorldMind mind, Drive drive) {
      }

      @Override
      public boolean over(WorldMind mind, Drive drive) {
         return this.over;
      }

      @Override
      public void stop(WorldMind mind, Drive drive) {
         this.stopped++;
      }
   }

   /** Ground raised over the flat test world (whose grass lies too near the bottom of the world for a star or a herd) in a disc. */
   static void raise(ServerLevel level, BlockPos centre, int radius, int top) {
      for (int x = -radius; x <= radius; x++) {
         for (int z = -radius; z <= radius; z++) {
            if (x * x + z * z > radius * radius) {
               continue;
            }

            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX() + x, centre.getZ() + z);
            for (int y = ground; y < top; y++) {
               level.setBlock(new BlockPos(centre.getX() + x, y, centre.getZ() + z), Blocks.DIRT.defaultBlockState(), 2);
            }

            level.setBlock(new BlockPos(centre.getX() + x, top, centre.getZ() + z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
         }
      }
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 20)
   public void theWorldsTemperIsItsSeedsAndMayBeSet(GameTestHelper helper) {
      float[] drawn = {-1, -1, -1, -1, -1, -1};
      Temper a = Temper.of(12345L, drawn);
      Temper b = Temper.of(12345L, drawn);
      check(helper, a.toString().equals(b.toString()), "the same seed, the same world: " + a + " / " + b);
      boolean differ = false;
      for (long seed = 1; seed <= 8 && !differ; seed++) {
         differ = !Temper.of(seed, drawn).toString().equals(a.toString());
      }

      check(helper, differ, "worlds differ");
      for (Trait t : Trait.values()) {
         check(helper, a.get(t) >= 0.0F && a.get(t) <= 1.0F, t + " from 0 to 1: " + a.get(t));
      }

      Temper gentle = Temper.of(12345L, new float[] {0.1F, 0.9F, -1, -1, -1, -1});
      check(helper, gentle.get(Trait.WRATH) == 0.1F && gentle.get(Trait.MERCY) == 0.9F && gentle.get(Trait.WHIMSY) == a.get(Trait.WHIMSY),
         "a side set is set, the rest drawn: " + gentle);
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 200)
   public void aPressureBuiltHighWinsTheWorldItsEventRunsItsCourseAndThenItRests(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 2.0, 0.5, "weather-watcher");
      Fake storm = new Fake();
      WorldMind mind = new WorldMind(level, EVEN, Drives.all(), Map.of(Drives.STORM, storm), () -> 1.0);
      mind.weatherFree = true;
      mind.reservoirs().set(Reservoirs.PRESSURE, 1.0F);
      mind.reservoirs().set(Reservoirs.STILLNESS, 0.8F);
      every(helper, 1, 190, mind::tick);
      helper.runAfterDelay(30, () -> {
         check(helper, mind.holds(Drives.STORM) && storm.started == 1, "the sky's pressure, built high, wins the world: " + mind.describe());
         check(helper, mind.reservoirs().level(Reservoirs.PRESSURE) < 0.01F, "and the storm spends it: " + mind.reservoirs());
         check(helper, mind.reservoirs().level(Reservoirs.STILLNESS) < 0.5F, "and the stillness is broken: " + mind.reservoirs());
         // (the pressure built again at once: the storm under way is not begun again)
         mind.reservoirs().set(Reservoirs.PRESSURE, 1.0F);
      });
      helper.runAfterDelay(70, () -> {
         check(helper, mind.holds(Drives.STORM) && storm.started == 1 && storm.stopped == 0, "an event runs its course: " + mind.describe());
         storm.over = true;
      });
      helper.runAfterDelay(100, () -> {
         check(helper, mind.holds(Drives.QUIET) && storm.stopped == 1, "its course run, it ends, and the world is quiet: " + mind.describe());
         int i = mind.arbiter().drives().indexOf(mind.drive(Drives.STORM));
         check(helper, mind.arbiter().resting(i, mind.now()), "the storm rests");
      });
      helper.runAfterDelay(180, () -> {
         check(helper, storm.started == 1 && mind.holds(Drives.QUIET), "and, though the pressure is high, does not come again: " + mind.describe());
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 160)
   public void dangerSparesNewcomersAndThoseHavingAHardTime(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      ServerPlayer struggler = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 2.0, 0.5, "struggler");
      ServerPlayer veteran = TestPlayers.inLevel(helper, GameType.SURVIVAL, 2.5, 2.0, 0.5, "veteran");
      Fake raid = new Fake();
      WorldMind mind = new WorldMind(level, EVEN, Drives.all(), Map.of(Drives.RAID, raid), () -> 1.0);
      Representation s = mind.look(struggler);
      Representation v = mind.look(veteran);
      BlockPos camp = struggler.blockPosition().offset(100, 0, 0);
      s.site(Drives.CAMP, camp);
      v.site(Drives.CAMP, camp);
      mind.reservoirs().set(Reservoirs.TENSION, 1.0F);
      every(helper, 1, 150, mind::tick);
      helper.runAfterDelay(45, () -> {
         check(helper, mind.bid(Drives.RAID) == 0.0F && raid.started == 0, "no raid on newcomers still in their grace: " + mind.describe());
         // long in the world: one having a hard time, one not yet
         mind.knowledge().restore(struggler.getUUID(), "struggler", 1.2F, 48000L, Long.MIN_VALUE / 2);
      });
      helper.runAfterDelay(90, () -> {
         check(helper, mind.bid(Drives.RAID) == 0.0F && raid.started == 0, "nor on one having a hard time: " + mind.describe());
         mind.knowledge().restore(veteran.getUUID(), "veteran", 0.0F, 48000L, Long.MIN_VALUE / 2);
      });
      helper.runAfterDelay(130, () -> {
         check(helper, raid.started == 1 && raid.about == v, "but on one faring well, long in the world: " + mind.describe());
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 420)
   public void aFallingStarLandsInTheWildAndLeavesStarIron(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos c = RealmLifeTests.far(helper, 120000, 0);
      Runnable release = RealmLifeTests.hold(level, c.getX() - 80, c.getZ() - 80, c.getX() + 80, c.getZ() + 80);
      int top = level.getMinY() + 9;
      raise(level, c, 78, top);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.CREATIVE, 0.5, 2.0, 0.5, "stargazer");
      p.snapTo(c.getX() + 0.5, top + 1, c.getZ() + 0.5);
      WorldMind mind = WorldMinds.fresh(level, EVEN);
      mind.permits = Drives.QUIET::equals;
      Representation r = mind.look(p);
      check(helper, mind.force(Drives.STAR, r), "a falling star begins: " + mind.describe());
      every(helper, 1, 410, mind::tick);
      HerdTests.poll(helper, 62, 400, () -> {
         WorldMind.Happening h = mind.history().stream().filter(x -> x.what().equals(Drives.STAR)).findFirst().orElse(null);
         if (h == null) {
            return false;
         }

         try {
            double out = Math.sqrt(h.at().distSqr(p.blockPosition()));
            check(helper, out >= 30.0 && out <= 80.0, "it lands some way off: " + out);
            check(helper, Realm.at(level, h.at()) == null, "out in the wild");
            int iron = 0;
            int lining = 0;
            for (BlockPos q : BlockPos.betweenClosed(h.at().offset(-4, -4, -4), h.at().offset(4, 4, 4))) {
               var state = level.getBlockState(q);
               iron += state.is(Blocks.RAW_IRON_BLOCK) ? 1 : 0;
               lining += state.is(Blocks.BLACKSTONE) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.OBSIDIAN) ? 1 : 0;
            }

            Telling t = WorldMinds.told(mind, Drives.STAR);
            check(helper, iron >= 1 && iron <= 2, "star-iron at its heart: " + iron + " (" + t + ")");
            check(helper, h.name().equals(t.name()) && !h.name().isEmpty(), "it has a name of its own: " + h.name());
            check(helper, lining >= 12, "in a crater lined with blackstone and magma: " + lining);
            String news = WorldMinds.news(mind, h.at().offset(20, 0, 0));
            check(helper, news != null && news.contains("falling star") && news.contains("west"), "and those near tell of it: " + news);
         } finally {
            mind.reset();
            release.run();
         }

         helper.succeed();
         return true;
      });
      helper.runAfterDelay(405, () -> check(helper, false, "the star lands: " + mind.describe()));
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 420)
   public void aHerdPassesByBoundPastItsPlayerAndThoseOutOfSightPassOn(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos c = RealmLifeTests.far(helper, 140000, 0);
      Runnable release = RealmLifeTests.hold(level, c.getX() - 96, c.getZ() - 96, c.getX() + 96, c.getZ() + 96);
      int top = level.getMinY() + 6;
      raise(level, c, 94, top);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.CREATIVE, 0.5, 2.0, 0.5, "herd-watcher");
      p.snapTo(c.getX() + 0.5, top + 1, c.getZ() + 0.5);
      WorldMind mind = WorldMinds.fresh(level, EVEN);
      mind.permits = Drives.QUIET::equals;
      Representation r = mind.look(p);
      check(helper, mind.force(Drives.MIGRATION, r), "a migration begins: " + mind.describe());
      List<Mob> herd = level.getEntitiesOfClass(Mob.class, new AABB(c).inflate(70.0, 16.0, 70.0), h -> h.entityTags().contains(WorldEvents.MIGRANT));
      Telling told = WorldMinds.told(mind, Drives.MIGRATION);
      check(helper, herd.size() == told.whole("size") && herd.stream().allMatch(h -> BuiltInRegistries.ENTITY_TYPE.getKey(h.getType()).toString().equals(told.kind())),
         "a herd of the plains' (" + told + "), as many as it was drawn: " + herd.size());
      check(helper, List.of("minecraft:horse", "minecraft:donkey", "minecraft:sheep").contains(told.kind()), "of what the plains have: " + told.kind());
      double startOut = herd.stream().mapToDouble(h -> h.distanceTo(p)).average().orElse(0.0);
      check(helper, startOut > 36.0, "it comes into sight some way off: " + startOut);
      every(helper, 1, 410, mind::tick);
      Vec3[] bound = new Vec3[1];
      double[] from = new double[1];
      helper.runAfterDelay(2, () -> {
         bound[0] = FaunaMind.of(herd.getFirst()) == null ? null : FaunaMind.of(herd.getFirst()).bound();
         check(helper, bound[0] != null && herd.stream().allMatch(h -> FaunaMind.of(h) != null && bound[0].equals(FaunaMind.of(h).bound())),
            "each with a mind of its own (the Live Engine's), the herd bound somewhere");
         from[0] = herd.stream().mapToDouble(h -> h.position().distanceTo(bound[0])).average().orElse(0.0);
      });
      HerdTests.poll(helper, 40, 380, () -> {
         double now = herd.stream().filter(Entity::isAlive).mapToDouble(h -> h.position().distanceTo(bound[0])).average().orElse(from[0]);
         if (now > from[0] - 12.0) {
            return false;
         }

         try {
            // its end: those out of everyone's sight have passed on, those in sight stay, animals like any other
            Mob near = herd.getFirst();
            near.snapTo(p.getX() + 3, p.getY(), p.getZ());
            mind.reset();
            check(helper, near.isAlive() && !near.entityTags().contains(WorldEvents.MIGRANT) && FaunaMind.of(near).bound() == null,
               "one in sight stays, no longer bound");
            List<Mob> far = herd.stream().filter(h -> h != near && h.distanceTo(p) >= 40.0).toList();
            check(helper, far.stream().noneMatch(Entity::isAlive), "those out of sight passed on: " + far.size());
         } finally {
            herd.forEach(Entity::discard);
            release.run();
         }

         helper.succeed();
         return true;
      });
      helper.runAfterDelay(400, () -> {
         String where = herd.stream().mapToDouble(h -> h.position().distanceTo(bound[0])).average().orElse(0.0) + " from " + from[0] + " "
            + herd.stream().map(h -> h.blockPosition().toShortString() + " " + (FaunaMind.of(h) == null ? "-" : FaunaMind.of(h).holderId() + " nav to "
            + h.getNavigation().getTargetPos().toShortString())).toList() + " bound " + bound[0];
         mind.reset();
         herd.forEach(Entity::discard);
         release.run();
         check(helper, false, "the herd heads where it is bound: " + where);
      });
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 220)
   public void aHarvestComesUpInTheSettlement(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos c = RealmLifeTests.far(helper, 160000, 0);
      Runnable release = RealmLifeTests.hold(level, c.getX() - 48, c.getZ() - 48, c.getX() + 48, c.getZ() + 48);
      int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
      BlockPos bell = new BlockPos(c.getX(), ground, c.getZ());
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      Realm.Settlement s = Realm.foundAs(level, bell, Realm.Kingdom.ALDERMERE);
      List<BlockPos> wheat = new ArrayList<>();
      for (int x = 6; x <= 8; x++) {
         for (int z = -1; z <= 1; z++) {
            BlockPos soil = bell.offset(x, -1, z);
            level.setBlock(soil, Blocks.FARMLAND.defaultBlockState(), 3);
            level.setBlock(soil.above(), Blocks.WHEAT.defaultBlockState(), 3);
            wheat.add(soil.above());
         }
      }

      ServerPlayer p = TestPlayers.inLevel(helper, GameType.CREATIVE, 0.5, 2.0, 0.5, "farmhand");
      p.snapTo(bell.getX() + 3.5, bell.getY(), bell.getZ() + 0.5);
      WorldMind mind = WorldMinds.fresh(level, EVEN);
      mind.permits = Drives.QUIET::equals;
      Representation r = mind.look(p);
      r.site(Drives.BELL, bell);
      r.where(s.id(), s.name(), true, true, "");
      check(helper, mind.force(Drives.HARVEST, r), "a harvest begins: " + mind.describe());
      every(helper, 1, 210, mind::tick);
      HerdTests.poll(helper, 5, 200, () -> {
         boolean grown = wheat.stream().allMatch(w -> level.getBlockState(w).getBlock() instanceof CropBlock crop && crop.isMaxAge(level.getBlockState(w)));
         if (!grown) {
            return false;
         }

         try {
            check(helper, mind.history().stream().anyMatch(h -> h.what().equals(Drives.HARVEST) && h.said().contains(s.name())),
               "it is remembered: " + mind.history());
         } finally {
            mind.reset();
            wheat.forEach(w -> {
               level.setBlock(w, Blocks.AIR.defaultBlockState(), 3);
               level.setBlock(w.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
            });
            level.setBlock(bell, Blocks.AIR.defaultBlockState(), 3);
            Realm.unfound(level, s.id());
            release.run();
         }

         helper.succeed();
         return true;
      });
      helper.runAfterDelay(205, () -> check(helper, false, "the wheat comes up: " + wheat.stream().map(w -> level.getBlockState(w).toString()).toList()));
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 700)
   public void aCampsBanditsMarchOnItsSettlementAndDeadTheCampIsCleared(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos a0 = RealmLifeTests.far(helper, 180000, 0);
      Runnable held = RealmLifeTests.hold(level, a0.getX() - 16, a0.getZ() - 56, a0.getX() + 264, a0.getZ() + 56);
      int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, a0.getX(), a0.getZ());
      BlockPos bell = new BlockPos(a0.getX(), ground, a0.getZ());
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      for (int x = 96; x <= 248; x++) {
         for (int z = -40; z <= 40; z++) {
            level.setBlock(bell.offset(x, 11, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
         }
      }

      // (a ramp down from the wilds, for the bandits to come by)
      for (int x = 80; x < 96; x++) {
         int h = (x - 80) * 11 / 16;
         for (int y = 0; y <= h; y++) {
            for (int z = -3; z <= 3; z++) {
               level.setBlock(bell.offset(x, y, z), Blocks.DIRT.defaultBlockState(), 2);
            }
         }
      }

      Realm.Settlement found = null;
      for (int i = 0; i < 40 && (found == null || !Wilds.wants(found).contains(Library.CAMP)); i++) {
         if (found != null) {
            Realm.unfound(level, found.id());
         }

         found = Realm.foundAs(level, bell, Realm.Kingdom.ALDERMERE);
      }

      Realm.rank(level, found.id(), "town");
      Realm.Settlement town = Realm.byId(level, found.id());
      Wilds.place(level, town);
      Wilds.Feature camp = Wilds.camp(level, town);
      Runnable done = () -> {
         Wilds.forgetAll(level);
         Realm.unfound(level, town.id());
         level.setBlock(bell, Blocks.AIR.defaultBlockState(), 3);
         held.run();
      };
      if (camp == null) {
         done.run();
         check(helper, false, "a camp set down about the town");
      }

      ServerPlayer p = TestPlayers.inLevel(helper, GameType.CREATIVE, 0.5, 2.0, 0.5, "townsman");
      p.snapTo(bell.getX() + 4.5, bell.getY(), bell.getZ() + 0.5);
      WorldMind mind = WorldMinds.fresh(level, EVEN);
      mind.permits = Drives.QUIET::equals;
      Representation r = mind.look(p);
      check(helper, camp.centre().equals(r.site(Drives.CAMP)), "the world sees the camp near them: " + r);
      check(helper, mind.force(Drives.RAID, r), "a raid begins: " + mind.describe());
      List<UUID> band = Wilds.camp(level, town).guards();
      Telling told = WorldMinds.told(mind, Drives.RAID);
      check(helper, band.size() == Math.max(4, told.whole("band")), "the camp's bandits gathered, four near a town, more come if more are to march ("
         + told + "): " + band.size());
      check(helper, !told.flag("chief") || band.stream().map(level::getEntity).anyMatch(e -> e != null && e.getCustomName() != null
         && e.getCustomName().getString().equals(told.name())), "a chief at their head, by name, if it was drawn so: " + told.name());
      double from = band.stream().mapToDouble(id -> level.getEntity(id).position().distanceTo(Vec3.atCenterOf(bell))).min().orElse(0.0);
      every(helper, 1, 690, mind::tick);
      int[] stage = new int[1];
      HerdTests.poll(helper, 20, 680, () -> {
         switch (stage[0]) {
            case 0 -> {
               double now = band.stream().map(level::getEntity).filter(e -> e != null && e.isAlive())
                  .mapToDouble(e -> e.position().distanceTo(Vec3.atCenterOf(bell))).min().orElse(from);
               if (now < from - 20.0) {
                  check(helper, band.stream().map(level::getEntity).allMatch(e -> e instanceof AbstractIllager), "bandits, on the march: " + now + " from " + from);
                  // slain
                  band.forEach(id -> level.getEntity(id).discard());
                  stage[0] = 1;
               }
            }
            default -> {
               if (Wilds.camp(level, town) == null && !mind.holds(Drives.RAID)) {
                  try {
                     check(helper, mind.history().stream().anyMatch(h -> h.what().equals(Drives.RAID) && h.said().contains(town.name())),
                        "it is remembered: " + mind.history());
                     String news = WorldMinds.news(mind, bell);
                     check(helper, news != null && news.contains("saw them off"), "and the town tells of it: " + news);
                  } finally {
                     mind.reset();
                     done.run();
                  }

                  helper.succeed();
                  return true;
               }
            }
         }

         return false;
      });
      helper.runAfterDelay(685, () -> {
         String where = band.stream().map(level::getEntity).map(e -> e == null ? "gone" : e.blockPosition().toShortString()).toList().toString();
         mind.reset();
         done.run();
         check(helper, false, "the bandits march on the town (stage " + stage[0] + ", from " + from + "): " + where);
      });
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 60)
   public void theWorldSetsACaravanOutOnTheRoad(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos a0 = RealmLifeTests.far(helper, 200000, 0);
      Runnable release = RealmLifeTests.hold(level, a0.getX() - 32, a0.getZ() - 32, a0.getX() + 96 + 32, a0.getZ() + 32);
      int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, a0.getX(), a0.getZ());
      BlockPos a = new BlockPos(a0.getX(), ground, a0.getZ());
      BlockPos b = a.offset(96, 0, 0);
      level.setBlock(a, Blocks.BELL.defaultBlockState(), 3);
      level.setBlock(b, Blocks.BELL.defaultBlockState(), 3);
      Realm.Settlement hamlet = Realm.foundAs(level, a, Realm.Kingdom.ALDERMERE);
      Realm.Settlement town = Realm.foundAs(level, b, Realm.Kingdom.ALDERMERE);
      Realm.rank(level, hamlet.id(), "hamlet");
      Realm.rank(level, town.id(), "town");
      try {
         check(helper, WorldMinds.caravansInCharge(), "the world sets the caravans out (the roads do not, by the clock)");
         Routes.ONLY.add(hamlet.id());
         Routes.plan(level);
         for (int i = 0; i < 6; i++) {
            Routes.lay(level);
         }

         ServerPlayer p = TestPlayers.inLevel(helper, GameType.CREATIVE, 0.5, 2.0, 0.5, "traveller");
         p.snapTo(a.getX() + 48.5, a.getY() + 1, a.getZ() + 6.5);
         WorldMind mind = WorldMinds.fresh(level, EVEN);
         mind.permits = Drives.QUIET::equals;
         Representation r = mind.look(p);
         check(helper, r.site(Drives.ROAD) != null, "the world sees the road near them: " + r);
         check(helper, mind.force(Drives.CARAVAN, r), "a caravan begins: " + mind.describe());
         UUID merchant = Routes.caravan(hamlet.id());
         check(helper, merchant != null && level.getEntity(merchant) instanceof WanderingTrader, "a caravan is out on the hamlet's road");
         mind.tick();
         check(helper, mind.history().stream().anyMatch(h -> h.what().equals(Drives.CARAVAN)), "it is remembered: " + mind.history());
      } finally {
         Routes.ONLY.remove(hamlet.id());
         Routes.forgetAll(level);
         level.getEntitiesOfClass(Mob.class, new AABB(a).inflate(128.0, 32.0, 64.0), m -> m instanceof WanderingTrader
            || m instanceof net.minecraft.world.entity.animal.equine.Donkey).forEach(Entity::discard);
         Realm.unfound(level, hamlet.id());
         Realm.unfound(level, town.id());
         level.setBlock(a, Blocks.AIR.defaultBlockState(), 3);
         level.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
         release.run();
      }

      helper.succeed();
   }

   /** Its lines for every moment, with what is filled as they are said, and none of their {placeholders} left over. */
   static String said(Telling t) {
      StringBuilder out = new StringBuilder();
      for (String moment : Storyteller.MOMENTS.get(t.event)) {
         String line = t.line(moment, "dir", "east", "from", "north", "to", "Brookdale", "where", "about 40 blocks to the west");
         if (line.isEmpty() || line.contains("{")) {
            return null;
         }

         out.append(line).append(' ');
      }

      return out.toString();
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 20)
   public void theWorldsEventsAreDrawnEachTheirOwnWithinTheirBoundsAndByItsTemper(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.CREATIVE, 0.5, 2.0, 0.5, "chronicler");
      WorldMind even = WorldMinds.fresh(level, EVEN);
      Representation r = even.look(p);
      for (String event : Drives.EVENTS) {
         java.util.Set<String> names = new java.util.HashSet<>();
         java.util.Set<String> tellings = new java.util.HashSet<>();
         for (int i = 0; i < 40; i++) {
            BlockPos at = p.blockPosition().offset(i * 37, 0, -i * 11);
            Telling t = Storyteller.draw(even, event, r, at);
            check(helper, t.toString().equals(Storyteller.draw(even, event, r, at).toString()), "the same world, time and place, the same telling: " + t);
            for (Map.Entry<String, double[]> b : Storyteller.BOUNDS.get(event).entrySet()) {
               double v = t.num(b.getKey());
               check(helper, v >= b.getValue()[0] && v <= b.getValue()[1], event + "'s " + b.getKey() + " within its bounds: " + v);
            }

            String said = said(t);
            check(helper, said != null, event + " has a line for each of its moments, all filled: " + t);
            names.add(t.name() + "|" + t.kind());
            tellings.add(said);
         }

         check(helper, tellings.size() >= 3, event + " is told more ways than one: " + tellings);
         check(helper, event.equals(Drives.CARAVAN) || names.size() >= 8, event + " is given names of its own: " + names);
      }

      // the world's temper leans on how its events go: a wrathful world's storms are longer and thunder more, its bandits more
      WorldMind wrathful = WorldMinds.fresh(level, new float[] {1.0F, 0.5F, 0.5F, 0.5F, 0.5F, 0.0F});
      WorldMind gentle = WorldMinds.fresh(level, new float[] {0.0F, 0.5F, 0.5F, 0.5F, 0.5F, 0.0F});
      double[] sums = new double[6];
      for (int i = 0; i < 40; i++) {
         BlockPos at = p.blockPosition().offset(i * 53, 0, i * 7);
         Telling w = Storyteller.draw(wrathful, Drives.STORM, r, at);
         Telling g = Storyteller.draw(gentle, Drives.STORM, r, at);
         sums[0] += w.num("minutes");
         sums[1] += g.num("minutes");
         sums[2] += w.num("thunder");
         sums[3] += g.num("thunder");
         sums[4] += Storyteller.draw(wrathful, Drives.RAID, r, at).num("band");
         sums[5] += Storyteller.draw(gentle, Drives.RAID, r, at).num("band");
      }

      check(helper, sums[0] > sums[1] + 40 && sums[2] > sums[3] + 10 && sums[4] > sums[5] + 20, "a wrathful world's storms last longer and thunder more, "
         + "and more bandits march: " + java.util.Arrays.toString(sums));
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:world", maxTicks = 20)
   public void whatTheWorldRemembersIsSavedAndComesBack(GameTestHelper helper) {
      UUID id = UUID.randomUUID();
      WorldMinds.Saved saved = new WorldMinds.Saved(Map.of(Reservoirs.TENSION, 0.75F, Reservoirs.WONDER, 0.25F),
         List.of(new WorldMinds.Known(id, "wanderer", 0.5F, 36000L, 1200L)),
         List.of(new WorldMinds.Past(Drives.STAR, "wanderer", new BlockPos(10, 70, -20), 1000L, "A falling star came down.", "the Ember of Haybury")));
      var tag = WorldMinds.Saved.CODEC.encodeStart(NbtOps.INSTANCE, saved).getOrThrow();
      WorldMinds.Saved back = WorldMinds.Saved.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
      check(helper, back.equals(saved), "it comes back as it was: " + back);
      helper.succeed();
   }
}
