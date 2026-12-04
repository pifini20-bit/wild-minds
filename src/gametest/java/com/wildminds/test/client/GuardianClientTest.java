package com.wildminds.test.client;

import com.wildminds.guardian.Guardians;
import com.wildminds.guardian.RuinGuardian;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The ruin guardian as it looks: a vanilla iron golem in its place first (the reference), then the guardian kneeling asleep
 * before a broken arch; a player comes near and it rises; its slam; its fall. The world is frozen and stepped for the
 * motion, so the frames are at known ticks (the studio's motion strips). Screenshots in the run's folder.
 */
public class GuardianClientTest implements FabricClientGameTest {
   static final int Y = -60;

   static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   /** Ticks until {@code value} of the guardian meets {@code ok} (at most {@code max}). */
   static void until(ClientGameTestContext context, TestServerContext server, UUID id, ToIntFunction<RuinGuardian> value, java.util.function.IntPredicate ok,
      int max) {
      for (int i = 0; i < max; i++) {
         int v = server.computeOnServer(s -> {
            var e = s.overworld().getEntity(id);
            return e instanceof RuinGuardian g ? value.applyAsInt(g) : Integer.MIN_VALUE;
         });
         if (ok.test(v)) {
            return;
         }

         context.waitTicks(1);
      }

      throw new AssertionError("the guardian never got there");
   }

   static int wakeTicks(TestServerContext server, UUID id) {
      return server.computeOnServer(s -> s.overworld().getEntity(id) instanceof RuinGuardian g ? g.wakeTicks : -1);
   }

   /** The guardian's age on the client (it ticks only when the frozen world is stepped). */
   static int clientAge(ClientGameTestContext context) {
      return context.computeOnClient(mc -> mc.level.getEntitiesOfClass(RuinGuardian.class, mc.player.getBoundingBox().inflate(40.0)).stream().findFirst()
         .map(g -> g.tickCount).orElse(-1));
   }

   /** Steps the frozen world {@code n} ticks, and waits until the client has stepped them too. */
   static void step(ClientGameTestContext context, TestServerContext server, int n) {
      int from = clientAge(context);
      server.runCommand("tick step " + n);
      for (int i = 0; i < n * 4 + 20 && from >= 0 && clientAge(context) >= 0 && clientAge(context) < from + n; i++) {
         context.waitTick();
      }

      context.waitTicks(2);
   }

   static void lookAtGuardian(ClientGameTestContext context, double up) {
      context.runOnClient(mc -> mc.level.getEntitiesOfClass(RuinGuardian.class, mc.player.getBoundingBox().inflate(40.0)).stream().findFirst()
         .ifPresent(g -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, g.position().add(0, up, 0))));
   }

   static void look(ClientGameTestContext context, Vec3 at) {
      context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, at));
   }

   @Override
   public void runTest(ClientGameTestContext context) {
      String only = System.getProperty("wildminds.only");
      if (only != null && !only.contains(this.getClass().getSimpleName())) {
         return;
      }

      context.getInput().resizeWindow(1280, 720);
      // (the creature is the subject: no HUD or hand over it, and the slam landing on the camera does not tilt the view)
      context.runOnClient(mc -> {
         if (!mc.gui.hud.isHidden()) {
            mc.gui.hud.toggle();
         }

         mc.options.damageTiltStrength().set(0.0);
      });
      try (TestSingleplayerContext world = context.worldBuilder().create()) {
         TestServerContext server = world.getServer();
         server.runCommand("gamerule advance_time false");
         server.runCommand("time set 6000");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("gamerule send_command_feedback false");
         server.runCommand("difficulty normal");
         server.runCommand("gamemode survival @a");
         server.runCommand("effect give @a minecraft:resistance infinite 4 true");
         server.runCommand("effect give @a minecraft:regeneration infinite 3 true");
         server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            // a broken arch behind it: two mossy pillars, a fallen lintel, rubble
            for (int y = 0; y < 5; y++) {
               level.setBlockAndUpdate(new BlockPos(-3, Y + y, -3), (y % 2 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState());
               if (y < 3) {
                  level.setBlockAndUpdate(new BlockPos(4, Y + y, -3), (y == 1 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState());
               }
            }

            for (int x = -3; x <= 1; x++) {
               level.setBlockAndUpdate(new BlockPos(x, Y + 5, -3), Blocks.STONE_BRICKS.defaultBlockState());
            }

            level.setBlockAndUpdate(new BlockPos(3, Y, -1), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(-2, Y, 1), Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
            return null;
         });
         Vec3 chest = new Vec3(0.5, Y + 1.3, 0.5);
         // the reference: a vanilla iron golem, where the guardian will stand, from the same places
         UUID golem = server.computeOnServer(s -> {
            var r = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(s.overworld(), EntitySpawnReason.COMMAND);
            r.snapTo(0.5, Y, 0.5, 0.0F, 0.0F);
            r.setYHeadRot(0.0F);
            r.setYBodyRot(0.0F);
            r.setNoAi(true);
            s.overworld().addFreshEntity(r);
            return r.getUUID();
         });
         server.runCommand("tp @a 4.5 " + Y + " 11.5");
         context.waitTicks(30);
         world.getConnection().waitForChunksRender();
         look(context, chest);
         context.waitTicks(10);
         context.takeScreenshot("wildminds-ref-golem-far");
         server.runCommand("tp @a 3.5 " + Y + " 7.5");
         context.waitTicks(5);
         look(context, chest.add(0, 0.6, 0));
         context.waitTicks(5);
         context.takeScreenshot("wildminds-ref-golem-near");
         server.runOnServer(s -> s.overworld().getEntity(golem).discard());
         UUID id = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            RuinGuardian g = Guardians.RUIN_GUARDIAN.create(level, EntitySpawnReason.COMMAND);
            g.snapTo(0.5, Y, 0.5, 0.0F, 0.0F);
            g.setYHeadRot(0.0F);
            g.setYBodyRot(0.0F);
            g.guard(new BlockPos(0, Y, 0));
            level.addFreshEntity(g);
            return g.getUUID();
         });
         // out of its reach: a statue
         server.runCommand("tp @a 4.5 " + Y + " 11.5");
         context.waitTicks(30);
         world.getConnection().waitForChunksRender();
         look(context, chest);
         context.waitTicks(10);
         context.takeScreenshot("wildminds-guardian-dormant");
         check(server.computeOnServer(s -> ((RuinGuardian)s.overworld().getEntity(id)).isDormant()), "out of reach, it sleeps");
         // come near: it wakes. The world is frozen and stepped, so every frame is at a known tick: the wake every 5 ticks
         // (0.25 s), the slam every 2, the fall every 3
         server.runCommand("tick freeze");
         context.waitTicks(3);
         server.runCommand("tp @a 3.5 " + Y + " 7.5");
         context.waitTicks(3);
         look(context, chest.add(0, 0.6, 0));
         for (int i = 0; i < 40 && wakeTicks(server, id) == 0; i++) {
            step(context, server, 1);
         }

         check(wakeTicks(server, id) > 0, "near it, it wakes");
         for (int f = 1; f <= RuinGuardian.WAKE_TICKS / 5; f++) {
            step(context, server, 5);
            context.takeScreenshot(String.format("wildminds-guardian-wake-%02d", f * 5));
         }

         // it comes for you: its slam
         server.runCommand("tick unfreeze");
         until(context, server, id, g -> g.attackTicks, a -> a > 0, 400);
         server.runCommand("tick freeze");
         int started = RuinGuardian.ATTACK_TICKS - server.computeOnServer(s -> ((RuinGuardian)s.overworld().getEntity(id)).attackTicks);
         // (the camera stays where it stood: the blow lands on the player and would throw the view into the air)
         Vec3 stand = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position());
         lookAtGuardian(context, 2.0);
         context.waitTicks(2);
         for (int t = started; t <= RuinGuardian.ATTACK_TICKS; t += 2) {
            context.takeScreenshot(String.format("wildminds-guardian-slam-%02d", t));
            step(context, server, 2);
            server.runOnServer(s -> {
               var p = s.getPlayerList().getPlayers().getFirst();
               p.teleportTo(stand.x, stand.y, stand.z);
               p.setDeltaMovement(Vec3.ZERO);
            });
            context.waitTicks(1);
            // (the player moves on the client, frozen world or not: the blow's knock up is stopped there too, so the view
            // holds still)
            context.runOnClient(mc -> {
               mc.player.setDeltaMovement(Vec3.ZERO);
               mc.player.setPos(stand.x, stand.y, stand.z);
            });
            context.waitTicks(1);
            lookAtGuardian(context, 2.0);
         }

         // killed: it falls
         server.runCommand("tp @a 4.5 " + Y + " 8.5");
         context.waitTicks(3);
         lookAtGuardian(context, 0.8);
         // (the slam's dust, frozen with the world, would otherwise hang over the first frames of the fall)
         context.runOnClient(mc -> mc.particleEngine.clearParticles());
         server.runOnServer(s -> {
            var g = (RuinGuardian)s.overworld().getEntity(id);
            g.hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), 1000.0F);
         });
         context.waitTicks(2);
         for (int t = 3; t <= RuinGuardian.DEATH_TICKS; t += 3) {
            step(context, server, Math.min(3, RuinGuardian.DEATH_TICKS - t + 3));
            context.takeScreenshot(String.format("wildminds-guardian-fall-%02d", t));
         }

         server.runCommand("tick unfreeze");
      }

      context.runOnClient(mc -> {
         if (mc.gui.hud.isHidden()) {
            mc.gui.hud.toggle();
         }

         mc.options.damageTiltStrength().set(1.0);
      });
   }
}
