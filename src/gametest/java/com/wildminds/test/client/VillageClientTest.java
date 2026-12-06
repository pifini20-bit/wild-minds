package com.wildminds.test.client;

import com.wildminds.Config;
import com.wildminds.job.Workstations;
import com.wildminds.village.Growth;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Villages in play: the game's own villages, placed as the world would, with a Wild Minds workshop among their houses
 * (a few are placed until one has one), seen from the street; then a village that votes, builds a cottage and lays a
 * path to it from its bell. Screenshots of each land in the run's screenshots folder.
 */
public class VillageClientTest implements FabricClientGameTest {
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
         server.runCommand("gamemode creative @a");
         context.waitTicks(20);
         // villages, until one has a workshop
         BlockPos found = null;
         // (a town of Epic Structures: Villages, if it is installed, is bigger and taller than the game's own villages)
         for (int i = 0; i < 12 && found == null; i++) {
            int x = 200 + i * 160;
            server.runCommand("tp @a " + x + " 100 0");
            context.waitTicks(40);
            server.runCommand("place structure minecraft:village_plains " + x + " -60 0");
            context.waitTicks(40);
            int fx = x;
            found = server.computeOnServer(s -> {
               ServerLevel level = s.overworld();
               List<Block> ours = Workstations.all();
               for (BlockPos p : BlockPos.betweenClosed(new BlockPos(fx - 100, -64, -100), new BlockPos(fx + 100, -40, 100))) {
                  if (ours.contains(level.getBlockState(p).getBlock())) {
                     return p.immutable();
                  }
               }

               return null;
            });
         }

         check(found != null, "a village placed as the world makes them has a workshop among its houses");
         BlockPos workshop = found;
         // from the street, a few steps from its door
         server.runCommand("tp @a " + (workshop.getX() - 9) + " " + (workshop.getY() + 2) + " " + (workshop.getZ() + 6));
         context.waitTicks(30);
         world.getConnection().waitForChunksRender();
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(workshop).add(-2.0, 1.0, 0.0)));
         context.waitTicks(20);
         context.takeScreenshot("wildminds-village-workshop");

         // a village that votes, and builds
         server.runCommand("tp @a 0 -60 -2000");
         context.waitTicks(40);
         double speed = Config.get.villages.buildSpeed;
         Config.get.villages.buildSpeed = 6.0;
         Growth.RIGGED = true;
         BlockPos bell = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos at = s.getPlayerList().getPlayers().get(0).blockPosition().offset(0, 0, 8);
            level.setBlock(at, Blocks.BELL.defaultBlockState(), 3);
            level.setBlock(at.offset(4, 0, -3), Blocks.LECTERN.defaultBlockState(), 3);
            for (int i = 0; i < 4; i++) {
               Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
               v.snapTo(at.getX() - 3 + 2 * i + 0.5, at.getY(), at.getZ() + 2.5, 0.0F, 0.0F);
               v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(VillagerProfession.MASON)).withLevel(2));
               v.setVillagerXp(20);
               v.setPersistenceRequired();
               level.addFreshEntity(v);
               v.refreshBrain(level);
               // (wood and stone of their own for it)
               com.wildminds.job.Work.of(v).supplies().put("wood", 300);
               com.wildminds.job.Work.of(v).supplies().put("stone", 300);
               v.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.MEETING_POINT, net.minecraft.core.GlobalPos.of(level.dimension(), at));
            }

            if (Growth.ONLY != null) {
               Growth.ONLY.add(at);
            }

            return at;
         });
         boolean building = false;
         for (int t = 0; t < 1200 && !building; t++) {
            context.waitTicks(1);
            building = server.computeOnServer(s -> Growth.projects(s.overworld()).stream().anyMatch(p -> p.placed() > 120));
         }

         check(building, "the village voted to build, and is building");
         BlockPos site = server.computeOnServer(s -> Growth.projects(s.overworld()).getFirst().site());
         server.runCommand("tp @a " + (site.getX() - 10) + " " + (site.getY() + 4) + " " + (site.getZ() - 10));
         context.waitTicks(10);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(site).add(0.0, 2.0, 0.0)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-village-building");
         boolean arrived = false;
         for (int t = 0; t < 2400 && !arrived; t++) {
            context.waitTicks(1);
            arrived = server.computeOnServer(s -> Growth.ARRIVED.containsKey(site));
         }

         check(arrived, "the house finished, a path laid, and a newcomer came");
         int path = server.computeOnServer(s -> {
            int n = 0;
            BlockPos lo = new BlockPos(Math.min(site.getX(), bell.getX()) - 6, site.getY() - 3, Math.min(site.getZ(), bell.getZ()) - 6);
            BlockPos hi = new BlockPos(Math.max(site.getX(), bell.getX()) + 6, site.getY() + 3, Math.max(site.getZ(), bell.getZ()) + 6);
            for (BlockPos p : BlockPos.betweenClosed(lo, hi)) {
               var st = s.overworld().getBlockState(p);
               n += st.is(Blocks.COARSE_DIRT) || st.is(Blocks.PODZOL) || st.is(Blocks.ROOTED_DIRT) || st.is(Blocks.DIRT_PATH) ? 1 : 0;
            }

            return n;
         });
         check(path >= 6, "a road laid from its door to the bell: " + path + " blocks");
         BlockPos bellAt = bell;
         // from over the bell, a little back from the house: the house, its path, the bell
         int bx = bellAt.getX() + Integer.signum(bellAt.getX() - site.getX()) * 6;
         int bz = bellAt.getZ() + Integer.signum(bellAt.getZ() - site.getZ()) * 6;
         server.runCommand("tp @a " + bx + " " + (site.getY() + 9) + " " + bz);
         context.waitTicks(20);
         world.getConnection().waitForChunksRender();
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(site).add(Vec3.atCenterOf(bellAt)).scale(0.5).add(0.0, -2.0, 0.0)));
         context.waitTicks(20);
         context.takeScreenshot("wildminds-village-grown");
         Config.get.villages.buildSpeed = speed;
         Growth.RIGGED = null;
      }
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }
}
