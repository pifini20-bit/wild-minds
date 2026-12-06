package com.wildminds.test.client;

import com.wildminds.Config;
import com.wildminds.job.Work;
import com.wildminds.job.Workshop;
import com.wildminds.job.Workstations;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

/**
 * Jobs in play: the five new trades (baker, carpenter, beekeeper, miner, lumberjack) in their outfits at their
 * workstations; a weaponsmith asked in real chat for an iron sword, paid, seen forging it (its status tag), and handing
 * it over; then a lumberjack felling a tree that grew and carrying the wood to a carpenter waiting on it.
 * Screenshots of each land in the run's screenshots folder.
 */
public class JobsClientTest implements FabricClientGameTest {
   @Override
   public void runTest(ClientGameTestContext context) {
      String only = System.getProperty("wildminds.only");
      if (only != null && !only.contains(this.getClass().getSimpleName())) {
         return;
      }

      context.getInput().resizeWindow(1280, 720);
      try (TestSingleplayerContext world = context.worldBuilder().create()) {
         TestServerContext server = world.getServer();
         server.runCommand("gamerule advance_time false");
         server.runCommand("time set 2500");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("kill @e[type=!player]");
         server.runCommand("tp @a 0.5 ~ 0.5 0 12");
         context.waitTicks(20);
         world.getConnection().waitForChunksRender();
         List<ResourceKey<VillagerProfession>> jobs = List.of(Workstations.BAKER, Workstations.CARPENTER, Workstations.BEEKEEPER, Workstations.MINER,
            Workstations.LUMBERJACK);
         List<Block> sites = Workstations.all();
         String[] lines = {"Fresh bread, still warm!", "Measure twice, cut once.", "Easy, little ones...", "Something shiny in this lot!",
            "Mind your toes!"};
         int[] shown = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            int[] out = new int[5];
            for (int i = 0; i < 5; i++) {
               BlockPos at = feet.offset(-6 + i * 3, 0, 6);
               level.setBlock(at, sites.get(i).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), 3);
               Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
               v.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 1.6, 180.0F, 0.0F);
               v.setYHeadRot(180.0F);
               v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(jobs.get(i))).withLevel(1 + i));
               v.setVillagerXp(10);
               v.setNoAi(true);
               v.setPersistenceRequired();
               level.addFreshEntity(v);
               out[i] = v.getId();
            }

            return out;
         });
         context.waitTicks(10);
         server.runOnServer(s -> {
            for (int i = 0; i < 5; i++) {
               Speech.force(s.overworld().getEntity(shown[i]), Net.SPEECH, Component.literal(lines[i]), 200, 0);
            }
         });
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, mc.player.position().add(0.0, 0.8, 7.0)));
         context.waitTicks(30);
         context.takeScreenshot("wildminds-jobs");
         // the workstations close up, from above
         server.runCommand("tp @a 0.5 ~ 3.5 0 40");
         context.waitTicks(10);
         context.takeScreenshot("wildminds-workstations");
         server.runCommand("tp @a 0.5 ~ 0.5 0 12");
         context.waitTicks(5);
         check(context.computeOnClient(mc -> ((Villager)mc.level.getEntity(shown[0])).getVillagerData().profession().is(Workstations.BAKER)),
            "the client sees a baker");

         // a weaponsmith at its grindstone, asked in chat for a sword
         server.runOnServer(s -> {
            for (int id : shown) {
               s.overworld().getEntity(id).discard();
            }
         });
         Config.get.jobs.speed = 3.0;
         int smith = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            for (int i = 0; i < 5; i++) {
               level.setBlock(feet.offset(-6 + i * 3, 0, 6), Blocks.AIR.defaultBlockState(), 3);
            }

            BlockPos stone = feet.offset(1, 0, 5);
            level.setBlock(stone, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR), 3);
            Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
            v.snapTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 3.5, 180.0F, 0.0F);
            v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(VillagerProfession.WEAPONSMITH)).withLevel(2));
            v.setVillagerXp(10);
            v.setPersistenceRequired();
            level.addFreshEntity(v);
            v.refreshBrain(level);
            return v.getId();
         });
         server.runCommand("give @a minecraft:emerald 8");
         for (int t = 0; t < 10; t++) {
            look(context, smith);
            context.waitTicks(1);
         }

         context.runOnClient(mc -> mc.player.connection.sendChat("Can you make me an iron sword?"));
         for (int t = 0; t < 50; t++) {
            look(context, smith);
            context.waitTicks(1);
         }

         context.runOnClient(mc -> mc.player.connection.sendChat("Yes, deal!"));
         boolean forging = false;
         for (int t = 0; t < 600 && !forging; t++) {
            look(context, smith);
            context.waitTicks(1);
            forging = server.computeOnServer(s -> {
               String doing = Workshop.doing((Villager)s.overworld().getEntity(smith));
               return doing != null && doing.contains("for") && Work.of((Villager)s.overworld().getEntity(smith)).progress() > 40;
            });
         }

         check(forging, "it forges the sword ordered");
         context.waitTicks(20);
         context.takeScreenshot("wildminds-forging");
         boolean got = false;
         for (int t = 0; t < 900 && !got; t++) {
            look(context, smith);
            context.waitTicks(1);
            got = context.computeOnClient(mc -> mc.player.getInventory().clearOrCountMatchingItems(st -> st.is(Items.IRON_SWORD), 0,
               mc.player.inventoryMenu.getCraftSlots()) > 0);
         }

         context.waitTicks(15);
         context.takeScreenshot("wildminds-order-done");
         Config.get.jobs.speed = 1.0;
         check(got, "the sword is handed over");
         int emeralds = context.computeOnClient(mc -> mc.player.getInventory().clearOrCountMatchingItems(st -> st.is(Items.EMERALD), 0,
            mc.player.inventoryMenu.getCraftSlots()));
         check(emeralds < 8, "and paid for: " + emeralds + " emeralds left");

         // a lumberjack fells a tree that grew, and carries the wood to a carpenter waiting on it
         server.runOnServer(s -> s.overworld().getEntity(smith).discard());
         int[] crew = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            level.setBlock(feet.offset(1, 0, 5), Blocks.AIR.defaultBlockState(), 3);
            BlockPos base = feet.offset(-3, -1, 9);
            level.setBlock(base, Blocks.DIRT.defaultBlockState(), 3);
            for (int y = 1; y <= 5; y++) {
               level.setBlock(base.above(y), Blocks.OAK_LOG.defaultBlockState(), 3);
            }

            for (BlockPos q : BlockPos.betweenClosed(base.offset(-2, 4, -2), base.offset(2, 6, 2))) {
               if (level.getBlockState(q).isAir()) {
                  level.setBlock(q, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE, 1), 2);
               }
            }

            level.setBlock(feet.offset(1, 0, 6), Workstations.CHOPPING_BLOCK.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), 3);
            level.setBlock(feet.offset(4, 0, 4), Workstations.JOINERY_BENCH.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST), 3);
            int[] out = new int[2];
            int i = 0;
            for (var job : List.of(Workstations.LUMBERJACK, Workstations.CARPENTER)) {
               Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
               v.snapTo(feet.getX() + 1.5 + 2 * i, feet.getY(), feet.getZ() + 4.5, 180.0F, 0.0F);
               v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(job)).withLevel(2));
               v.setVillagerXp(10);
               v.setPersistenceRequired();
               level.addFreshEntity(v);
               v.refreshBrain(level);
               out[i++] = v.getId();
            }

            Work.of((Villager)level.getEntity(out[1])).orders().add(new Work.Order(java.util.UUID.randomUUID(), "Player0", "chest", 1, 0, 1, 0));
            return out;
         });
         boolean chopping = false;
         for (int t = 0; t < 900 && !chopping; t++) {
            look(context, crew[0]);
            context.waitTicks(1);
            chopping = server.computeOnServer(s -> {
               Work w = Work.of((Villager)s.overworld().getEntity(crew[0]));
               return w.task() == Work.Task.FELL && "Felling a tree".equals(Workshop.doing((Villager)s.overworld().getEntity(crew[0])))
                  && s.overworld().getEntity(crew[0]).position().distanceTo(Vec3.atCenterOf(s.getPlayerList().getPlayers().get(0).blockPosition().offset(-3, 0, 9))) < 3.0;
            });
         }

         check(chopping, "the lumberjack goes to the tree and chops");
         context.waitTicks(40);
         context.takeScreenshot("wildminds-felling");
         boolean brought = false;
         for (int t = 0; t < 900 && !brought; t++) {
            look(context, crew[0]);
            context.waitTicks(1);
            brought = server.computeOnServer(s -> Work.of((Villager)s.overworld().getEntity(crew[1])).supplies().getOrDefault("wood", 0) > 0);
         }

         context.waitTicks(10);
         context.takeScreenshot("wildminds-wood-delivered");
         check(brought, "and brings the carpenter the wood");
      }
   }

   private static void look(ClientGameTestContext context, int id) {
      context.runOnClient(mc -> {
         var e = mc.level.getEntity(id);
         if (e != null) {
            mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, e.getEyePosition());
         }
      });
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }
}
