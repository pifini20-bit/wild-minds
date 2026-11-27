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
 * Smithing in play: a smithy (part builder, tool station with parts laid on it, casting table with a cast, basin, a
 * lit smith's forge with hot iron on it, a smithing anvil with a piece being shaped), a smeltery with metal molten in it
 * seen from above, and tools of many materials in the hotbar. Screenshots of each land in the run's screenshots folder.
 */
public class SmithingClientTest implements FabricClientGameTest {
   private static volatile BlockPos smeltery;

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
            List<Smithy> row = List.of(Smithy.PART_BUILDER, Smithy.TOOL_STATION, Smithy.CASTING_TABLE, Smithy.CASTING_BASIN, Smithy.FORGE, Smithy.ANVIL);
            for (int i = 0; i < row.size(); i++) {
               level.setBlock(feet.offset(-5 + i * 2, 0, 5), SmithingTests.smithy(row.get(i), Direction.NORTH), 3);
            }

            BlockPos builder = feet.offset(-5, 0, 5);
            BlockPos station = feet.offset(-3, 0, 5);
            BlockPos table = feet.offset(-1, 0, 5);
            BlockPos forge = feet.offset(3, 0, 5);
            BlockPos anvil = feet.offset(5, 0, 5);
            level.setBlock(feet.offset(1, 0, 4), Blocks.WATER_CAULDRON.defaultBlockState()
               .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3), 3);
            SmithingTests.use(p, builder, ItemStack.EMPTY, false);
            SmithingTests.use(p, station, PartItem.of(Part.PICK_HEAD, Material.ROSE_GOLD), false);
            SmithingTests.use(p, station, PartItem.of(Part.TOOL_HANDLE, Material.WOOD), false);
            SmithingTests.use(p, station, PartItem.of(Part.TOOL_BINDING, Material.SLIMESTEEL), false);
            SmithingTests.use(p, table, new ItemStack(Smithing.cast("sword_blade")), false);
            SmithingTests.use(p, forge, new ItemStack(Items.COAL_BLOCK), false);
            SmithingTests.use(p, forge, new ItemStack(Items.IRON_INGOT), false);
            SmithingTests.use(p, forge, new ItemStack(Items.IRON_INGOT), false);
            // tools of many materials, in the hotbar
            List<Material> heads = List.of(Material.IRON, Material.ROSE_GOLD, Material.STEEL, Material.SLIMESTEEL, Material.NETHERITE, Material.COPPER,
               Material.AMETHYST_BRONZE, Material.FLINT, Material.GOLD);
            ToolType[] types = ToolType.values();
            for (int i = 0; i < 9; i++) {
               p.getInventory().setItem(i, Tools.make(types[i % types.length], List.of(heads.get(i), Material.WOOD, heads.get((i + 3) % 9)),
                  level.registryAccess()));
            }
         });
         // the bellows, worked a while
         for (int i = 0; i < 8; i++) {
            server.runOnServer(s -> {
               ServerPlayer p = s.getPlayerList().getPlayers().get(0);
               SmithingTests.use(p, p.blockPosition().offset(3, 0, 5), ItemStack.EMPTY, true);
               p.getInventory().setSelectedSlot(0);
            });
            context.waitTicks(20);
         }

         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, mc.player.position().add(0.0, 0.2, 5.0)));
         context.waitTicks(30);
         context.takeScreenshot("wildminds-smithy");
         // the smeltery, from above
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel)p.level();
            BlockPos c = p.blockPosition().offset(0, 0, 12);
            smeltery = c;
            for (int x = -1; x <= 1; x++) {
               for (int z = -1; z <= 1; z++) {
                  level.setBlock(c.offset(x, 0, z), Smithing.SEARED_BRICKS.defaultBlockState(), 3);
               }
            }

            for (int i = -1; i <= 1; i++) {
               level.setBlock(c.offset(i, 1, 2), Smithing.SEARED_BRICKS.defaultBlockState(), 3);
               level.setBlock(c.offset(-2, 1, i), Smithing.SEARED_BRICKS.defaultBlockState(), 3);
               level.setBlock(c.offset(2, 1, i), Smithing.SEARED_BRICKS.defaultBlockState(), 3);
            }

            level.setBlock(c.offset(-1, 1, -2), SmithingTests.smithy(Smithy.TANK, Direction.NORTH), 3);
            level.setBlock(c.offset(1, 1, -2), SmithingTests.smithy(Smithy.DRAIN, Direction.NORTH), 3);
            BlockPos controller = c.offset(0, 1, -2);
            level.setBlock(controller, SmithingTests.smithy(Smithy.CONTROLLER, Direction.NORTH), 3);
            SmithingTests.use(p, c.offset(-1, 1, -2), new ItemStack(Items.LAVA_BUCKET), false);
            SmithingTests.use(p, controller, new ItemStack(Items.RAW_IRON, 4), false);
            SmithingTests.use(p, controller, new ItemStack(Items.GOLD_INGOT, 3), false);
            SmithingTests.use(p, controller, new ItemStack(Items.COPPER_INGOT, 2), false);
         });
         context.waitTicks(5);
         BlockPos c = smeltery;
         server.runCommand("gamemode creative @a");
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
         });
         server.runCommand("tp @a " + (c.getX() + 0.5) + " " + (c.getY() + 4) + " " + (c.getZ() - 3.5));
         context.waitTicks(200);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(c)));
         context.waitTicks(30);
         context.takeScreenshot("wildminds-smeltery");
      }
   }
}
