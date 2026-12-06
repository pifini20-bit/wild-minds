package com.wildminds.test;

import com.wildminds.Config;
import com.wildminds.animal.AnimalMinds;
import com.wildminds.fauna.FaunaMind;
import com.wildminds.fauna.Trait;
import com.wildminds.mixin.MobAccessor;
import com.wildminds.villager.Conversations;
import com.wildminds.villager.People;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.GameType;

/**
 * The settings (Wild Minds' config): neighbours stop to talk (made chatty for the test); in "vanilla" mode villagers are
 * as the game made them; with animals off the game has them (its panic back); with no stampede fear does not spread.
 * Each environment is a batch of its own, so the settings changed here touch no other test.
 */
public class SettingsTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   @GameTest(environment = "wildminds-test:chatty", maxTicks = 500)
   public void neighboursStopToTalk(GameTestHelper helper) {
      Config.get.villagers.chattiness = 200.0;
      Arena a = new Arena(helper, 30);
      Villager one = a.put(com.wildminds.folk.Folk.WILD_FOLK, -3, 0, m -> true);
      Villager two = a.put(com.wildminds.folk.Folk.WILD_FOLK, 3, 0, m -> true);
      int[] together = new int[1];
      HerdTests.poll(helper, 5, 490, () -> {
         if (Conversations.partnerOf(one) == two && one.distanceTo(two) < 3.4) {
            together[0]++;
         }

         if (together[0] > 120) {
            check(helper, Conversations.partnerOf(two) == one, "both in the one conversation");
            var known = People.mind(one).knowledge().get(two.getUUID());
            check(helper, known != null && known.familiarity() > 0.0F, "talking, they grow closer: " + known);
            check(helper, com.wildminds.villager.Status.doing(helper.getLevel(), one).startsWith("Talking with"), "its status: "
               + com.wildminds.villager.Status.doing(helper.getLevel(), one));
            Config.get.villagers.chattiness = 1.0;
            one.discard();
            two.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(495, () -> {
         Config.get.villagers.chattiness = 1.0;
         check(helper, false, "they stop and talk, together a while: " + together[0] + " ticks; activity idle "
            + one.getBrain().isActive(Activity.IDLE) + ", partner " + Conversations.partnerOf(one) + ", " + one.distanceTo(two));
      });
   }

   @GameTest(environment = "wildminds-test:settings", maxTicks = 60)
   public void inVanillaModeVillagersAreAsTheGameMadeThem(GameTestHelper helper) {
      Config.get.villagers.mode = "vanilla";
      Arena a = new Arena(helper, 40);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 3.5, 41.0, 0.5, "vanilla");
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, 0, 0, m -> true);
      v.refreshBrain(helper.getLevel());
      helper.runAfterDelay(5, () -> v.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(p), 1.0F));
      helper.runAfterDelay(30, () -> {
         boolean ours = v.getBrain().getRunningBehaviors().stream().anyMatch(b -> b.getClass().getName().startsWith("com.wildminds"));
         Config.get.villagers.mode = "people";
         check(helper, v.getBrain().isActive(Activity.PANIC), "hurt, it panics as the game has it");
         check(helper, !ours, "with none of a person's ways");
         v.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:settings", maxTicks = 50)
   public void withAnimalsOffTheGameHasThem(GameTestHelper helper) {
      Arena a = new Arena(helper, 50);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 3.5, 51.0, 0.5, "off");
      Cow cow = a.put(EntityTypes.COW, 0, 0, m -> m.trait(Trait.BRAVERY) > 0.6F);
      Config.get.animals.enabled = false;
      helper.runAfterDelay(5, () -> cow.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(p), 1.0F));
      boolean[] panicked = new boolean[1];
      HerdTests.poll(helper, 6, 35, () -> panicked[0] = ((MobAccessor)cow).wildminds$goals().getAvailableGoals().stream()
         .anyMatch(g -> g.isRunning() && g.getGoal() instanceof PanicGoal));
      helper.runAfterDelay(37, () -> {
         Config.get.animals.enabled = true;
         check(helper, panicked[0], "the game's own panic, even in a brave cow");
         cow.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:settings", maxTicks = 50)
   public void withNoStampedeFearDoesNotSpread(GameTestHelper helper) {
      Arena a = new Arena(helper, 60);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 61.0, 6.5, "calm");
      Sheep hurt = a.put(EntityTypes.SHEEP, 0, 0, m -> m.trait(Trait.BRAVERY) < 0.3F);
      Sheep near = a.put(EntityTypes.SHEEP, 3, -2, m -> m.trait(Trait.SYMPATHY) > 0.8F && m.trait(Trait.NERVOUSNESS) > 0.6F);
      Config.get.animals.stampede = false;
      helper.runAfterDelay(5, () -> hurt.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(p), 2.0F));
      helper.runAfterDelay(40, () -> {
         float caught = FaunaMind.of(near).contagion();
         Config.get.animals.stampede = true;
         check(helper, caught == 0.0F, "no fear caught: " + caught);
         check(helper, FaunaMind.of(hurt).fear() > 0.1F, "though the hurt one is afraid");
         hurt.discard();
         near.discard();
         a.done();
         helper.succeed();
      });
   }
}
