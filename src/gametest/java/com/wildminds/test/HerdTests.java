package com.wildminds.test;

import com.wildminds.animal.AnimalMinds;
import com.wildminds.liveengine.Drives;
import com.wildminds.liveengine.FaunaMind;
import com.wildminds.liveengine.Representation;
import com.wildminds.liveengine.Reservoirs;
import com.wildminds.liveengine.Trait;
import com.wildminds.mixin.MobAccessor;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Herds (Wild Minds, animals): a cow gets a mind, its panic and its strolling becoming its mind's; one sheep hurt and the
 * flock catches its fear; creeping up on a sheep does not startle it, sprinting at it does; a stray goes back to its
 * flock; someone holding a cow's food never crowds it; a tamed wolf is left to its owner.
 */
public class HerdTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      helper.assertTrue(ok, Component.literal(what));
   }

   static void poll(GameTestHelper helper, int from, int to, BooleanSupplier step) {
      boolean[] done = new boolean[1];
      for (int t = from; t <= to; t++) {
         helper.runAfterDelay(t, () -> {
            if (!done[0]) {
               done[0] = step.getAsBoolean();
            }
         });
      }
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 20)
   public void aCowGetsAMindAndItsPanicAndStrollingBecomeItsMinds(GameTestHelper helper) {
      Arena a = new Arena(helper, 30);
      Cow cow = a.put(EntityTypes.COW, 0, 0, m -> true);
      check(helper, FaunaMind.of(cow) != null, "a cow has a mind");
      var goals = ((MobAccessor)cow).wildminds$goals().getAvailableGoals();
      check(helper, goals.stream().noneMatch(g -> g.getGoal().getClass() == PanicGoal.class), "its blind panic is gone");
      check(helper, goals.stream().anyMatch(g -> g.getGoal().getClass().getSimpleName().equals("FirePanic")), "but for fire and freezing");
      check(helper, goals.stream().noneMatch(g -> g.getGoal().getClass() == RandomStrollGoal.class || g.getGoal().getClass() == WaterAvoidingRandomStrollGoal.class),
         "its strolling is a herd's");
      check(helper, AnimalMinds.active(cow), "and its mind has it");
      cow.discard();
      a.done();
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 80)
   public void oneSheepHurtAndTheFlockCatchesItsFear(GameTestHelper helper) {
      Arena a = new Arena(helper, 40);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 41.0, 6.5, "shepherd");
      Sheep hurt = a.put(EntityTypes.SHEEP, 0, 0, m -> m.trait(Trait.BRAVERY) < 0.3F);
      Sheep near = a.put(EntityTypes.SHEEP, 3, -2, m -> m.trait(Trait.SYMPATHY) > 0.8F && m.trait(Trait.NERVOUSNESS) > 0.6F);
      Sheep also = a.put(EntityTypes.SHEEP, -3, -2, m -> true);
      helper.runAfterDelay(10, () -> hurt.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(p), 2.0F));
      poll(helper, 15, 70, () -> {
         FaunaMind m = FaunaMind.of(near);
         if (m.contagion() > 0.05F && m.holds(Drives.THREAT)) {
            check(helper, m.knowledge().get(p.getUUID()) == null || m.knowledge().get(p.getUUID()).alarm() < 0.3F,
               "it never saw the blow: its fear is caught, not its own");
            hurt.discard();
            near.discard();
            also.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(75, () -> check(helper, false, "the flock catches the fear: " + FaunaMind.of(near).describe()));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 80)
   public void creepingUpStartlesNoneSprintingDoes(GameTestHelper helper) {
      Arena a = new Arena(helper, 50);
      Sheep s = a.put(EntityTypes.SHEEP, 0, 0, m -> m.trait(Trait.NERVOUSNESS) > 0.5F);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 51.0, 11.5, "creeper");
      Vec3 from = a.at(0, 11);
      // creeping: 0.05 blocks a tick (a sneak), then sprinting: 0.3
      for (int t = 1; t <= 30; t++) {
         int k = t;
         helper.runAfterDelay(t, () -> p.snapTo(from.x, from.y, from.z - 0.05 * k));
      }

      helper.runAfterDelay(32, () -> {
         Representation r = FaunaMind.of(s).knowledge().get(p.getUUID());
         check(helper, r != null && r.alarm() < 0.03F, "creeping up does not startle it: " + r);
      });
      for (int t = 33; t <= 52; t++) {
         int k = t - 32;
         helper.runAfterDelay(t, () -> p.snapTo(from.x, from.y, from.z - 1.5 - 0.3 * k));
      }

      helper.runAfterDelay(56, () -> {
         Representation r = FaunaMind.of(s).knowledge().get(p.getUUID());
         check(helper, r != null && r.alarm() > 0.1F, "sprinting at it does: " + r);
         s.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 240)
   public void aStrayGoesBackToItsFlock(GameTestHelper helper) {
      Arena a = new Arena(helper, 60);
      Sheep[] flock = {a.put(EntityTypes.SHEEP, -8, -1, m -> true), a.put(EntityTypes.SHEEP, -8, 1, m -> true), a.put(EntityTypes.SHEEP, -7, 0, m -> true)};
      for (Sheep f : flock) {
         f.setNoAi(true);
      }

      Sheep stray = a.put(EntityTypes.SHEEP, 6, 0, m -> m.trait(Trait.SYMPATHY) > 0.8F && m.trait(Trait.NERVOUSNESS) < 0.6F);
      FaunaMind.of(stray).reservoirs().set(Reservoirs.COMPANY, 1.0F);
      double start = stray.distanceTo(flock[2]);
      poll(helper, 20, 230, () -> {
         if (stray.distanceTo(flock[2]) < start - 6.0) {
            for (Sheep f : flock) {
               f.discard();
            }

            stray.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(235, () -> check(helper, false, "the stray goes back: " + start + " -> " + stray.distanceTo(flock[2]) + " " + FaunaMind.of(stray).describe()));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 40)
   public void someoneHoldingItsFoodNeverCrowdsIt(GameTestHelper helper) {
      Arena a = new Arena(helper, 70);
      Cow cow = a.put(EntityTypes.COW, 0, 0, m -> true);
      ServerPlayer withWheat = TestPlayers.inLevel(helper, GameType.SURVIVAL, 1.5, 71.0, 0.5, "farmer");
      // (both kept beside it as it moves)
      withWheat.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT));
      ServerPlayer without = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 71.0, 1.7, "stranger");
      for (int t = 1; t < 15; t++) {
         helper.runAfterDelay(t, () -> {
            withWheat.snapTo(cow.getX() + 1.0, cow.getY(), cow.getZ());
            without.snapTo(cow.getX(), cow.getY(), cow.getZ() + 1.2);
         });
      }

      helper.runAfterDelay(15, () -> {
         FaunaMind m = FaunaMind.of(cow);
         Representation farmer = m.knowledge().get(withWheat.getUUID());
         Representation stranger = m.knowledge().get(without.getUUID());
         check(helper, farmer != null && farmer.crowding() == 0.0F, "the one with wheat does not crowd it: " + farmer);
         check(helper, stranger != null && stranger.crowding() > 0.3F, "a stranger as near does: " + stranger);
         cow.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 20)
   public void aTamedWolfIsLeftToItsOwner(GameTestHelper helper) {
      Arena a = new Arena(helper, 80);
      ServerPlayer owner = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 81.0, 3.5, "owner");
      Wolf wild = a.put(EntityTypes.WOLF, -3, 0, m -> true);
      Wolf tame = a.put(EntityTypes.WOLF, 3, 0, m -> true);
      tame.tame(owner);
      check(helper, AnimalMinds.active(wild), "a wild wolf's mind has it");
      check(helper, !AnimalMinds.active(tame), "a tamed one is its owner's");
      wild.discard();
      tame.discard();
      a.done();
      helper.succeed();
   }
}
