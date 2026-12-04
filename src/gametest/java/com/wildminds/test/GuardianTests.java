package com.wildminds.test;

import com.wildminds.guardian.Guardians;
import com.wildminds.guardian.RuinGuardian;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ruin guardian: asleep at its post it is a statue (it neither moves nor turns on a player out of reach); a player
 * coming near wakes it, it rises (still a while) and then hunts them; its fists land, and hurt; killed, it falls and
 * crumbles a moment later, leaving amethyst.
 */
public class GuardianTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   static RuinGuardian put(GameTestHelper helper, Arena a) {
      ServerLevel level = helper.getLevel();
      RuinGuardian g = Guardians.RUIN_GUARDIAN.create(level, EntitySpawnReason.COMMAND);
      Vec3 at = a.at(0, 0);
      g.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
      g.guard(BlockPos.containing(at));
      level.addFreshEntity(g);
      return g;
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 200)
   public void aSleepingGuardianWakesWhenAPlayerComesAndHuntsThem(GameTestHelper helper) {
      Arena a = new Arena(helper, 140, 14, Blocks.STONE);
      RuinGuardian g = put(helper, a);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 12.5, 141.0, 0.5, "trespasser");
      Vec3 start = g.position();
      helper.runAfterDelay(30, () -> {
         check(helper, g.isDormant() && g.position().distanceTo(start) < 0.01, "out of its reach, it stays a statue");
         p.setPos(a.at(6, 0));
      });
      HerdTests.poll(helper, 31, 70, () -> {
         if (!g.isDormant()) {
            check(helper, g.wakeTicks > 0, "come near, it wakes, and rises");
            return true;
         }

         return false;
      });
      helper.runAfterDelay(75, () -> check(helper, !g.isDormant(), "it woke"));
      HerdTests.poll(helper, 76, 190, () -> {
         if (g.wakeTicks == 0 && g.getTarget() == p && g.position().distanceTo(start) > 0.5) {
            g.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(195, () -> check(helper, false, "risen, it hunts the trespasser: target " + g.getTarget() + ", moved " + g.position().distanceTo(start)));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 220)
   public void itsFistsLandAndKilledItCrumblesLeavingAmethyst(GameTestHelper helper) {
      Arena a = new Arena(helper, 160, 14, Blocks.STONE);
      ServerLevel level = helper.getLevel();
      RuinGuardian g = put(helper, a);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 2.0, 161.0, 0.5, "challenger");
      g.wake();
      float[] health = {p.getHealth()};
      HerdTests.poll(helper, RuinGuardian.WAKE_TICKS + 2, 140, () -> {
         if (p.getHealth() < health[0]) {
            check(helper, g.attackTicks >= 0, "its fists landed");
            // killed
            g.hurtServer(level, level.damageSources().genericKill(), 1000.0F);
            return true;
         }

         p.setPos(a.at(2.0, 0));
         return false;
      });
      HerdTests.poll(helper, 60, 210, () -> {
         if (g.isDeadOrDying() && g.isRemoved()) {
            boolean amethyst = !level.getEntitiesOfClass(ItemEntity.class, new AABB(g.blockPosition()).inflate(4.0), i -> i.getItem().is(Items.AMETHYST_SHARD)).isEmpty();
            check(helper, g.deathTime >= RuinGuardian.DEATH_TICKS, "it fell a while before it crumbled: " + g.deathTime);
            check(helper, amethyst, "it left amethyst");
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(215, () -> check(helper, false, "its fists landed (" + p.getHealth() + " of " + health[0] + "), it was killed and crumbled: dead "
         + g.isDeadOrDying() + ", removed " + g.isRemoved()));
   }
}
