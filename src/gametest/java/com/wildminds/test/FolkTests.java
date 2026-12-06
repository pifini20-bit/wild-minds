package com.wildminds.test;

import com.wildminds.fauna.FaunaMind;
import com.wildminds.folk.Folk;
import com.wildminds.folk.WildFolk;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;

/**
 * The Wild Folk have Wild Minds' ways; the game's own villagers are left as the game has them: no mind, none of a
 * person's behaviours in their brain, and their babies are the game's villagers. The Wild Folk's babies are Wild Folk.
 */
public class FolkTests {
   @GameTest(environment = "wildminds-test:day", maxTicks = 60)
   public void theGamesVillagersAreLeftAlone(GameTestHelper helper) {
      Arena a = new Arena(helper, 400);
      Villager plain = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      Villager folk = a.put(Folk.WILD_FOLK, 3, 0, m -> true);
      helper.runAfterDelay(40, () -> {
         HerdTests.check(helper, !(plain instanceof WildFolk) && FaunaMind.of(plain) == null, "a villager has no mind of Wild Minds'");
         HerdTests.check(helper, FaunaMind.of(folk) != null, "the Wild Folk have minds of their own");
         var baby = folk.getBreedOffspring(helper.getLevel(), folk);
         HerdTests.check(helper, baby instanceof WildFolk, "the Wild Folk's children are Wild Folk");
         HerdTests.check(helper, !(plain.getBreedOffspring(helper.getLevel(), plain) instanceof WildFolk), "a villager's are villagers");
         plain.discard();
         folk.discard();
         a.done();
         helper.succeed();
      });
   }

   /** With every one of the folk wearing a real player's skin, they take a name from the list; one given a skin by hand keeps it, and one cleared is not given another. */
   @GameTest(environment = "wildminds-test:day", maxTicks = 80)
   public void folkWearPlayersSkinsByName(GameTestHelper helper) {
      double chance = com.wildminds.Config.get.folk.playerSkinChance;
      java.util.List<String> names = com.wildminds.Config.get.folk.skinNames;
      com.wildminds.Config.get.folk.playerSkinChance = 1.0;
      com.wildminds.Config.get.folk.skinNames = new java.util.ArrayList<>(java.util.List.of("Notch", "jeb_"));
      Arena a = new Arena(helper, 400);
      WildFolk auto = (WildFolk)a.put(Folk.WILD_FOLK, 0, 0, m -> true);
      WildFolk given = (WildFolk)a.put(Folk.WILD_FOLK, 3, 0, m -> true);
      WildFolk cleared = (WildFolk)a.put(Folk.WILD_FOLK, 6, 0, m -> true);
      given.setSkinName("Dinnerbone");
      cleared.setSkinName("");
      helper.runAfterDelay(40, () -> {
         try {
            String name = auto.skinProfile().name().orElse("");
            HerdTests.check(helper, name.equals("Notch") || name.equals("jeb_"), "one of the folk is given a skin from the list, got '" + name + "'");
            HerdTests.check(helper, given.skinProfile().name().orElse("").equals("Dinnerbone"), "a skin given by hand is kept");
            HerdTests.check(helper, cleared.skinProfile().name().isEmpty(), "a skin taken off is not replaced");
            HerdTests.check(helper, !auto.getName().getString().contains("Notch"), "the player's name is not the folk's name");
         } finally {
            com.wildminds.Config.get.folk.playerSkinChance = chance;
            com.wildminds.Config.get.folk.skinNames = names;
            auto.discard();
            given.discard();
            cleared.discard();
            a.done();
         }

         helper.succeed();
      });
   }

   /** The Queen of the Night opens: its light is on, whoever stood by is rewarded and a folk who saw it speaks well of them; its wild patches are in the world's data. */
   @GameTest(environment = "wildminds-test:day", maxTicks = 100)
   public void theQueenOfTheNightRewardsWhoSeeItOpen(GameTestHelper helper) {
      Arena a = new Arena(helper, 12);
      var level = helper.getLevel();
      var at = a.at(0, 0);
      net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(at.x, at.y, at.z);
      helper.runAfterDelay(5, () -> {
         // (the arena's chunk is loaded by now)
         level.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 3);
         level.setBlock(pos, com.wildminds.folk.Blooms.QUEEN.defaultBlockState(), 3);
         HerdTests.check(helper, level.getBlockState(pos).is(com.wildminds.folk.Blooms.QUEEN), "the flower stands on grass, got " + level.getBlockState(pos));
         var player = TestPlayers.inLevel(helper, net.minecraft.world.level.GameType.SURVIVAL, 2.5, 13.0, 0.5, "watcher");
         Villager folk = a.put(Folk.WILD_FOLK, 3, 3, m -> true);
         int emeralds = player.getInventory().countItem(net.minecraft.world.item.Items.EMERALD);
         HerdTests.check(helper, level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.PLACED_FEATURE)
            .get(com.wildminds.folk.Blooms.PATCH).isPresent(), "the wild patches are in the world's data");
         com.wildminds.folk.Blooms.bloom(level, pos, level.getBlockState(pos));
         helper.runAfterDelay(10, () -> {
            HerdTests.check(helper, level.getBlockState(pos).getValue(com.wildminds.folk.Blooms.BLOOM), "the flower is open");
            HerdTests.check(helper, level.getBlockState(pos).getLightEmission() > 0, "it gives light open");
            HerdTests.check(helper, player.getInventory().countItem(net.minecraft.world.item.Items.AMETHYST_SHARD) > 0, "whoever saw it has shards");
            HerdTests.check(helper, player.getInventory().countItem(net.minecraft.world.item.Items.EMERALD) > emeralds, "and emeralds");
            HerdTests.check(helper, player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "and sight of the dark");
            HerdTests.check(helper, folk.getPlayerReputation(player) > 0, "the folk who saw it think the better of them");
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            folk.discard();
            player.discard();
            a.done();
            helper.succeed();
         });
      });
   }

   /** A musician taught a place's tune: each asking gives the next tune, the last is none, and it is kept; away from any landmark it teaches nothing. */
   @GameTest(environment = "wildminds-test:day", maxTicks = 100)
   public void aMusicianTeachesAPlaceItsMusic(GameTestHelper helper) {
      Arena a = new Arena(helper, 14);
      var level = helper.getLevel();
      var at = a.at(0, 0);
      net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(at.x, at.y, at.z);
      helper.runAfterDelay(5, () -> {
         var player = TestPlayers.inLevel(helper, net.minecraft.world.level.GameType.SURVIVAL, 2.5, 15.0, 0.5, "student");
         WildFolk musician = (WildFolk)a.put(Folk.WILD_FOLK, 3, 3, m -> true);
         musician.setVillagerData(musician.getVillagerData().withProfession(level.registryAccess(), com.wildminds.job.Workstations.MUSICIAN));
         var teach = (java.util.function.Consumer<Integer>)n -> {
            for (int i = 0; i < n; i++) {
               com.wildminds.folk.Performances.teach(player, musician);
            }
         };
         teach.accept(1);
         HerdTests.check(helper, com.wildminds.folk.Landmarks.at(level, pos) == null, "with no landmark by, nothing is taught");
         com.wildminds.folk.Landmarks.put(level, new com.wildminds.folk.Landmarks.Landmark(pos, "Cafe Coco", com.wildminds.folk.Landmarks.Kind.CAFE));
         teach.accept(1);
         HerdTests.check(helper, com.wildminds.folk.Landmarks.at(level, pos).music().equals("cozy"), "the first lesson is the cozy tune");
         teach.accept(6);
         HerdTests.check(helper, com.wildminds.folk.Landmarks.at(level, pos).music().equals("off"), "after the six, none");
         teach.accept(1);
         HerdTests.check(helper, com.wildminds.folk.Landmarks.at(level, pos).music().isEmpty(), "and round to the usual again");
         helper.runAfterDelay(5, () -> {
            musician.discard();
            player.discard();
            a.done();
            helper.succeed();
         });
      });
   }

   /** A champion's mask goes round its three ways, and only a champion has one. */
   @GameTest(environment = "wildminds-test:day", maxTicks = 100)
   public void aChampionsMaskGoesRoundItsThreeWays(GameTestHelper helper) {
      Arena a = new Arena(helper, 16);
      var level = helper.getLevel();
      helper.runAfterDelay(5, () -> {
         var player = TestPlayers.inLevel(helper, net.minecraft.world.level.GameType.SURVIVAL, 2.5, 17.0, 0.5, "friend");
         WildFolk champion = (WildFolk)a.put(Folk.WILD_FOLK, 3, 3, m -> true);
         WildFolk baker = (WildFolk)a.put(Folk.WILD_FOLK, 5, 3, m -> true);
         champion.setVillagerData(champion.getVillagerData().withProfession(level.registryAccess(), com.wildminds.job.Workstations.CHAMPION));
         baker.setVillagerData(baker.getVillagerData().withProfession(level.registryAccess(), com.wildminds.job.Workstations.BAKER));
         HerdTests.check(helper, champion.maskMode() == 0, "a champion's mask is on when it fights");
         com.wildminds.folk.Champions.toggleMask(player, champion);
         HerdTests.check(helper, champion.maskMode() == 1, "then always on");
         com.wildminds.folk.Champions.toggleMask(player, champion);
         HerdTests.check(helper, champion.maskMode() == 2, "then never");
         com.wildminds.folk.Champions.toggleMask(player, champion);
         HerdTests.check(helper, champion.maskMode() == 0, "and round again");
         com.wildminds.folk.Champions.toggleMask(player, baker);
         HerdTests.check(helper, baker.maskMode() == 0, "a baker has no mask to change");
         HerdTests.check(helper, com.wildminds.folk.FolkMenu.of(player, champion).mask() == 0 && com.wildminds.folk.FolkMenu.of(player, baker).mask() == -1,
            "the menu offers the mask to a champion alone");
         champion.discard();
         baker.discard();
         player.discard();
         a.done();
         helper.succeed();
      });
   }
}
