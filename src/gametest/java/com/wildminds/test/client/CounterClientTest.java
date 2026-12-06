package com.wildminds.test.client;

import com.wildminds.Config;
import com.wildminds.client.CounterScreen;
import com.wildminds.net.CounterNet;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * The workshop counter in play: a toolsmith right-clicked opens its counter (not the game's trades window); a pickaxe
 * chosen in iron shows its price, time, materials and steps, and in diamond, greyed, the level it takes; two iron
 * pickaxes ordered, the counter lights each step as the smith works it, and the smith is seen at its stations (a furnace,
 * an anvil and water by its smithing table: it walks to each, holding the iron, then the pickaxe); they are collected at
 * the counter; a sneaking right-click opens the classic trades.
 * Screenshots of each land in the run's screenshots folder.
 */
public class CounterClientTest implements FabricClientGameTest {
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
         Config.get.jobs.speed = 2.0;
         int smith = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos feet = s.getPlayerList().getPlayers().get(0).blockPosition();
            level.setBlock(feet.offset(1, 0, 4), Blocks.SMITHING_TABLE.defaultBlockState(), 3);
            // a smithy: a furnace for the heat, an anvil, and water to quench in
            level.setBlock(feet.offset(3, 0, 5), Blocks.FURNACE.defaultBlockState(), 3);
            level.setBlock(feet.offset(-2, 0, 5), Blocks.ANVIL.defaultBlockState(), 3);
            level.setBlock(feet.offset(-1, 0, 6), Blocks.WATER_CAULDRON.defaultBlockState()
               .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3), 3);
            Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
            v.snapTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 3.0, 180.0F, 0.0F);
            v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(VillagerProfession.TOOLSMITH)).withLevel(3));
            v.setVillagerXp(80);
            v.setPersistenceRequired();
            level.addFreshEntity(v);
            v.refreshBrain(level);
            return v.getId();
         });
         server.runCommand("give @a minecraft:emerald 40");
         server.runCommand("give @a minecraft:netherite_ingot 1");
         context.waitTicks(40);
         // right-clicked: its counter opens (stepping up to it first: in its smithy it goes from station to station)
         boolean open = false;
         for (int tries = 0; tries < 6 && !open; tries++) {
            server.runOnServer(s -> {
               var v = s.overworld().getEntity(smith);
               s.getPlayerList().getPlayers().get(0).teleportTo(v.getX(), v.getY(), v.getZ() - 1.8);
            });
            for (int t = 0; t < 4; t++) {
               look(context, smith);
               context.waitTicks(1);
            }

            context.getInput().pressKey(o -> o.keyUse);
            for (int t = 0; t < 20 && !open; t++) {
               context.waitTicks(1);
               open = context.computeOnClient(mc -> mc.gui.screen() instanceof CounterScreen s && s.liveState() != null);
            }
         }

         check(open, "right-clicking the toolsmith opens its counter");
         context.runOnClient(mc -> ((CounterScreen)mc.gui.screen()).choose("pickaxe", "iron", 1));
         context.waitTicks(3);
         check(context.computeOnClient(mc -> ((CounterScreen)mc.gui.screen()).canOrder()), "an iron pickaxe can be ordered");
         context.takeScreenshot("wildminds-counter");
         context.runOnClient(mc -> ((CounterScreen)mc.gui.screen()).choose("pickaxe", "diamond", 1));
         context.waitTicks(3);
         check(!context.computeOnClient(mc -> ((CounterScreen)mc.gui.screen()).canOrder()), "a diamond pickaxe is beyond a journeyman");
         context.takeScreenshot("wildminds-counter-locked");
         // the options: a master's care, an enchantment, an engraving; then the details with them
         context.runOnClient(mc -> {
            CounterScreen s = (CounterScreen)mc.gui.screen();
            s.choose("pickaxe", "iron", 1);
            s.chooseExtras(false, 2, 1, -1, "Ada");
         });
         context.waitTicks(3);
         context.takeScreenshot("wildminds-counter-options");
         context.runOnClient(mc -> ((CounterScreen)mc.gui.screen()).showDetails());
         context.waitTicks(3);
         context.takeScreenshot("wildminds-counter-extras");
         context.runOnClient(mc -> {
            CounterScreen s = (CounterScreen)mc.gui.screen();
            s.chooseExtras(false, 1, 0, -1, "");
            s.showDetails();
         });
         // two iron pickaxes ordered: each step lit as it is worked
         context.runOnClient(mc -> {
            CounterScreen s = (CounterScreen)mc.gui.screen();
            s.choose("pickaxe", "iron", 2);
            s.placeOrder();
         });
         boolean second = false;
         for (int t = 0; t < 600 && !second; t++) {
            context.waitTicks(1);
            second = context.computeOnClient(mc -> {
               CounterNet.Live l = mc.gui.screen() instanceof CounterScreen s ? s.liveState() : null;
               return l != null && l.jobs().stream().anyMatch(j -> j.mine() && j.stage() >= 1);
            });
         }

         check(second, "the counter shows the order being made, step by step");
         context.takeScreenshot("wildminds-counter-making");
         // the smith at its stations: wait for it to be at the anvil
         context.runOnClient(mc -> mc.gui.setScreen(null));
         for (int t = 0; t < 600; t++) {
            boolean anvil = server.computeOnServer(s -> {
               String doing = com.wildminds.job.Workshop.doing((Villager)s.overworld().getEntity(smith));
               return doing != null && doing.contains("drawing out the head") && !doing.contains("(no");
            });
            if (anvil) {
               break;
            }

            context.waitTicks(1);
         }

         server.runCommand("tp @a 0.5 ~ 0.5");
         java.util.Set<String> seen = new java.util.HashSet<>();
         for (int t = 0; t < 25; t++) {
            seen.add(server.computeOnServer(s -> BuiltInRegistries.ITEM.getKey(((Villager)s.overworld().getEntity(smith)).getMainHandItem().getItem())
               .getPath()));
            context.runOnClient(mc -> {
               var e = mc.level.getEntity(smith);
               if (e != null) {
                  mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, e.position().add(0.0, 0.4, 1.0));
               }
            });
            context.waitTicks(1);
         }

         context.takeScreenshot("wildminds-counter-forge");
         check(seen.contains("iron_ingot") || seen.contains("iron_pickaxe"), "the smith holds the iron or the pickaxe at its work: " + seen);
         String where = server.computeOnServer(s -> com.wildminds.job.Workshop.doing((Villager)s.overworld().getEntity(smith)));
         check(where != null && !where.contains("(no"), "in a smithy it works at the stations, not making do: " + where);
         // its counter again (from the server: the smith may be off at its anvil, beyond a right-click's reach)
         server.runCommand("tp @a 0.5 ~ 0.5 0 12");
         server.runOnServer(s -> com.wildminds.job.Counter.open(s.getPlayerList().getPlayers().get(0), (Villager)s.overworld().getEntity(smith)));
         boolean ready = false;
         for (int t = 0; t < 1500 && !ready; t++) {
            context.waitTicks(1);
            ready = context.computeOnClient(mc -> {
               CounterNet.Live l = mc.gui.screen() instanceof CounterScreen s ? s.liveState() : null;
               return l != null && l.jobs().stream().anyMatch(j -> j.mine() && j.ready());
            });
         }

         check(ready, "the order is made");
         context.waitTicks(3);
         context.takeScreenshot("wildminds-counter-ready");
         context.runOnClient(mc -> ((CounterScreen)mc.gui.screen()).collectOrders());
         boolean got = false;
         for (int t = 0; t < 40 && !got; t++) {
            context.waitTicks(1);
            got = context.computeOnClient(mc -> mc.player.getInventory().clearOrCountMatchingItems(st -> st.is(Items.IRON_PICKAXE), 0,
               mc.player.inventoryMenu.getCraftSlots()) == 2);
         }

         check(got, "two iron pickaxes collected at the counter");
         context.waitTicks(5);
         context.takeScreenshot("wildminds-counter-collected");
         // sneaking: the classic trades
         context.runOnClient(mc -> mc.gui.setScreen(null));
         context.waitTicks(5);
         server.runOnServer(s -> {
            var v = s.overworld().getEntity(smith);
            s.getPlayerList().getPlayers().get(0).teleportTo(v.getX(), v.getY(), v.getZ() - 1.8);
         });
         context.waitTicks(3);
         look(context, smith);
         context.getInput().holdShift();
         context.waitTicks(2);
         look(context, smith);
         context.getInput().pressKey(o -> o.keyUse);
         boolean classic = false;
         for (int t = 0; t < 40 && !classic; t++) {
            context.waitTicks(1);
            classic = context.computeOnClient(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen);
         }

         context.getInput().releaseShift();
         check(classic, "a sneaking right-click opens the classic trades");
         context.takeScreenshot("wildminds-counter-classic");
         context.runOnClient(mc -> mc.gui.setScreen(null));
         Config.get.jobs.speed = 1.0;
      }
   }

   private static void look(ClientGameTestContext context, int id) {
      context.runOnClient(mc -> {
         var e = mc.level.getEntity(id);
         if (e != null) {
            mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, e.getEyePosition().add(0.0, -0.4, 0.0));
         }
      });
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }
}
