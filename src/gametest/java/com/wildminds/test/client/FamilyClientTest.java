package com.wildminds.test.client;

import com.wildminds.job.Requests;
import com.wildminds.job.Work;
import com.wildminds.job.Workstations;
import com.wildminds.villager.Families;
import com.wildminds.villager.Meals;
import com.wildminds.villager.People;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

/**
 * Families, meals and requests in play: two good friends wed at the bell with the village gathered round; lunch eaten
 * from the baker's shelf; a smith short of iron nobody brings asks the player, who hands it over in real chat and is
 * paid. Screenshots of each land in the run's screenshots folder.
 */
public class FamilyClientTest implements FabricClientGameTest {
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
         server.runCommand("kill @e[type=!player]");
         server.runCommand("tp @a 0.5 ~ 0.5 0 12");
         context.waitTicks(20);
         world.getConnection().waitForChunksRender();
         // a wedding: two good friends, courted a good while, three neighbours
         int[] ids = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            BlockPos bell = feet.offset(0, 0, 9);
            level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
            Villager a = villager(level, feet.offset(-2, 0, 6));
            Villager b = villager(level, feet.offset(2, 0, 6));
            for (int i = 0; i < 3; i++) {
               villager(level, feet.offset(-4 + i * 4, 0, 12));
            }

            for (Villager[] pair : new Villager[][] {{a, b}, {b, a}}) {
               var m = People.mind(pair[0]);
               m.knowledge().feel(m, pair[1], 0.0F, 0.0F);
               m.knowledge().get(pair[1].getUUID()).befriend(0.8F);
            }

            a.setAttached(Families.FAMILY, Families.of(a).withCourting(b, Families.WED - 120));
            b.setAttached(Families.FAMILY, Families.of(b).withCourting(a, Families.WED - 120));
            return new int[] {a.getId(), b.getId(), bell.getX(), bell.getY(), bell.getZ()};
         });
         BlockPos bell = new BlockPos(ids[2], ids[3], ids[4]);
         boolean vows = false;
         for (int t = 0; t < 900 && !vows; t++) {
            context.waitTicks(1);
            vows = server.computeOnServer(s -> Families.of((Villager)s.overworld().getEntity(ids[0])).spouse().isPresent());
         }

         check(vows, "the two are wed at the bell");
         look(context, Vec3.atCenterOf(bell).add(0.0, 0.5, 0.0));
         context.waitTicks(8);
         context.takeScreenshot("wildminds-wedding");
         // lunch: the baker's shelf, and the village eating
         int baker = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            BlockPos oven = feet.offset(-6, 0, 5);
            level.setBlock(oven, Workstations.BREAD_OVEN.defaultBlockState(), 3);
            Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
            v.snapTo(oven.getX() + 0.5, oven.getY(), oven.getZ() - 1.5, 180.0F, 0.0F);
            v.setVillagerData(v.getVillagerData().withProfession(net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION
               .getOrThrow(Workstations.BAKER)).withLevel(2));
            v.setVillagerXp(20);
            v.setPersistenceRequired();
            level.addFreshEntity(v);
            Work.of(v).stock().put("bread", 8);
            return v.getId();
         });
         server.runCommand("time set 6000");
         boolean eating = false;
         for (int t = 0; t < 400 && !eating; t++) {
            context.waitTicks(1);
            eating = server.computeOnServer(s -> {
               int n = 0;
               for (int id : new int[] {ids[0], ids[1]}) {
                  n += Meals.doing((Villager)s.overworld().getEntity(id)) != null ? 1 : 0;
               }

               return n > 0;
            });
         }

         check(eating, "lunch is eaten");
         int eater = server.computeOnServer(s -> Meals.doing((Villager)s.overworld().getEntity(ids[0])) != null ? ids[0] : ids[1]);
         server.runOnServer(s -> {
            var e = s.overworld().getEntity(eater);
            s.getPlayerList().getPlayers().get(0).teleportTo(e.getX() + 1.5, e.getY(), e.getZ() - 2.0);
         });
         context.waitTicks(2);
         look(context, server.computeOnServer(s -> s.overworld().getEntity(eater).getEyePosition().add(0.0, -0.4, 0.0)));
         context.waitTicks(2);
         context.takeScreenshot("wildminds-lunch");
         int left = server.computeOnServer(s -> Work.of((Villager)s.overworld().getEntity(baker)).stock().getOrDefault("bread", 0));
         check(left < 8, "from the baker's shelf: " + left + " loaves left");
         server.runCommand("time set 3000");
         // a request: a smith short of iron nobody brings
         int smith = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            BlockPos stone = feet.offset(6, 0, 5);
            level.setBlock(stone, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR), 3);
            Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
            v.snapTo(feet.getX() + 3.5, feet.getY(), feet.getZ() + 3.5, 180.0F, 0.0F);
            v.setVillagerData(v.getVillagerData().withProfession(net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION
               .getOrThrow(VillagerProfession.WEAPONSMITH)).withLevel(2));
            v.setVillagerXp(20);
            v.setPersistenceRequired();
            // a name nobody about shares (names come from the UUID; two Ulrics, and the nearer would be handed the iron)
            java.util.Set<String> taken = new java.util.HashSet<>();
            for (Villager o : level.getEntitiesOfClass(com.wildminds.folk.WildFolk.class, new net.minecraft.world.phys.AABB(feet).inflate(96.0))) {
               taken.add(com.wildminds.villager.Names.of(o));
            }

            while (taken.contains(com.wildminds.villager.Names.of(v))) {
               v.setUUID(java.util.UUID.randomUUID());
            }

            level.addFreshEntity(v);
            Work.of(v).orders().add(new Work.Order(java.util.UUID.randomUUID(), "Player0", "iron_sword", 1, 0, 3, 0));
            return v.getId();
         });
         boolean asked = false;
         for (int t = 0; t < 600 && !asked; t++) {
            look(context, smith);
            context.waitTicks(1);
            asked = server.computeOnServer(s -> Requests.of((Villager)s.overworld().getEntity(smith)) != null);
         }

         check(asked, "the smith asks for iron");
         server.runOnServer(s -> {
            Villager v = (Villager)s.overworld().getEntity(smith);
            com.wildminds.net.Speech.force(v, com.wildminds.net.Net.SPEECH, net.minecraft.network.chat.Component.literal(Requests.line(v, Requests.of(v))), 200, 0);
         });
         context.waitTicks(60);
         context.takeScreenshot("wildminds-request");
         server.runCommand("item replace entity @a weapon.mainhand with minecraft:iron_ingot 4");
         for (int t = 0; t < 5; t++) {
            look(context, smith);
            context.waitTicks(1);
         }

         // (called by name: the wedding guests are about, and one may step into the player's sight line)
         String name = server.computeOnServer(s -> com.wildminds.villager.Names.of((Villager)s.overworld().getEntity(smith)));
         context.runOnClient(mc -> mc.player.connection.sendChat(name + ", this is for you!"));
         boolean paid = false;
         for (int t = 0; t < 60 && !paid; t++) {
            look(context, smith);
            context.waitTicks(1);
            paid = context.computeOnClient(mc -> mc.player.getInventory().clearOrCountMatchingItems(st -> st.is(Items.EMERALD), 0,
               mc.player.inventoryMenu.getCraftSlots()) > 0);
         }

         check(paid, "handed the iron in chat, the player is paid");
         context.waitTicks(50);
         context.takeScreenshot("wildminds-request-paid");
      }
   }

   static Villager villager(ServerLevel level, BlockPos at) {
      Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
      v.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180.0F, 0.0F);
      v.setPersistenceRequired();
      level.addFreshEntity(v);
      return v;
   }

   private static void look(ClientGameTestContext context, int id) {
      context.runOnClient(mc -> {
         var e = mc.level.getEntity(id);
         if (e != null) {
            mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, e.getEyePosition());
         }
      });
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
