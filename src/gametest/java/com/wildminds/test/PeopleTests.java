package com.wildminds.test;

import com.wildminds.fauna.Representation;
import com.wildminds.villager.Greet;
import com.wildminds.villager.People;
import com.wildminds.villager.PersonalSpace;
import com.wildminds.villager.SeekSafety;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Villagers as people (Wild Minds, "people" mode, as it is made): they look back at someone looking at them; step aside
 * from someone standing in them; greet a player they think well of; mourn a neighbour killed before them, and fear the
 * killer; in danger make for home (not the way the danger is), warning their neighbours.
 */
public class PeopleTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 80)
   public void theyLookBackAtSomeoneLookingAtThem(GameTestHelper helper) {
      Arena a = new Arena(helper, 90);
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, 0, 0, m -> true);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 91.0, 4.5, "looker");
      HerdTests.poll(helper, 2, 70, () -> {
         p.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
         if (v.getBrain().getMemory(MemoryModuleType.LOOK_TARGET).map(t -> t instanceof EntityTracker e && e.getEntity() == p).orElse(false)
            && v.getBrain().getRunningBehaviors().stream().anyMatch(b -> b.getClass().getSimpleName().equals("EyeContact"))) {
            v.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(75, () -> check(helper, false, "it looks back"));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 100)
   public void standingInThemTheyStepAside(GameTestHelper helper) {
      Arena a = new Arena(helper, 100);
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, 0, 0, m -> true);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 101.0, 0.5, "pusher");
      HerdTests.poll(helper, 2, 90, () -> {
         p.snapTo(v.getX() + 0.2, v.getY(), v.getZ());
         if (v.getBrain().getRunningBehaviors().stream().anyMatch(b -> b instanceof PersonalSpace)) {
            check(helper, v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET), "it steps aside");
            v.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(95, () -> check(helper, false, "someone standing in it, it steps aside"));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 80)
   public void aPlayerTheyThinkWellOfIsGreeted(GameTestHelper helper) {
      Arena a = new Arena(helper, 110);
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, 0, 0, m -> true);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 111.0, 30.5, "friend");
      v.getGossips().add(p.getUUID(), GossipType.MINOR_POSITIVE, 25);
      helper.runAfterDelay(12, () -> {
         Vec3 near = a.at(0, 4);
         p.snapTo(near.x, near.y, near.z);
      });
      HerdTests.poll(helper, 13, 70, () -> {
         if (Greet.greeted(v, p) != null) {
            v.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(75, () -> check(helper, false, "a friend come by is greeted"));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 40)
   public void aNeighbourKilledBeforeThemIsMourned(GameTestHelper helper) {
      Arena a = new Arena(helper, 120);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 121.0, 5.5, "killer");
      Villager dies = a.put(com.wildminds.folk.Folk.WILD_FOLK, -1, 0, m -> true);
      Villager sees = a.put(com.wildminds.folk.Folk.WILD_FOLK, 2, 0, m -> true);
      helper.runAfterDelay(8, () -> dies.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(p), 1000.0F));
      helper.runAfterDelay(12, () -> {
         check(helper, !dies.isAlive(), "the neighbour is dead");
         check(helper, sees.getUnhappyCounter() > 0, "the other shakes their head");
         Representation r = People.mind(sees).knowledge().get(p.getUUID());
         check(helper, r != null && r.alarm() > 0.3F, "and fears the killer: " + r);
         sees.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 100)
   public void inDangerTheyMakeForHomeAndWarnTheirNeighbours(GameTestHelper helper) {
      Arena a = new Arena(helper, 130);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 4.5, 131.0, 0.5, "brute");
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, 0, 0, m -> true);
      Villager neighbour = a.put(com.wildminds.folk.Folk.WILD_FOLK, -2, 6, m -> true);
      BlockPos home = BlockPos.containing(a.at(-9, 0));
      v.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(helper.getLevel().dimension(), home));
      helper.runAfterDelay(8, () -> v.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(p), 1.0F));
      HerdTests.poll(helper, 10, 90, () -> {
         var target = v.getBrain().getMemory(MemoryModuleType.WALK_TARGET);
         boolean seeking = v.getBrain().getRunningBehaviors().stream().anyMatch(b -> b instanceof SeekSafety s && "home".equals(s.plan));
         if (seeking && target.isPresent() && target.get().getTarget().currentBlockPosition().distManhattan(home) <= 1) {
            Representation r = People.mind(neighbour).knowledge().get(p.getUUID());
            check(helper, r != null && r.alarm() > 0.2F, "the neighbour was warned: " + r);
            v.discard();
            neighbour.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(95, () -> check(helper, false, "hurt, it makes for home: " + v.getBrain().getMemory(MemoryModuleType.WALK_TARGET)));
   }
}
