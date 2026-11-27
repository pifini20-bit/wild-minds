package com.wildminds.test.client;

import com.wildminds.test.SmithingTests;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * The ported mods in play: every block of a ported namespace in a row before the player, its items in the inventory, and
 * its screens opened; a fresh world for each namespace in -Dwildminds.port (default: overgeared,immersive_smithing).
 */
public class PortsClientTest implements FabricClientGameTest {
   private static volatile BlockPos origin;

   @Override
   public void runTest(ClientGameTestContext context) {
      String only = System.getProperty("wildminds.only");
      if (only != null && !only.contains(this.getClass().getSimpleName())) {
         return;
      }

      for (String ns : System.getProperty("wildminds.port", "overgeared,immersive_smithing").split(",")) {
         this.port(context, ns);
      }
   }

   private void port(ClientGameTestContext context, String ns) {
      context.getInput().resizeWindow(1280, 720);
      try (TestSingleplayerContext world = context.worldBuilder().create()) {
         TestServerContext server = world.getServer();
         server.runCommand("gamerule advance_time false");
         server.runCommand("time set 2500");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("kill @e[type=!player]");
         server.runCommand("effect give @a fire_resistance infinite 0 true");
         server.runCommand("gamerule show_advancement_messages false");
         server.runCommand("tp @a 0.5 ~ 0.5 0 15");
         context.waitTicks(20);
         world.getConnection().waitForChunksRender();
         List<Block> blocks = BuiltInRegistries.BLOCK.stream().filter(b -> BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals(ns)).toList();
         List<Item> items = BuiltInRegistries.ITEM.stream().filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(ns)).toList();
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel)p.level();
            origin = p.blockPosition();
            for (int i = 0; i < blocks.size(); i++) {
               level.setBlock(origin.offset(-blocks.size() + 1 + i * 2, 0, 5 + i / 12 * 2), blocks.get(i).defaultBlockState(), 3);
            }

            p.getInventory().clearContent();
            for (int i = 0; i < Math.min(36, items.size()); i++) {
               p.getInventory().setItem(i, new ItemStack(items.get(i)));
            }
         });
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, mc.player.position().add(0.0, 0.0, 5.0)));
         context.waitTicks(30);
         context.takeScreenshot("wildminds-port-" + ns + "-blocks");
         context.setScreen(() -> context.computeOnClient(mc -> new InventoryScreen(mc.player)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-port-" + ns + "-inventory");
         context.setScreen(() -> null);
         // each block's screen, where it has one
         for (int i = 0; i < blocks.size(); i++) {
            int k = i;
            server.runOnServer(s -> {
               ServerPlayer p = s.getPlayerList().getPlayers().get(0);
               p.closeContainer();
               SmithingTests.use(p, origin.offset(-blocks.size() + 1 + k * 2, 0, 5 + k / 12 * 2), ItemStack.EMPTY, false);
            });
            context.waitTicks(10);
            boolean open = context.computeOnClient(mc -> mc.player.containerMenu != mc.player.inventoryMenu);
            if (open) {
               context.takeScreenshot("wildminds-port-" + ns + "-" + BuiltInRegistries.BLOCK.getKey(blocks.get(i)).getPath());
               context.runOnClient(mc -> mc.player.closeContainer());
               context.waitTicks(5);
            }
         }
      }
   }
}
