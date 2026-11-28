package com.wildminds.test.client;

import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

/**
 * The Tinkers' Construct port on the client: its workshop blocks and
 * smeltery parts before the player, its tools and parts in the hotbar and inventory, and its station screens.
 */
public class TinkersClientTest implements FabricClientGameTest {
   private static final List<String> BLOCKS = List.of("crafting_station", "part_builder", "tinker_station", "tinkers_anvil",
         "seared_heater", "seared_melter", "seared_table", "seared_basin", "seared_fuel_tank", "seared_fuel_gauge", "smeltery_controller", "seared_bricks", "slimesteel_block", "knightslime_block", "cinderslime_block");
   private static final List<String> ITEMS = List.of("pickaxe", "sledge_hammer", "mattock", "broad_axe", "sword", "cleaver", "dagger",
         "longbow", "crossbow", "pick_head", "tool_handle", "tool_binding", "large_plate", "repair_kit", "pattern", "ingot_cast",
         "seared_brick", "cobalt_ingot", "slimesteel_ingot", "pig_iron_ingot");
   private static volatile BlockPos origin;
   private static final java.util.Map<EquipmentSlot, ItemStack> armor = new java.util.concurrent.ConcurrentHashMap<>();

   @Override
   public void runTest(ClientGameTestContext context) {
      String only = System.getProperty("wildminds.only");
      if (only != null && !only.contains(this.getClass().getSimpleName()) || !BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath("tconstruct", "pickaxe"))) {
         return;
      }
      context.getInput().resizeWindow(1280, 720);
      try (TestSingleplayerContext world = context.worldBuilder().create()) {
         TestServerContext server = world.getServer();
         server.runCommand("gamerule advance_time false");
         server.runCommand("time set 2500");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("kill @e[type=!player]");
         server.runCommand("gamerule show_advancement_messages false");
         server.runCommand("tp @a 0.5 ~ 0.5 0 15");
         context.waitTicks(20);
         world.getConnection().waitForChunksRender();
         // tools and parts with materials, as Tinkers' creative tabs list them
         List<ItemStack> made = context.computeOnClient(mc -> {
            CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
            List<ItemStack> stacks = new java.util.ArrayList<>();
            for (String tab : List.of("tools", "tool_parts")) {
               var found = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.fromNamespaceAndPath("tconstruct", tab));
               if (found != null) found.getDisplayItems().stream().limit(18).forEach(stack -> stacks.add(stack.copy()));
            }
            // and the first armor piece of each slot, anywhere in Tinkers' tabs
            for (var slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
               BuiltInRegistries.CREATIVE_MODE_TAB.entrySet().stream()
                     .filter(e -> e.getKey().identifier().getNamespace().equals("tconstruct"))
                     .flatMap(e -> e.getValue().getDisplayItems().stream())
                     .filter(stack -> { var eq = stack.get(DataComponents.EQUIPPABLE); return eq != null && eq.slot() == slot; })
                     .findFirst().ifPresent(stack -> armor.put(slot, stack.copy()));
            }
            return stacks;
         });
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel) p.level();
            origin = p.blockPosition();
            for (int i = 0; i < BLOCKS.size(); i++) {
               var block = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("tconstruct", BLOCKS.get(i)));
               level.setBlock(origin.offset(-BLOCKS.size() + 1 + i * 2, 0, 5), block.defaultBlockState(), 3);
            }
            // a pool of molten iron (Tinkers' fluid models) in front of the row
            var molten = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("tconstruct", "molten_iron_fluid"));
            for (int x = -1; x <= 1; x++) {
               level.setBlock(origin.offset(x, -1, 3), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
               level.setBlock(origin.offset(x, 0, 3), molten.defaultBlockState(), 3);
            }
            // molten gold in the melter, fuel tank and gauge (Tinkers' block entity fluid rendering)
            for (String name : List.of("seared_melter", "seared_fuel_tank", "seared_fuel_gauge")) {
               BlockPos pos = origin.offset(-BLOCKS.size() + 1 + BLOCKS.indexOf(name) * 2, 0, 5);
               try {
                  Class.forName("com.wildminds.test.tconstruct.TinkersChecks").getMethod("fillWithMoltenGold", ServerLevel.class, BlockPos.class, int.class)
                        .invoke(null, level, pos, name.equals("seared_melter") ? 1000 : 3000);
               } catch (ReflectiveOperationException e) {
                  throw new RuntimeException(e);
               }
            }
            // an armor stand in Tinkers' armor
            var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, origin.getX() + 2.5, origin.getY(), origin.getZ() + 2.5);
            stand.setYRot(180);
            armor.forEach(stand::setItemSlot);
            level.addFreshEntity(stand);
            p.getInventory().clearContent();
            for (int i = 0; i < ITEMS.size(); i++) {
               var item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("tconstruct", ITEMS.get(i)));
               p.getInventory().setItem(i, new ItemStack(item));
            }
            for (int i = 0; i < Math.min(made.size(), 36); i++) p.getInventory().setItem(i, made.get(i));
         });
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, mc.player.position().add(0.0, 0.0, 5.0)));
         context.waitTicks(30);
         context.takeScreenshot("wildminds-tinkers-blocks");
         // the far end of the row: the slime metal storage blocks (metal and translucent slime layers)
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, mc.player.position().add(BLOCKS.size() - 3, -1.0, 5.0)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-tinkers-storage-blocks");
         // with Jade (-PwithJade): looking at the fuel tank of molten gold, Jade shows Tinkers' tank tooltip
         if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("jade")) {
            BlockPos tank = origin.offset(-BLOCKS.size() + 1 + BLOCKS.indexOf("seared_fuel_tank") * 2, 0, 5);
            server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).teleportTo(tank.getX() + 0.5, tank.getY(), tank.getZ() - 1.5));
            context.waitTicks(5);
            context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(tank)));
            context.waitTicks(20);
            context.takeScreenshot("wildminds-tinkers-jade-tank");
            server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).teleportTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5));
            context.waitTicks(5);
         }
         context.setScreen(() -> context.computeOnClient(mc -> new InventoryScreen(mc.player)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-tinkers-inventory");
         context.setScreen(() -> null);
         for (int i = 0; i < 4; i++) {
            int k = i;
            server.runOnServer(s -> {
               ServerPlayer p = s.getPlayerList().getPlayers().get(0);
               p.closeContainer();
               com.wildminds.test.TestPlayers.use(p, origin.offset(-BLOCKS.size() + 1 + k * 2, 0, 5), ItemStack.EMPTY, false);
            });
            context.waitTicks(10);
            boolean open = context.computeOnClient(mc -> mc.player.containerMenu != mc.player.inventoryMenu);
            if (!open) throw new AssertionError("the " + BLOCKS.get(i) + " opens its screen");
            context.takeScreenshot("wildminds-tinkers-" + BLOCKS.get(i));
            context.runOnClient(mc -> mc.player.closeContainer());
            context.waitTicks(5);
         }
         // Tinkers' book: Materials and You, opened from the hand
         server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
            new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("tconstruct", "materials_and_you")))));
         context.waitTicks(5);
         context.runOnClient(mc -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
         context.waitTicks(20);
         String book = context.computeOnClient(mc -> mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName());
         if (!book.contains("Book")) throw new AssertionError("the book opens its screen (screen " + book + ")");
         context.takeScreenshot("wildminds-tinkers-book");
         // a few pages in (the book screen's own nextPage, by reflection: Mantle's classes are the port's)
         context.runOnClient(mc -> {
            try {
               var next = mc.gui.screen().getClass().getMethod("nextPage");
               for (int i = 0; i < 3; i++) next.invoke(mc.gui.screen());
            } catch (ReflectiveOperationException e) {
               throw new RuntimeException(e);
            }
         });
         context.waitTicks(5);
         context.takeScreenshot("wildminds-tinkers-book-pages");
         context.runOnClient(mc -> mc.gui.setScreen(null));
         context.waitTicks(5);
         // Mantle's client command opens another book (NeoForge client commands under Fabric's)
         context.runOnClient(mc -> mc.player.connection.sendCommand("mantle book open tconstruct:puny_smelting"));
         context.waitTicks(20);
         String commanded = context.computeOnClient(mc -> mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName());
         if (!commanded.contains("Book")) throw new AssertionError("/mantle book open opens Puny Smelting (screen " + commanded + ")");
         context.takeScreenshot("wildminds-tinkers-book-command");
         context.runOnClient(mc -> mc.gui.setScreen(null));
         // with JEI (-PwithJei): Tinkers' recipes in JEI, those of the melter
         if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("jei")) {
            context.waitTicks(5);
            boolean shown = context.computeOnClient(mc -> {
               try {
                  return (Boolean) Class.forName("com.wildminds.test.tconstruct.TinkersJeiChecks").getMethod("showJeiRecipes", ItemStack.class)
                     .invoke(null, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("tconstruct", "seared_melter"))));
               } catch (ReflectiveOperationException e) {
                  throw new RuntimeException(e);
               }
            });
            if (!shown) throw new AssertionError("JEI's runtime reached Tinkers' plugin");
            context.waitTicks(20);
            String screen = context.computeOnClient(mc -> mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName());
            if (!screen.contains("jei")) throw new AssertionError("JEI shows the melter's recipes (screen " + screen + ")");
            context.takeScreenshot("wildminds-tinkers-jei-melting");
            context.runOnClient(mc -> mc.gui.setScreen(null));
         }
      }
   }
}
