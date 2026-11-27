package com.wildminds.test;

import com.wildminds.job.Practice;
import com.wildminds.job.Work;
import com.wildminds.job.Workshop;
import com.wildminds.job.Workstations;
import com.wildminds.villager.Life;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Blocks;

/**
 * Natural progress, of villagers: a novice baker gets better by baking (no trade with anyone), and rises to apprentice
 * the game's own way (it glows a moment), but not again the same day however much more it knows; a toolsmith with its
 * shelf full and no orders works a practice piece between jobs, and is the better for it (nothing added to its shelf).
 */
public class ProgressTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 3600)
   public void aVillagerGetsBetterByItsOwnWorkAndRisesTheGamesWay(GameTestHelper helper) {
      Arena a = new Arena(helper, 60);
      JobTests.set(helper, a, 0, -3, Workstations.BREAD_OVEN);
      Villager baker = JobTests.worker(helper, a, Workstations.BAKER, 0, -1);
      // (partway through its novice days: a novice learns its trade in a day or so of work)
      baker.setVillagerXp(8);
      JobTests.claim(helper, baker, helper.absolutePos(new BlockPos(0, a.y + 1, -3)));
      Work.of(baker).supplies().put("grain", 90);
      Work.of(baker).supplies().put("produce", 40);
      int offers = baker.getOffers().size();
      boolean[] seen = new boolean[3];
      long[] at = new long[1];
      helper.onEachTick(() -> {
         // learning by baking, with no trade at all
         seen[0] |= baker.getVillagerXp() > 8 && baker.getVillagerData().level() == 1;
         if (!seen[1] && baker.getVillagerData().level() == 2) {
            seen[1] = true;
            check(helper, seen[0], "it learned by its work first");
            check(helper, baker.hasEffect(MobEffects.REGENERATION), "risen the game's own way: it glows");
            check(helper, baker.getOffers().size() > offers, "with an apprentice's trades: " + baker.getOffers().size() + " to " + offers);
            check(helper, Life.of(baker).within(Life.ROSE, 400L, helper.getLevel().getGameTime()), "and remembers it");
            // as much as a journeyman knows, at once: but a level a day
            baker.setVillagerXp(70);
            at[0] = helper.getTick();
         }

         if (seen[1] && helper.getTick() - at[0] > 300) {
            check(helper, baker.getVillagerData().level() == 2, "not again the same day: level " + baker.getVillagerData().level());
            check(helper, Practice.said(baker).contains("ready to be a journeyman"), "it is ready for tomorrow: " + Practice.said(baker));
            baker.discard();
            a.done();
            helper.succeed();
         }
      });
      helper.runAfterDelay(3590, () -> check(helper, false, "timed out: xp " + baker.getVillagerXp() + ", level " + baker.getVillagerData().level()
         + ", " + Workshop.doing(baker) + ", stock " + Work.of(baker).stock() + ", " + Practice.said(baker)));
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 3600)
   public void betweenJobsAVillagerWorksAPracticePiece(GameTestHelper helper) {
      Arena a = new Arena(helper, 70);
      JobTests.set(helper, a, 0, -3, Blocks.SMITHING_TABLE);
      Villager smith = JobTests.worker(helper, a, VillagerProfession.TOOLSMITH, 0, -1);
      smith.setVillagerXp(2);
      JobTests.claim(helper, smith, helper.absolutePos(new BlockPos(0, a.y + 1, -3)));
      // its shelf full, no orders, nothing to make it from
      Work.of(smith).stock().put("stone_axe", 2);
      Work.of(smith).stock().put("stone_shovel", 2);
      Map<String, Integer> shelf = new HashMap<>(Work.of(smith).stock());
      boolean[] seen = new boolean[2];
      int[] xp = new int[1];
      helper.onEachTick(() -> {
         String doing = String.valueOf(Workshop.doing(smith));
         if (!seen[0] && doing.startsWith("Practising")) {
            seen[0] = true;
            xp[0] = smith.getVillagerXp();
         }

         if (seen[0] && !doing.startsWith("Practising")) {
            check(helper, smith.getVillagerXp() > xp[0] || smith.getVillagerData().level() > 1, "the better for it: xp " + smith.getVillagerXp() + " from "
               + xp[0]);
            check(helper, Work.of(smith).stock().equals(shelf), "nothing added to its shelf: " + Work.of(smith).stock());
            smith.discard();
            a.done();
            helper.succeed();
         }
      });
      helper.runAfterDelay(3590, () -> check(helper, false, "timed out: " + Workshop.doing(smith) + ", stock " + Work.of(smith).stock() + ", xp "
         + smith.getVillagerXp()));
   }
}
