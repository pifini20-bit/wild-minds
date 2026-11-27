package com.wildminds.test.client;

import com.wildminds.smithing.Material;
import com.wildminds.smithing.Part;
import com.wildminds.smithing.PartItem;
import com.wildminds.smithing.Smithing;
import com.wildminds.smithing.Smithy;
import com.wildminds.smithing.ToolType;
import com.wildminds.smithing.Tools;
import com.wildminds.test.SmithingTests;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Smithing in play: a smithy (part builder, tool station, tool forge, casting table and basin, tank, a lit smith's forge
 * with hot iron on it, a smithing anvil), tools of many materials in the hotbar; each smithing screen opened (the part
 * builder, the tool station with parts laid in it, the tool forge, the smeltery); and a smeltery with seared glass walls,
 * metal molten in it, poured through a faucet into a cast. Screenshots of each land in the run's screenshots folder.
 */
public class SmithingClientTest implements FabricClientGameTest {
   private static volatile BlockPos smeltery;
   private static volatile BlockPos origin;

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
         server.runCommand("tp @a 0.5 ~ 0.5 0 15");
         context.waitTicks(20);
         world.getConnection().waitForChunksRender();
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel)p.level();
            BlockPos feet = p.blockPosition();
            origin = feet;
            List<Smithy> row = List.of(Smithy.PART_BUILDER, Smithy.TOOL_STATION, Smithy.TOOL_FORGE, Smithy.CASTING_TABLE, Smithy.CASTING_BASIN,
               Smithy.TANK, Smithy.FORGE, Smithy.ANVIL);
            for (int i = 0; i < row.size(); i++) {
               level.setBlock(feet.offset(-7 + i * 2, 0, 5), SmithingTests.smithy(row.get(i), Direction.NORTH), 3);
            }

            SmithingTests.use(p, feet.offset(-1, 0, 5), new ItemStack(Smithing.cast("pick_head")), false);
            // two armour stands in plate armour (rose gold and iron; steel and amethyst bronze)
            for (int k = 0; k < 2; k++) {
               var stand = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
               stand.snapTo(feet.getX() + (k == 0 ? -1.5 : 2.5), feet.getY(), feet.getZ() + 4.5, 180.0F, 0.0F);
               Material plate = k == 0 ? Material.ROSE_GOLD : Material.STEEL;
               Material maille = k == 0 ? Material.IRON : Material.AMETHYST_BRONZE;
               ToolType[] pieces = {ToolType.HELMET, ToolType.CHESTPLATE, ToolType.LEGGINGS, ToolType.BOOTS};
               for (ToolType t : pieces) {
                  stand.setItemSlot(t.slot(), Tools.make(t, List.of(plate, maille), level.registryAccess()));
               }

               level.addFreshEntity(stand);
            }

            // a pool of molten gold, poured out of a bucket, in a hollow before them
            for (int x = -2; x <= 2; x++) {
               level.setBlock(feet.offset(x, -1, 3), Smithing.liquid(com.wildminds.smithing.Molten.GOLD).defaultBlockState(), 3);
            }
            SmithingTests.use(p, feet.offset(3, 0, 5), new ItemStack(Items.LAVA_BUCKET), false);
            SmithingTests.use(p, feet.offset(3, 0, 5), new ItemStack(Items.LAVA_BUCKET), false);
            SmithingTests.use(p, feet.offset(5, 0, 5), new ItemStack(Items.COAL_BLOCK), false);
            SmithingTests.use(p, feet.offset(5, 0, 5), new ItemStack(Items.IRON_INGOT), false);
            SmithingTests.use(p, feet.offset(5, 0, 5), new ItemStack(Items.IRON_INGOT), false);
            // tools of many materials, in the hotbar
            List<Material> heads = List.of(Material.IRON, Material.ROSE_GOLD, Material.STEEL, Material.SLIMESTEEL, Material.NETHERITE,
               Material.COPPER, Material.AMETHYST_BRONZE, Material.HEPATIZON, Material.GOLD, Material.PIG_IRON, Material.FLINT);
            List<Material> others = List.of(Material.WOOD, Material.BONE, Material.IRON, Material.WOOD, Material.STEEL, Material.WOOD);
            ToolType[] types = ToolType.values();
            for (int i = 0; i < 9; i++) {
               ToolType t = types[i];
               List<Material> mats = new java.util.ArrayList<>();
               for (int k = 0; k < t.parts.size(); k++) {
                  mats.add(t.parts.get(k).role == Part.Role.HEAD ? heads.get((i + k) % heads.size()) : others.get((i + k) % others.size()));
               }

               p.getInventory().setItem(i, Tools.make(t, mats, level.registryAccess()));
            }

            p.getInventory().setItem(9, new ItemStack(Smithing.BLANK_PATTERN, 16));
            p.getInventory().setItem(10, new ItemStack(Items.OAK_PLANKS, 32));
            p.getInventory().setItem(11, new ItemStack(Smithing.bucket(com.wildminds.smithing.Molten.ROSE_GOLD)));
         });
         for (int i = 0; i < 8; i++) {
            server.runOnServer(s -> {
               ServerPlayer p = s.getPlayerList().getPlayers().get(0);
               SmithingTests.use(p, origin.offset(5, 0, 5), ItemStack.EMPTY, true);
               p.getInventory().setSelectedSlot(0);
            });
            context.waitTicks(20);
         }

         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, mc.player.position().add(0.0, 0.0, 5.0)));
         context.waitTicks(30);
         context.takeScreenshot("wildminds-smithy");
         // the part builder, opened, a pattern and planks in it, a pick head chosen
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            SmithingTests.use(p, origin.offset(-7, 0, 5), ItemStack.EMPTY, false);
            p.containerMenu.getSlot(0).setByPlayer(new ItemStack(Smithing.BLANK_PATTERN, 4));
            p.containerMenu.getSlot(1).setByPlayer(new ItemStack(Items.OAK_PLANKS, 12));
            p.containerMenu.clickMenuButton(p, Part.PICK_HEAD.ordinal());
            p.containerMenu.broadcastChanges();
         });
         context.waitTicks(10);
         context.takeScreenshot("wildminds-part-builder");
         context.runOnClient(mc -> mc.player.closeContainer());
         context.waitTicks(5);
         // the tool station, a pickaxe's parts laid in it
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            SmithingTests.use(p, origin.offset(-5, 0, 5), ItemStack.EMPTY, false);
            p.containerMenu.getSlot(0).setByPlayer(PartItem.of(Part.PICK_HEAD, Material.ROSE_GOLD));
            p.containerMenu.getSlot(1).setByPlayer(PartItem.of(Part.TOOL_HANDLE, Material.WOOD));
            p.containerMenu.getSlot(2).setByPlayer(PartItem.of(Part.TOOL_BINDING, Material.SLIMESTEEL));
            p.containerMenu.broadcastChanges();
         });
         context.waitTicks(10);
         context.takeScreenshot("wildminds-tool-station");
         context.runOnClient(mc -> mc.player.closeContainer());
         context.waitTicks(5);
         // the tool forge, a sledge hammer's layout shown
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            SmithingTests.use(p, origin.offset(-3, 0, 5), ItemStack.EMPTY, false);
            p.containerMenu.clickMenuButton(p, ToolType.SLEDGE_HAMMER.ordinal());
            p.containerMenu.getSlot(0).setByPlayer(PartItem.of(Part.HAMMER_HEAD, Material.STEEL));
            p.containerMenu.broadcastChanges();
         });
         context.waitTicks(10);
         context.takeScreenshot("wildminds-tool-forge");
         context.runOnClient(mc -> mc.player.closeContainer());
         context.waitTicks(5);
         // a smeltery with seared glass walls, metal molten in it, poured through a faucet into a cast
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel)p.level();
            BlockPos c = origin.offset(0, 0, 13);
            smeltery = c;
            for (int x = -1; x <= 1; x++) {
               for (int z = -1; z <= 1; z++) {
                  level.setBlock(c.offset(x, 0, z), Smithing.SEARED_STONE.defaultBlockState(), 3);
               }
            }

            for (int y = 1; y <= 2; y++) {
               for (int i = -1; i <= 1; i++) {
                  level.setBlock(c.offset(i, y, 2), Smithing.SEARED_BRICKS.defaultBlockState(), 3);
                  level.setBlock(c.offset(-2, y, i), (i == 0 ? Smithing.SEARED_GLASS : Smithing.SEARED_BRICKS).defaultBlockState(), 3);
                  level.setBlock(c.offset(2, y, i), Smithing.SEARED_BRICKS.defaultBlockState(), 3);
                  level.setBlock(c.offset(i, y, -2), (i == 0 && y == 2 ? Smithing.SEARED_GLASS : Smithing.SEARED_BRICKS).defaultBlockState(), 3);
               }
            }

            level.setBlock(c.offset(-1, 1, -2), SmithingTests.smithy(Smithy.TANK, Direction.NORTH), 3);
            level.setBlock(c.offset(1, 1, -2), SmithingTests.smithy(Smithy.DRAIN, Direction.NORTH), 3);
            level.setBlock(c.offset(1, 1, -3), SmithingTests.smithy(Smithy.FAUCET, Direction.NORTH), 3);
            level.setBlock(c.offset(1, 0, -3), SmithingTests.smithy(Smithy.CASTING_TABLE, Direction.NORTH), 3);
            BlockPos controller = c.offset(0, 1, -2);
            level.setBlock(controller, SmithingTests.smithy(Smithy.CONTROLLER, Direction.NORTH), 3);
            SmithingTests.use(p, c.offset(-1, 1, -2), new ItemStack(Items.LAVA_BUCKET), false);
            SmithingTests.use(p, c.offset(-1, 1, -2), new ItemStack(Items.LAVA_BUCKET), false);
            SmithingTests.use(p, controller, new ItemStack(Items.RAW_IRON, 6), false);
            SmithingTests.use(p, controller, new ItemStack(Items.GOLD_INGOT, 4), false);
            SmithingTests.use(p, controller, new ItemStack(Items.COPPER_INGOT, 4), false);
            SmithingTests.use(p, controller, new ItemStack(Items.SLIME_BALL, 2), false);
         });
         context.waitTicks(220);
         BlockPos c = smeltery;
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            SmithingTests.use(p, c.offset(1, 0, -3), new ItemStack(Smithing.cast("pick_head")), false);
            SmithingTests.use(p, c.offset(1, 1, -3), ItemStack.EMPTY, false);
         });
         server.runCommand("gamemode creative @a");
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
         });
         server.runCommand("tp @a " + (c.getX() + 3.5) + " " + (c.getY() + 3) + " " + (c.getZ() - 5.5));
         context.waitTicks(8);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(c.offset(0, 0, -1))));
         context.waitTicks(4);
         context.takeScreenshot("wildminds-smeltery-pouring");
         context.waitTicks(60);
         server.runCommand("tp @a " + (c.getX() + 0.5) + " " + (c.getY() + 5) + " " + (c.getZ() - 3.5));
         context.waitTicks(20);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(c)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-smeltery");
         // and its screen
         server.runOnServer(s -> SmithingTests.use(s.getPlayerList().getPlayers().get(0), c.offset(0, 1, -2), ItemStack.EMPTY, false));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-smeltery-screen");
         context.runOnClient(mc -> mc.player.closeContainer());
         context.waitTicks(5);
      }
   }
}
