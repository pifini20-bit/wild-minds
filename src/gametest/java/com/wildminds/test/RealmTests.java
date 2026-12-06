package com.wildminds.test;

import com.wildminds.job.Orders;
import com.wildminds.job.Products;
import com.wildminds.village.Crown;
import com.wildminds.village.Market;
import com.wildminds.village.Realm;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * Settlements and the crown: a bell is a settlement, named, of its land's kingdom (other bells of the same town are of
 * it, a far one is another), a hamlet, village, town or city by how many live there; a player coming into it is shown its
 * name; its villagers say where they live. A capital of
 * seven crowns its most respected (a master smith) Sovereign at its bell, with a Hand and a Commander; the Sovereign
 * knights a player who stands well with it (a tenth off their prices after), not one who does not; the Sovereign dead,
 * the Hand is crowned; a market day decreed opens the capital's market.
 */
public class RealmTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 100)
   public void aBellIsANamedSettlementOfItsKingdom(GameTestHelper helper) {
      Arena a = new Arena(helper, 368);
      ServerLevel level = helper.getLevel();
      BlockPos bell = helper.absolutePos(new BlockPos(0, a.y + 1, 0));
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      Realm.Settlement s = Realm.found(level, bell);
      check(helper, !s.name().isEmpty() && s.realm() != null, "named, of a kingdom: " + s);
      // its size, by how many live there: grown as soon as it reaches the next, shrunk only once two short of its own
      check(helper, Realm.rankFor(3, "").equals("hamlet") && Realm.rankFor(7, "hamlet").equals("village") && Realm.rankFor(16, "village").equals("town")
         && Realm.rankFor(31, "town").equals("city"), "a hamlet grows into a village, a town, a city");
      check(helper, Realm.rankFor(14, "town").equals("town") && Realm.rankFor(12, "town").equals("village"), "a town a few short is still a town; fewer, a village");
      check(helper, Realm.found(level, bell.offset(30, 0, 10)).id().equals(s.id()), "another bell of the same town is of it");
      check(helper, !Realm.found(level, bell.offset(400, 0, 0)).id().equals(s.id()), "a far one is another settlement");
      check(helper, s.id().equals(Realm.at(level, bell.offset(20, 0, -20)).id()), "about it, one is in it");
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 5.5, a.y + 1.0, 0.5, "traveller");
      Realm.forget(p);
      Realm.enter(level, p);
      // (the tests stand closer together than towns do: the settlement they are in may be another test's, near)
      Realm.Settlement here = Realm.at(level, p.blockPosition());
      check(helper, here != null && here.id().equals(Realm.in(p)), "coming into a settlement, they are shown it");
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, 2, 2, m -> true);
      v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
      String asked = Realm.heard(level, v, "what is this place");
      check(helper, asked != null && asked.contains(s.name()), "its villagers say where they live: " + asked);
      v.discard();
      a.done();
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 1800)
   public void aCapitalCrownsItsSovereignWhoKnightsAndIsSucceeded(GameTestHelper helper) {
      Arena a = new Arena(helper, 374);
      ServerLevel level = helper.getLevel();
      BlockPos bell = helper.absolutePos(new BlockPos(0, a.y + 1, 0));
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      Realm.Settlement town = Realm.found(level, bell);
      Crown.ONLY.add(town.id());
      Crown.reset(level, town.realm());
      // seven of the town: a master weaponsmith, a journeyman, and five others
      List<Villager> people = new ArrayList<>();
      for (int i = 0; i < 7; i++) {
         Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, -6 + 2 * i, 4, m -> true);
         var job = i == 0 ? VillagerProfession.WEAPONSMITH : i == 1 ? VillagerProfession.LIBRARIAN : VillagerProfession.FARMER;
         v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(job)).withLevel(i == 0 ? 5 : i == 1 ? 3 : 1));
         v.setVillagerXp(i == 0 ? 250 : i == 1 ? 80 : 1);
         v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
         people.add(v);
      }

      Villager master = people.get(0);
      Villager second = people.get(1);
      ServerPlayer friend = TestPlayers.inLevel(helper, GameType.SURVIVAL, 3.5, a.y + 1.0, 6.5, "friend");
      ServerPlayer stranger = TestPlayers.inLevel(helper, GameType.SURVIVAL, -3.5, a.y + 1.0, 6.5, "stranger");
      List<String> story = new ArrayList<>();
      helper.onEachTick(() -> {
         String office = Crown.office(level, master);
         if (!story.contains("crowned") && ("Sovereign of " + town.realm().said).equals(office)) {
            story.add("crowned");
            check(helper, Crown.isCapital(level, town), "its town the capital");
            check(helper, "Hand of the Sovereign".equals(Crown.office(level, second)), "the next most respected its Hand: " + Crown.office(level, second));
            check(helper, Crown.courtOf(level, town.realm()).commander().isPresent(), "and a Commander");
            check(helper, com.wildminds.villager.Status.job(master).getString().contains("Sovereign"), "its status tag says so: "
               + com.wildminds.villager.Status.job(master).getString());
            String who = Crown.heard(level, people.get(3), stranger, "who rules here");
            check(helper, who != null && who.contains(Names.of(master)), "asked who rules: " + who);
            // a knighthood: not for a stranger; for a friend of the crown
            String no = Crown.heard(level, master, stranger, "knight me");
            check(helper, no != null && !Crown.knighted(level, town.realm(), stranger), "a stranger is told to serve first: " + no);
            master.getGossips().add(friend.getUUID(), GossipType.MAJOR_POSITIVE, 25);
            var sword = Products.product(Products.of(master), "netherite_sword");
            int before = Orders.price(master, friend, sword, 1);
            String yes = Crown.heard(level, master, friend, "will you knight me");
            check(helper, yes != null && yes.contains("Rise, Ser") && Crown.knighted(level, town.realm(), friend), "a friend is knighted: " + yes);
            check(helper, Orders.price(master, friend, sword, 1) < before, "a knight pays less: " + Orders.price(master, friend, sword, 1) + " to "
               + before + " before");
            // the Sovereign dies; the Hand is crowned in its place
            master.kill(level);
         }

         if (story.contains("crowned") && ("Sovereign of " + town.realm().said).equals(Crown.office(level, second))) {
            check(helper, Crown.ruler(level, town.realm()).contains(Names.of(second)), "the Hand succeeds: " + Crown.ruler(level, town.realm()));
            // a market day by decree: the capital's market open
            Crown.decree(level, town.realm(), "market");
            long t = level.getOverworldClockTime() % 24000L;
            check(helper, t < 2000L || t >= 9000L || Market.open(level, town.bell()), "a market by decree, in market hours");
            Market.DECREED.remove(town.bell());
            Crown.forget(bell);
            Crown.reset(level, town.realm());
            Crown.ONLY.remove(town.id());
            for (Villager v : people) {
               v.discard();
            }

            a.done();
            helper.succeed();
         }
      });
      helper.runAfterDelay(1790, () -> check(helper, false, "timed out: " + story + "; court " + Crown.courtOf(level, town.realm()) + "; capital "
         + Crown.capital(level, town.realm())));
   }
}
