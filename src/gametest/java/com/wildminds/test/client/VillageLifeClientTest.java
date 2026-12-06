package com.wildminds.test.client;

import com.wildminds.job.Apprentices;
import com.wildminds.job.Work;
import com.wildminds.job.Workstations;
import com.wildminds.village.Market;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Village life in play: market day (a baker and a toolsmith at stalls about the bell, a wandering trader come to buy), a
 * child watching one of them at work, and an armourer with no anvil or water building them by its workstation.
 * Screenshots of each land in the run's screenshots folder.
 */
public class VillageLifeClientTest implements FabricClientGameTest {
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
         // market day: a bell, a baker and a toolsmith with things ready, a trader about
         int[] ids = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            BlockPos bell = feet.offset(0, 0, 10);
            level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
            Villager baker = worker(level, Workstations.BAKER, feet.offset(7, 0, 14), Workstations.BREAD_OVEN.defaultBlockState(), 2);
            Work.of(baker).stock().put("bread", 8);
            Villager smith = worker(level, VillagerProfession.TOOLSMITH, feet.offset(-7, 0, 14), Blocks.SMITHING_TABLE.defaultBlockState(), 4);
            Work.of(smith).stock().put("iron_pickaxe", 4);
            Work.of(smith).supplies().put("iron", 30);
            Work.of(smith).supplies().put("wood", 30);
            var trader = EntityTypes.WANDERING_TRADER.create(level, EntitySpawnReason.COMMAND);
            trader.snapTo(feet.getX() + 6.5, feet.getY(), feet.getZ() + 3.5, 0.0F, 0.0F);
            level.addFreshEntity(trader);
            Market.FORCED.add(bell);
            return new int[] {baker.getId(), smith.getId(), trader.getId(), bell.getX(), bell.getY(), bell.getZ()};
         });
         BlockPos bell = new BlockPos(ids[3], ids[4], ids[5]);
         boolean[] at = new boolean[2];
         for (int t = 0; t < 900 && !(at[0] && at[1]); t++) {
            context.waitTicks(1);
            for (int i = 0; i < 2; i++) {
               int id = ids[i];
               at[i] |= server.computeOnServer(s -> String.valueOf(Market.doing((Villager)s.overworld().getEntity(id))).startsWith("Selling"));
            }
         }

         boolean stalls = at[0] && at[1];

         check(stalls, "the baker and the toolsmith at their stalls");
         server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).teleportTo(bell.getX() + 0.5, bell.getY() + 1.0, bell.getZ() - 7.5));
         context.waitTicks(5);
         look(context, Vec3.atCenterOf(bell).add(0.0, 0.5, 0.0));
         server.runOnServer(s -> com.wildminds.net.Speech.force(s.overworld().getEntity(ids[0]), com.wildminds.net.Net.SHOUT,
            net.minecraft.network.chat.Component.literal("Fresh bread! A quarter off today!"), 200, 0));
         context.waitTicks(30);
         context.takeScreenshot("wildminds-market");
         // market over: the toolsmith back at work, and a child watching it
         server.runOnServer(s -> {
            Market.FORCED.remove(bell);
            // (all sold: their shelves empty, back to work they go)
            for (int i = 0; i < 2; i++) {
               Work.of((Villager)s.overworld().getEntity(ids[i])).stock().clear();
            }
         });
         int child = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            Villager c = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
            Villager smith = (Villager)level.getEntity(ids[1]);
            c.snapTo(smith.getX() + 2.0, smith.getY(), smith.getZ() - 2.0, 0.0F, 0.0F);
            c.setAge(-24000);
            c.setPersistenceRequired();
            level.addFreshEntity(c);
            return c.getId();
         });
         boolean watching = false;
         for (int t = 0; t < 900 && !watching; t++) {
            context.waitTicks(1);
            watching = server.computeOnServer(s -> {
               Villager c = (Villager)s.overworld().getEntity(child);
               Villager m = Apprentices.mentor(c);
               return m != null && Apprentices.watched(c, m.getVillagerData().profession().unwrapKey().get().identifier().toString()) > 0;
            });
         }

         String why = server.computeOnServer(s -> {
            Villager c = (Villager)s.overworld().getEntity(child);
            Villager smith = (Villager)s.overworld().getEntity(ids[1]);
            return "mentor " + Apprentices.mentor(c) + ", watched " + Apprentices.watched(c, "minecraft:toolsmith") + ", smith "
               + com.wildminds.job.Workshop.doing(smith) + " at bench " + com.wildminds.job.Workshop.atBench(smith) + ", selling " + Market.selling(smith)
               + ", " + c.distanceTo(smith) + " apart, smith's status " + com.wildminds.villager.Status.doing(s.overworld(), smith) + ", child's "
               + com.wildminds.villager.Status.doing(s.overworld(), c) + ", on " + Apprentices.on();
         });
         check(watching, "the child watches a worker at work: " + why);
         Vec3 smithAt = server.computeOnServer(s -> Apprentices.mentor((Villager)s.overworld().getEntity(child)).position());
         server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).teleportTo(smithAt.x + 4.0, smithAt.y + 1.0, smithAt.z - 5.0));
         context.waitTicks(5);
         look(context, smithAt.add(0.0, 0.8, 0.0));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-apprentice");
         // an armourer with no anvil or water: it builds them
         BlockPos[] armourer = new BlockPos[1];
         int arm = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = new BlockPos(0, s.getPlayerList().getPlayers().get(0).blockPosition().getY(), -14);
            for (int x = -4; x <= 4; x++) {
               level.setBlock(feet.offset(x, 0, -4), Blocks.COBBLESTONE.defaultBlockState(), 3);
               level.setBlock(feet.offset(x, 1, -4), Blocks.COBBLESTONE.defaultBlockState(), 3);
            }

            Villager a = worker(level, VillagerProfession.ARMORER, feet.offset(0, 0, -2), Blocks.BLAST_FURNACE.defaultBlockState(), 3);
            // (in front of its blast furnace: behind it is the wall)
            a.snapTo(feet.getX() + 0.5, feet.getY(), feet.getZ() - 0.5, 180.0F, 0.0F);
            Work.of(a).supplies().put("iron", 20);
            armourer[0] = feet.offset(0, 0, -2);
            return a.getId();
         });
         BlockPos site = server.computeOnServer(s -> ((Villager)s.overworld().getEntity(arm)).getBrain().getMemory(MemoryModuleType.JOB_SITE)
            .map(GlobalPos::pos).orElse(armourer[0]));
         boolean built = false;
         for (int t = 0; t < 1200 && !built; t++) {
            context.waitTicks(1);
            built = server.computeOnServer(s -> {
               ServerLevel level = s.overworld();
               boolean anvil = false;
               boolean water = false;
               for (BlockPos p : BlockPos.betweenClosed(site.offset(-6, -2, -6), site.offset(6, 2, 6))) {
                  anvil |= level.getBlockState(p).is(BlockTags.ANVIL);
                  water |= level.getBlockState(p).is(Blocks.WATER_CAULDRON);
               }

               return anvil && water;
            });
         }

         String how = built ? "" : server.computeOnServer(s -> {
            Villager v = (Villager)s.overworld().getEntity(arm);
            return v == null ? "gone" : com.wildminds.job.Workshop.doing(v) + "; supplies " + Work.of(v).supplies() + "; activity "
               + v.getBrain().getActiveNonCoreActivity() + "; site " + v.getBrain().getMemory(MemoryModuleType.JOB_SITE) + "; level "
               + v.getVillagerData().level() + "; stock " + Work.of(v).stock() + "; clock " + (s.overworld().getOverworldClockTime() % 24000L);
         });
         check(built, "the armourer builds an anvil and water by its blast furnace: " + how);
         server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).teleportTo(site.getX() + 2.5, site.getY() + 1.0, site.getZ() + 7.5));
         context.waitTicks(5);
         look(context, Vec3.atCenterOf(site));
         // (the armourer, startled by the player turning up, calms down)
         context.waitTicks(80);
         look(context, Vec3.atCenterOf(site));
         context.takeScreenshot("wildminds-smithy");
      }
   }

   /** A villager of {@code job} (at {@code level}) at its workstation {@code state}, set at {@code site}, which it takes at once. */
   static Villager worker(ServerLevel level, ResourceKey<VillagerProfession> job, BlockPos site, net.minecraft.world.level.block.state.BlockState state,
      int lvl) {
      level.setBlock(site, state, 3);
      Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
      v.snapTo(site.getX() + 0.5, site.getY(), site.getZ() - 1.5, 180.0F, 0.0F);
      v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(job)).withLevel(lvl));
      v.setVillagerXp(net.minecraft.world.entity.npc.villager.VillagerData.getMinXpPerLevel(lvl) + 1);
      v.setPersistenceRequired();
      level.addFreshEntity(v);
      level.getPoiManager().take(h -> true, (h, p) -> p.equals(site), site, 1);
      v.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), site));
      v.refreshBrain(level);
      return v;
   }

   private static void look(ClientGameTestContext context, Vec3 at) {
      context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, at));
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }
}
