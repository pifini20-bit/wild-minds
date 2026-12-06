package com.wildminds.test;

import com.wildminds.village.Land;
import com.wildminds.village.Realm;
import com.wildminds.villager.ChatTalk;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;

/**
 * Territories: a settlement's land reaches further as it grows, and where two settlements' lands meet, each holds what
 * is nearer its bell; beyond, the wild. A player crossing out into the wild, and over a border into another kingdom, is
 * told so. Where a road leaves a settlement's land, it sets a border post (its kingdom's banner on a fence post). Its
 * people, seeing a player break its buildings, think the worse of them, and, again and again, hold them a vandal; but
 * not on a plot of their own. A player well enough thought of buys a plot of its land in chat, for emeralds.
 */
public class TerritoryTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 20)
   public void aSettlementsLandGrowsWithItAndEndsAtItsNeighbours(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      // (two settlements far out of the way of every other test: 150 blocks apart, of two kingdoms)
      BlockPos a = helper.absolutePos(new BlockPos(0, 200, 0)).offset(20000, 0, 0);
      BlockPos b = a.offset(150, 0, 0);
      Realm.Settlement one = Realm.foundAs(level, a, Realm.Kingdom.ALDERMERE);
      Realm.Settlement two = Realm.foundAs(level, b, Realm.Kingdom.THORNWALD);
      try {
         Realm.rank(level, one.id(), "hamlet");
         Realm.rank(level, two.id(), "hamlet");
         check(helper, Land.at(level, a.offset(40, 0, 0)) != null && Land.at(level, a.offset(40, 0, 0)).id().equals(one.id()), "a hamlet holds 40 blocks out");
         check(helper, Land.at(level, a.offset(75, 0, 0)) == null, "but not 75: the wild, between them");
         check(helper, Land.at(level, a.offset(0, 60, 0)) == null, "nor another level of the world, far above it");
         Realm.rank(level, one.id(), "town");
         Realm.rank(level, two.id(), "town");
         check(helper, Land.reach(Realm.byId(level, one.id())) == 7, "a town reaches seven chunks");
         check(helper, Land.at(level, a.offset(60, 0, 0)).id().equals(one.id()) && Land.at(level, a.offset(90, 0, 0)).id().equals(two.id()),
            "grown, they meet: each holds what is nearer its bell");
         check(helper, Land.at(level, a.offset(-100, 0, 0)).id().equals(one.id()) && Land.at(level, a.offset(-130, 0, 0)) == null,
            "a town holds 100 blocks out, not 130");
      } finally {
         Realm.unfound(level, one.id());
         Realm.unfound(level, two.id());
      }

      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 20)
   public void aPlayerCrossingIntoTheWildAndOverABorderIsTold(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos a = helper.absolutePos(new BlockPos(0, 200, 0)).offset(-20000, 0, 0);
      BlockPos b = a.offset(150, 0, 0);
      Realm.Settlement one = Realm.foundAs(level, a, Realm.Kingdom.ALDERMERE);
      Realm.Settlement two = Realm.foundAs(level, b, Realm.Kingdom.THORNWALD);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 201.0, 0.5, "wayfarer");
      try {
         Realm.rank(level, one.id(), "town");
         Realm.rank(level, two.id(), "town");
         Realm.forget(p);
         // (set there, not sent: no land so far off is made for it)
         net.minecraft.world.phys.Vec3 home = p.position();
         p.setPos(a.getX() + 10.5, a.getY(), a.getZ() + 0.5);
         Land.cross(level, p);
         // over the border, from Aldermere into Thornwald
         p.setPos(a.getX() + 120.5, a.getY(), a.getZ() + 0.5);
         Land.cross(level, p);
         String over = Land.TOLD.get(p.getUUID());
         // out into the wild
         p.setPos(b.getX() + 200.5, b.getY(), b.getZ() + 0.5);
         Land.cross(level, p);
         String out = Land.TOLD.get(p.getUUID());
         p.setPos(home);
         check(helper, over != null && over.contains("Thornwald"), "over the border: " + over);
         check(helper, out != null && out.contains(two.name()) && out.contains("the wild"), "out into the wild: " + out);
      } finally {
         Realm.unfound(level, one.id());
         Realm.unfound(level, two.id());
      }

      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 40)
   public void whereARoadLeavesTheLandABorderPostStands(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      Arena arena = new Arena(helper, 245);
      BlockPos bell = helper.absolutePos(new BlockPos(0, arena.y + 1, 0));
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      // a road from the bell, out 90 blocks east: grass, a path down its middle
      List<long[]> held = new ArrayList<>();
      for (int x = 0; x <= 90; x++) {
         BlockPos at = helper.absolutePos(new BlockPos(x, arena.y, 0));
         int cx = at.getX() >> 4;
         int cz = at.getZ() >> 4;
         if (held.stream().noneMatch(c -> c[0] == cx && c[1] == cz)) {
            for (int dz = -1; dz <= 1; dz++) {
               TestChunks.hold(level, cx, cz + dz);
               held.add(new long[] {cx, cz + dz});
            }
         }

         for (int z = -2; z <= 2; z++) {
            level.setBlock(at.offset(0, 0, z), (z == 0 ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK).defaultBlockState(), 2);
         }
      }

      // (no other settlement's land in the road's way: one left from another test, about here, forgotten)
      for (Realm.Settlement o : Realm.settlements(level)) {
         if (Math.abs(o.bell().getY() - bell.getY()) < 48 && Math.abs(o.bell().getX() - bell.getX()) < 200 && Math.abs(o.bell().getZ() - bell.getZ()) < 200) {
            Realm.unfound(level, o.id());
         }
      }

      Realm.Settlement s = Realm.found(level, bell);
      Realm.rank(level, s.id(), "hamlet");
      Land.POSTS_ONLY.add(s.id());
      int set = Land.posts(level, Realm.byId(level, s.id()));
      List<BlockPos> banners = new ArrayList<>();
      for (BlockPos p : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, arena.y + 1, -3)), helper.absolutePos(new BlockPos(90, arena.y + 3, 3)))) {
         if (level.getBlockState(p).is(net.minecraft.tags.BlockTags.BANNERS)) {
            banners.add(p.immutable());
         }
      }

      Land.POSTS_ONLY.remove(s.id());
      check(helper, set >= 1 && banners.size() == 1, "a border post where the road leaves the land: " + set + " set, banners " + banners);
      BlockPos post = banners.getFirst();
      check(helper, level.getBlockState(post.below()).is(net.minecraft.tags.BlockTags.FENCES), "on a fence post");
      check(helper, Land.at(level, post.west(3)) != null && Land.at(level, post.east(4)) == null, "at the edge of its land: "
         + helper.relativePos(post));
      // (a second survey sets no second post there)
      Land.POSTS_ONLY.add(s.id());
      check(helper, Land.posts(level, Realm.byId(level, s.id())) == 0, "and only one");
      Land.POSTS_ONLY.remove(s.id());
      for (int x = 0; x <= 90; x++) {
         for (int z = -3; z <= 3; z++) {
            for (int y = 0; y <= 3; y++) {
               level.setBlock(helper.absolutePos(new BlockPos(x, arena.y + y, z)), Blocks.AIR.defaultBlockState(), 2 | 16);
            }
         }
      }

      held.forEach(c -> TestChunks.release(level, (int)c[0], (int)c[1]));
      Realm.unfound(level, s.id());
      arena.done();
      helper.succeed();
   }

   /** A settlement about a bell, with a bed of its and a planked wall by it, and two of its people looking on; the bell's place. */
   static BlockPos village(GameTestHelper helper, Arena a, List<Villager> people) {
      ServerLevel level = helper.getLevel();
      BlockPos bell = helper.absolutePos(new BlockPos(0, a.y + 1, 0));
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      BlockPos head = helper.absolutePos(new BlockPos(3, a.y + 1, 3));
      level.setBlock(head, Blocks.BED.white().defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD), 3);
      level.setBlock(head.south(), Blocks.BED.white().defaultBlockState().setValue(BedBlock.PART, BedPart.FOOT), 3);
      for (int x = -3; x <= 3; x++) {
         level.setBlock(helper.absolutePos(new BlockPos(x, a.y + 1, -3)), Blocks.OAK_PLANKS.defaultBlockState(), 3);
      }

      for (int i = 0; i < 2; i++) {
         Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, -2 + 4 * i, 1, m -> true);
         v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
         people.add(v);
      }

      return bell;
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 60)
   public void breakingItsBuildingsTheVillageHoldsAPlayerAVandalButNotOnTheirOwnPlot(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      Arena a = new Arena(helper, 145);
      List<Villager> people = new ArrayList<>();
      BlockPos bell = village(helper, a, people);
      Realm.Settlement s = Realm.found(level, bell);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, a.y + 1.0, -1.5, "wrecker");
      helper.runAfterDelay(5, () -> {
         // on a plot of their own, nobody minds
         BlockPos mine = helper.absolutePos(new BlockPos(-3, a.y + 1, -3));
         long chunk = ChunkPos.pack(mine.getX() >> 4, mine.getZ() >> 4);
         Land.grant(level, s, chunk, p);
         p.gameMode.destroyBlock(mine);
         check(helper, people.stream().allMatch(v -> v.getPlayerReputation(p) == 0), "on their own plot, nobody minds: "
            + people.stream().map(v -> v.getPlayerReputation(p)).toList());
         Land.unplot(level, chunk);
         // the village's: thought the worse of; three times, a vandal
         for (int x = -2; x <= 0; x++) {
            p.gameMode.destroyBlock(helper.absolutePos(new BlockPos(x, a.y + 1, -3)));
            if (x == -2) {
               check(helper, people.stream().allMatch(v -> v.getPlayerReputation(p) < 0), "breaking its wall, they think the worse of them: "
                  + people.stream().map(v -> v.getPlayerReputation(p)).toList());
               check(helper, !Land.vandal(s, p), "once is not yet a vandal");
            }
         }

         check(helper, Land.vandal(s, p), "three times, a vandal");
         people.forEach(Villager::discard);
         Land.pardon(s);
         Realm.unfound(level, s.id());
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 200)
   public void aPlayerBuysAPlotOfTheVillagesLand(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      Arena a = new Arena(helper, 195);
      List<Villager> people = new ArrayList<>();
      BlockPos bell = village(helper, a, people);
      Realm.Settlement s = Realm.found(level, bell);
      Realm.rank(level, s.id(), "village");
      Villager seller = people.getFirst();
      // (a chunk of its land away from its houses, and near enough to call its seller by name)
      BlockPos spot = bell.offset(20, 0, 0);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, a.y + 1.0, 4.5, "settler");
      p.getInventory().add(new ItemStack(Items.EMERALD, 20));
      List<String> heard = ChatTests.answers(helper, seller, 190);
      helper.runAfterDelay(5, () -> {
         p.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
         ChatTalk.heard(p, Names.of(seller) + ", can I buy some land here?");
      });
      helper.runAfterDelay(70, () -> {
         int price = Land.price(level, Realm.byId(level, s.id()), p);
         check(helper, heard.stream().anyMatch(l -> l.contains(price + " emerald")), "a price named: " + heard + " (" + price + ")");
         ChatTalk.heard(p, Names.of(seller) + ", deal!");
      });
      helper.runAfterDelay(140, () -> {
         Land.Plot plot = Land.plot(level, p.blockPosition());
         check(helper, plot != null && plot.owner().equals(p.getUUID()), "the plot is theirs: " + plot + "; " + heard);
         int left = p.getInventory().clearOrCountMatchingItems(st -> st.is(Items.EMERALD), 0, p.inventoryMenu.getCraftSlots());
         check(helper, left == 20 - Land.price(level, Realm.byId(level, s.id()), p), "paid for: " + left + " emeralds left");
         // (not where the village lives: by its bell, in its chunk)
         p.teleportTo(bell.getX() + 0.5, bell.getY() + 1, bell.getZ() + 0.5);
         ChatTalk.heard(p, Names.of(seller) + ", can I buy some land here?");
      });
      helper.runAfterDelay(195, () -> {
         check(helper, heard.stream().anyMatch(l -> l.contains("where we live") || l.contains("Folk live here")), "not where they live: " + heard);
         people.forEach(Villager::discard);
         Land.unplot(level, ChunkPos.pack(spot.getX() >> 4, spot.getZ() >> 4));
         Realm.unfound(level, s.id());
         a.done();
         helper.succeed();
      });
   }
}
