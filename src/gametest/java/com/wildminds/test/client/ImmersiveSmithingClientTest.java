package com.wildminds.test.client;

import com.otectus.immersivesmithing.block.SmithsAnvilBlock;
import com.otectus.immersivesmithing.block.SmithsForgeBlock;
import com.otectus.immersivesmithing.block.SmithsGrindstoneBlock;
import com.otectus.immersivesmithing.block.SmithsTroughBlock;
import com.otectus.immersivesmithing.blockentity.SmithsAnvilBlockEntity;
import com.otectus.immersivesmithing.blockentity.SmithsForgeBlockEntity;
import com.otectus.immersivesmithing.blockentity.SmithsTroughBlockEntity;
import com.otectus.immersivesmithing.item.SmithingTier;
import com.otectus.immersivesmithing.quality.QualityData;
import com.otectus.immersivesmithing.registry.ModBlocks;
import com.otectus.immersivesmithing.registry.ModItems;
import com.otectus.immersivesmithing.workpiece.WorkpieceCodec;
import com.otectus.immersivesmithing.workpiece.WorkpieceData;
import com.otectus.immersivesmithing.workpiece.WorkpieceState;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Immersive Smithing (ported) at work, staged as its own pack test stages it: a forge with metal and coal, one with lava
 * and a chestplate heating in it, an anvil with a forged sword on it, a trough with water and the grindstone; tongs holding
 * an axe in hand and a graded sword with its quality tooltip.
 */
public class ImmersiveSmithingClientTest implements FabricClientGameTest {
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
         server.runCommand("time set 6000");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("gamerule show_advancement_messages false");
         server.runCommand("kill @e[type=!player]");
         server.runCommand("tp @a 0.5 ~ 0.5 0 15");
         context.waitTicks(20);
         world.getConnection().waitForChunksRender();
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            ServerLevel level = (ServerLevel)p.level();
            BlockPos base = p.blockPosition().offset(0, 0, 4);
            origin = base;
            BlockPos f1 = base.offset(-4, 0, 0);
            level.setBlockAndUpdate(f1, ModBlocks.SMITHS_FORGE.get().defaultBlockState().setValue(SmithsForgeBlock.FACING, Direction.NORTH));
            SmithsForgeBlockEntity forge1 = (SmithsForgeBlockEntity)level.getBlockEntity(f1);
            forge1.insertMetal(new ItemStack(Items.IRON_INGOT, 12), 12, false, null);
            forge1.insertMetal(new ItemStack(Items.IRON_BLOCK, 2), 2, false, null);
            forge1.insertFuel(new ItemStack(Items.COAL, 24), 24, false, null);
            BlockPos f2 = base.offset(-2, 0, 0);
            level.setBlockAndUpdate(f2, ModBlocks.SMITHS_FORGE.get().defaultBlockState().setValue(SmithsForgeBlock.FACING, Direction.NORTH));
            SmithsForgeBlockEntity forge2 = (SmithsForgeBlockEntity)level.getBlockEntity(f2);
            forge2.addLavaBucket(false);
            forge2.acceptWorkpiece(workpiece(Items.IRON_CHESTPLATE, 216, WorkpieceState.FORGED, "chestplate"));
            BlockPos a = base;
            level.setBlockAndUpdate(a, ModBlocks.SMITHS_ANVIL.get().defaultBlockState().setValue(SmithsAnvilBlock.FACING, Direction.EAST));
            ((SmithsAnvilBlockEntity)level.getBlockEntity(a)).setWorkpiece(workpiece(Items.IRON_SWORD, 18, WorkpieceState.FORGED, "sword"));
            BlockPos t = base.offset(2, 0, 0);
            level.setBlockAndUpdate(t, ModBlocks.SMITHS_TROUGH.get().defaultBlockState().setValue(SmithsTroughBlock.FACING, Direction.NORTH));
            SmithsTroughBlockEntity trough = (SmithsTroughBlockEntity)level.getBlockEntity(t);
            trough.addBucket();
            trough.addBucket();
            level.setBlockAndUpdate(base.offset(4, 0, 0), ModBlocks.SMITHS_GRINDSTONE.get().defaultBlockState().setValue(SmithsGrindstoneBlock.FACING, Direction.NORTH));
            ItemStack tongs = new ItemStack(ModItems.tongs(SmithingTier.IRON));
            WorkpieceCodec.setHeld(tongs, workpiece(Items.IRON_AXE, 27, WorkpieceState.SHAPED, "axe"));
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.MAIN_HAND, tongs);
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            new QualityData(94, 82, false).apply(sword);
            p.getInventory().setItem(1, sword);
            p.getInventory().setItem(2, new ItemStack(ModItems.hammer(SmithingTier.IRON)));
            p.getInventory().setItem(3, new ItemStack(ModItems.SMITHS_FORGE.get()));
            p.getInventory().setItem(4, new ItemStack(ModItems.SMITHS_GRINDSTONE.get()));
         });
         server.runCommand("tp @a 0.5 ~1 -1.5 0 30");
         context.waitTicks(60);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(origin)));
         context.waitTicks(20);
         context.takeScreenshot("wildminds-immersive-smithing-stations");
         server.runCommand("tp @a " + (origin.getX() + 0.5) + " " + (origin.getY() + 1) + " " + (origin.getZ() - 1.6) + " 0 50");
         context.waitTicks(10);
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(origin).add(0, 0.6, 0)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-immersive-smithing-anvil");
         context.setScreen(() -> context.computeOnClient(mc -> new InventoryScreen(mc.player)));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-immersive-smithing-items");
         context.setScreen(() -> null);
      }
   }

   private static WorkpieceData workpiece(Item item, int units, WorkpieceState state, String pattern) {
      return new WorkpieceData(new ItemStack(item), Identifier.fromNamespaceAndPath("immersive_smithing", "packtest"),
         Identifier.fromNamespaceAndPath("minecraft", "iron"), units, 60, state == WorkpieceState.SHAPED ? 88 : -1, false, state,
         Identifier.fromNamespaceAndPath("immersive_smithing", pattern));
   }
}
