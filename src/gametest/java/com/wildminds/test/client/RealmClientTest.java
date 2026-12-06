package com.wildminds.test.client;

import com.wildminds.village.Crown;
import com.wildminds.village.Realm;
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
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

/**
 * Settlements and the crown in play: a player coming into a settlement is shown its name and kingdom; its townsfolk
 * crown their most respected Sovereign at the bell; the player, well thought of, asks in real chat to be knighted and
 * is; and /wildminds kingdoms tells of the realm. Screenshots of each land in the run's screenshots folder.
 */
public class RealmClientTest implements FabricClientGameTest {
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
         server.runCommand("time set 4000");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("kill @e[type=!player]");
         server.runCommand("tp @a 0.5 ~ 0.5 0 12");
         context.waitTicks(20);
         world.getConnection().waitForChunksRender();
         // a town: its bell, seven of its people (a master weaponsmith the most respected)
         Object[] made = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            BlockPos bell = feet.offset(0, 0, 10);
            level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
            UUID[] out = new UUID[7];
            for (int i = 0; i < 7; i++) {
               Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
               v.snapTo(bell.getX() - 5.5 + i * 2, bell.getY(), bell.getZ() + 4.5, 180.0F, 0.0F);
               var job = i == 0 ? VillagerProfession.WEAPONSMITH : i == 1 ? VillagerProfession.LIBRARIAN : VillagerProfession.FARMER;
               v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(job)).withLevel(i == 0 ? 5 : i == 1 ? 3 : 1));
               v.setVillagerXp(i == 0 ? 250 : i == 1 ? 80 : 2);
               v.setPersistenceRequired();
               level.addFreshEntity(v);
               v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
               out[i] = v.getUUID();
            }

            Realm.Settlement town = Realm.found(level, bell);
            if (Crown.ONLY != null) {
               Crown.ONLY.add(town.id());
            }

            Crown.reset(level, town.realm());
            return new Object[] {out, bell};
         });
         UUID[] ids = (UUID[])made[0];
         BlockPos bell = (BlockPos)made[1];
         // coming into it: its name and kingdom
         server.runCommand("tp @a 130 ~ 0.5");
         context.waitTicks(30);
         server.runCommand("tp @a 0.5 ~ 0.5 0 12");
         context.waitTicks(25);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(bell).add(0.0, 1.0, 0.0)));
         context.waitTicks(3);
         context.takeScreenshot("wildminds-realm-title");
         // the coronation
         boolean crowned = false;
         for (int t = 0; t < 900 && !crowned; t++) {
            context.waitTicks(1);
            crowned = server.computeOnServer(s -> {
               Villager v = who(s, ids[0]);
               String office = v == null ? null : Crown.office(s.overworld(), v);
               return office != null && office.startsWith("Sovereign");
            });
         }

         check(crowned, "the master smith is crowned Sovereign");
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(bell).add(0.0, 1.0, 0.0)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-coronation");
         // a knighthood, asked for in real chat by a player well thought of
         server.runOnServer(s -> {
            Villager sovereign = who(s, ids[0]);
            sovereign.getGossips().add(s.getPlayerList().getPlayers().get(0).getUUID(), GossipType.MAJOR_POSITIVE, 25);
         });
         context.waitTicks(180);
         // (up to the throne: a few steps from the Sovereign)
         server.runOnServer(s -> {
            Villager sovereign = who(s, ids[0]);
            s.getPlayerList().getPlayers().get(0).teleportTo(sovereign.getX() + 0.5, sovereign.getY(), sovereign.getZ() - 3.5);
         });
         context.waitTicks(10);
         for (int t = 0; t < 10; t++) {
            look(context, server, ids[0]);
            context.waitTicks(1);
         }

         context.runOnClient(mc -> mc.player.connection.sendChat("Your Majesty, will you knight me?"));
         boolean knighted = false;
         for (int t = 0; t < 120 && !knighted; t++) {
            look(context, server, ids[0]);
            context.waitTicks(1);
            knighted = server.computeOnServer(s -> {
               ServerLevel level = s.overworld();
               Realm.Settlement town = Realm.at(level, bell);
               return Crown.knighted(level, town.realm(), s.getPlayerList().getPlayers().get(0));
            });
         }

         check(knighted, "the player is knighted");
         context.waitTicks(40);
         context.takeScreenshot("wildminds-knighted");
         context.runOnClient(mc -> mc.player.connection.sendCommand("wildminds kingdoms"));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-kingdoms");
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
