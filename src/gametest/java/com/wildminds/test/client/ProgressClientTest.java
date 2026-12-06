package com.wildminds.test.client;

import com.wildminds.Config;
import com.wildminds.job.Work;
import com.wildminds.job.Workstations;
import com.wildminds.village.Growth;
import com.wildminds.village.Realm;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Natural progress in play. A novice baker, baking, rises to apprentice by its own work (it glows, says so, and the chat
 * tells of it), and the village ledger tells how each is getting on. Newlyweds with no home of their own get one: the
 * village votes, the carpenter builds it with wood the lumberjack brings, neighbours lend a hand, and the couple move
 * in. And the settlement, more and more people in it, grows into a town. Screenshots of each land in the run's
 * screenshots folder.
 */
public class ProgressClientTest implements FabricClientGameTest {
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
         server.runCommand("time set 3000");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("gamemode creative @a");
         server.runCommand("tp @a 0.5 -60 3000.5 0 20");
         context.waitTicks(40);
         world.getConnection().waitForChunksRender();

         // ---- a novice baker, getting better by baking
         UUID baker = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            BlockPos oven = feet.offset(0, 0, 5);
            level.setBlock(oven, Workstations.BREAD_OVEN.defaultBlockState(), 3);
            Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
            v.snapTo(oven.getX() + 0.5, oven.getY(), oven.getZ() - 1.5, 180.0F, 0.0F);
            v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(Workstations.BAKER)).withLevel(1));
            v.setVillagerXp(9);
            v.setPersistenceRequired();
            level.addFreshEntity(v);
            v.refreshBrain(level);
            level.getPoiManager().take(h -> true, (h, p) -> p.equals(oven), oven, 1);
            v.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), oven));
            Work.of(v).supplies().put("grain", 90);
            Work.of(v).supplies().put("produce", 40);
            return v.getUUID();
         });
         boolean rose = false;
         for (int t = 0; t < 2400 && !rose; t++) {
            context.waitTicks(1);
            rose = server.computeOnServer(s -> who(s, baker) != null && who(s, baker).getVillagerData().level() == 2);
         }

         check(rose, "the novice baker rose to apprentice by its own work");
         look(context, server, baker);
         context.waitTicks(15);
         context.takeScreenshot("wildminds-progress-rose");
         context.runOnClient(mc -> mc.player.connection.sendCommand("wildminds village"));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-progress-ledger");
         server.runOnServer(s -> who(s, baker).discard());

         // ---- newlyweds with no home of their own; the village builds them one
         server.runCommand("tp @a 0.5 -60 3200.5 0 20");
         context.waitTicks(40);
         double speed = Config.get.villages.buildSpeed;
         Config.get.villages.buildSpeed = 3.0;
         Growth.RIGGED = true;
         Object[] made = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            BlockPos bell = feet.offset(0, 0, 8);
            level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
            BlockPos block = bell.offset(-8, 0, 4);
            level.setBlock(block, Workstations.CHOPPING_BLOCK.defaultBlockState(), 3);
            List<UUID> ids = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
               Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
               v.snapTo(bell.getX() - 5.5 + i * 2, bell.getY(), bell.getZ() + 3.5, 180.0F, 0.0F);
               if (i == 2) {
                  v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(Workstations.CARPENTER)).withLevel(2));
                  v.setVillagerXp(20);
               } else if (i == 3) {
                  v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(Workstations.LUMBERJACK)).withLevel(2));
                  v.setVillagerXp(20);
               } else if (i >= 4) {
                  v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(VillagerProfession.FARMER)).withLevel(1));
                  v.setVillagerXp(5);
               }

               v.setPersistenceRequired();
               level.addFreshEntity(v);
               v.refreshBrain(level);
               v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
               ids.add(v.getUUID());
            }

            Villager carpenter = who(s, ids.get(2));
            Work.of(carpenter).supplies().put("stone", 300);
            Villager lumberjack = who(s, ids.get(3));
            level.getPoiManager().take(h -> true, (h, p) -> p.equals(block), block, 1);
            lumberjack.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), block));
            Work.of(lumberjack).carry().put("wood", 400);
            com.wildminds.villager.Families.married(level, who(s, ids.get(0)), who(s, ids.get(1)));
            if (Growth.ONLY != null) {
               Growth.ONLY.add(bell);
            }

            return new Object[] {bell, ids};
         });
         BlockPos bell = (BlockPos)made[0];
         @SuppressWarnings("unchecked")
         List<UUID> folk = (List<UUID>)made[1];
         BlockPos site = null;
         for (int t = 0; t < 1200 && site == null; t++) {
            context.waitTicks(1);
            if (t % 300 == 20) {
               server.runOnServer(s -> Growth.callVote(s.overworld(), bell));
            }

            site = server.computeOnServer(s -> Growth.projects(s.overworld()).stream().filter(p -> p.bell().equals(bell)).map(Growth.Project::site)
               .findFirst().orElse(null));
         }

         check(site != null, "the village voted to build the newlyweds a home");
         BlockPos house = site;
         boolean helped = false;
         for (int t = 0; t < 4000 && !helped; t++) {
            context.waitTicks(1);
            helped = server.computeOnServer(s -> {
               long helping = folk.stream().map(id -> who(s, id)).filter(v -> v != null && "Helping build the new house".equals(Growth.building(v))).count();
               Growth.Project p = Growth.projects(s.overworld()).stream().filter(q -> q.site().equals(house)).findFirst().orElse(null);
               return helping >= 2 && p != null && Growth.progress(s.overworld(), p) > 0.6F;
            });
         }

         check(helped, "neighbours lend a hand");
         // (from in front of it, a little to one side: the house going up, and those building it)
         double fx = bell.getX() - house.getX();
         double fz = bell.getZ() - house.getZ();
         double len = Math.max(1.0, Math.sqrt(fx * fx + fz * fz));
         server.runCommand("tp @a " + (house.getX() + 0.5 + fx / len * 13.0 - fz / len * 7.0) + " " + (house.getY() + 5) + " " + (house.getZ() + 0.5
            + fz / len * 13.0 + fx / len * 7.0));
         context.waitTicks(15);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(house).add(0.0, 1.0, 0.0)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-progress-building");
         boolean home = false;
         for (int t = 0; t < 6000 && !home; t++) {
            context.waitTicks(1);
            home = server.computeOnServer(s -> Growth.MOVED.containsKey(house));
         }

         check(home, "the newlyweds moved into their new home");
         context.waitTicks(60);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(house).add(0.0, 1.0, 0.0)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-progress-home");
         Config.get.villages.buildSpeed = speed;
         Growth.RIGGED = null;

         // ---- the settlement grows: a town
         String grew = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            Realm.Settlement town = Realm.found(level, bell);
            // (its people alone make it a town here: the pyramid, farms and neighbours beneath it, is tested on its own)
            com.wildminds.village.Pyramid.ON = false;
            Realm.grow(level);
            // (more townsfolk, on the far side of the bell from the new house)
            double bx = bell.getX() - house.getX();
            double bz = bell.getZ() - house.getZ();
            double bl = Math.max(1.0, Math.sqrt(bx * bx + bz * bz));
            for (int i = 0; i < 12; i++) {
               Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
               double out = 4.0 + (i / 6) * 2.5;
               double side = -6.5 + (i % 6) * 2.5;
               v.snapTo(bell.getX() + 0.5 + bx / bl * out - bz / bl * side, bell.getY(), bell.getZ() + 0.5 + bz / bl * out + bx / bl * side, 0.0F, 0.0F);
               if (i >= 9) {
                  v.setAge(-24000);
               }

               v.setPersistenceRequired();
               level.addFreshEntity(v);
               v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
            }

            Realm.grow(level);
            com.wildminds.village.Pyramid.ON = null;
            return Realm.GREW.get(town.id());
         });
         check("town".equals(grew), "the settlement grew into a town: " + grew);
         String stand = (bell.getX() + 0.5 + (bell.getX() - house.getX()) / len * 14.0) + " " + (bell.getY() + 2) + " " + (bell.getZ() + 0.5
            + (bell.getZ() - house.getZ()) / len * 14.0);
         server.runCommand("tp @a " + stand);
         context.waitTicks(5);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(bell).add(0.0, 1.0, 0.0)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-progress-town");
         // coming into it again: a town of its kingdom
         server.runCommand("tp @a " + (bell.getX() + 200) + " " + bell.getY() + " " + bell.getZ());
         context.waitTicks(220);
         server.runCommand("tp @a " + stand);
         context.waitTicks(25);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(bell).add(0.0, 1.0, 0.0)));
         context.waitTicks(3);
         context.takeScreenshot("wildminds-progress-title");
      }
   }

   private static Villager who(MinecraftServer s, UUID id) {
      return s.overworld().getEntity(id) instanceof com.wildminds.folk.WildFolk v ? v : null;
   }

   private static void look(ClientGameTestContext context, TestServerContext server, UUID who) {
      int id = server.computeOnServer(s -> {
         Villager v = who(s, who);
         return v == null ? -1 : v.getId();
      });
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
