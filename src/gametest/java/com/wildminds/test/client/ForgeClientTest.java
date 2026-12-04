package com.wildminds.test.client;

import com.wildminds.job.Workstations;
import com.wildminds.smithing.EngravingAnvil;
import com.wildminds.smithing.PlayerSmithing;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The forge as it looks (the studio's fixed shots, before and after an overhaul): a smithy corner (the workshops'
 * stations, a smithing table, a lit furnace, an anvil, a water cauldron, the engraving anvil), and over it, in item frames,
 * every stage of a billet and the mythic forms forged by the real chain (cut, heat, timed blows, quench); then the
 * Wild Forge screen. Screenshots in the run's screenshots folder.
 */
public class ForgeClientTest implements FabricClientGameTest {
   static final int Y = -60;
   static final int WALL = -6;

   static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void use(ServerPlayer p, BlockPos pos, boolean crouch) {
      p.setShiftKeyDown(crouch);
      UseBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
      p.setShiftKeyDown(false);
   }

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
         server.runCommand("gamerule send_command_feedback false");
         BlockPos table = new BlockPos(3, Y, WALL + 1);
         BlockPos furnace = table.east();
         BlockPos anvil = furnace.east();
         BlockPos water = anvil.east();
         server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            // the smithy: a wall of stone bricks behind, a floor of polished stone, the stations against the wall
            for (int x = -3; x <= 12; x++) {
               for (int y = Y; y <= Y + 4; y++) {
                  level.setBlockAndUpdate(new BlockPos(x, y, WALL), Blocks.STONE_BRICKS.defaultBlockState());
               }

               for (int z = WALL + 1; z <= WALL + 6; z++) {
                  level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
               }
            }

            level.setBlockAndUpdate(table, Blocks.SMITHING_TABLE.defaultBlockState());
            level.setBlockAndUpdate(furnace, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH).setValue(FurnaceBlock.LIT, true));
            level.setBlockAndUpdate(anvil, Blocks.ANVIL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
            level.setBlockAndUpdate(water, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
            level.setBlockAndUpdate(water.east(), EngravingAnvil.BLOCK.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
            var stations = List.of(Workstations.BREAD_OVEN, Workstations.JOINERY_BENCH, Workstations.HONEY_EXTRACTOR, Workstations.ORE_SLUICE,
               Workstations.CHOPPING_BLOCK);
            int[] xs = {-1, 0, 1, 2, 9};
            for (int i = 0; i < stations.size(); i++) {
               var state = stations.get(i).defaultBlockState();
               if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
                  state = state.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
               }

               level.setBlockAndUpdate(new BlockPos(xs[i], Y, WALL + 1), state);
            }

            s.getPlayerList().getPlayers().getFirst().setGameMode(GameType.CREATIVE);
         });
         server.runCommand("tp @a " + (anvil.getX() + 0.5) + " " + Y + " " + (anvil.getZ() + 2.5) + " 180 0");
         context.waitTicks(20);

         // ---- forge every stage, and the four mythic forms, by the real chain
         List<ItemStack> shown = new ArrayList<>();
         String[] forms = {"glaive", "warhammer", "arcane_staff", "aegis"};
         int[] cycles = {10, 1, 1, 1};
         for (int f = 0; f < forms.length; f++) {
            int n = f;
            server.runOnServer(s -> {
               ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
               for (int i = 0; i < cycles[n]; i++) {
                  p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PlayerSmithing.HAMMER));
                  use(p, table, true);
               }

               p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 5));
               p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(PlayerSmithing.HAMMER));
               use(p, table, true);
               if (n == 0) {
                  shown.add(p.getMainHandItem().copy());
               }

               use(p, furnace, true);
               if (n == 0) {
                  shown.add(p.getMainHandItem().copy());
               }
            });
            for (int blow = 0; blow < 8; blow++) {
               context.waitTicks(15);
               server.runOnServer(s -> use(s.getPlayerList().getPlayers().getFirst(), anvil, true));
            }

            if (n == 0) {
               // (the first blank is left to cool a little before it is hung, so the row shows the glow dimming)
               context.waitTicks(50);
            }

            server.runOnServer(s -> {
               ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
               if (n == 0) {
                  shown.add(p.getMainHandItem().copy());
               }

               use(p, water, true);
               check(!p.getMainHandItem().is(PlayerSmithing.BILLET), "the " + forms[n] + " is quenched: " + p.getMainHandItem());
               shown.add(p.getMainHandItem().copy());
               s.overworld().setBlockAndUpdate(water, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
            });
         }

         shown.add(new ItemStack(PlayerSmithing.HAMMER));
         // ---- hung in a row of frames over the stations
         server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < shown.size(); i++) {
               ItemFrame frame = new ItemFrame(level, new BlockPos(i, Y + 2, WALL + 1), Direction.SOUTH);
               frame.setItem(shown.get(i), false);
               level.addFreshEntity(frame);
            }

            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
         });
         server.runCommand("tp @a 4.0 " + (Y + 0.5) + " " + (WALL + 7.0) + " 180 14");
         context.waitTicks(30);
         world.getConnection().waitForChunksRender();
         // (the smithy is the subject: no HUD, hand or block outline over it, and the quench's steam long gone)
         context.runOnClient(mc -> {
            if (!mc.gui.hud.isHidden()) {
               mc.gui.hud.toggle();
            }

            mc.particleEngine.clearParticles();
         });
         context.waitTicks(10);
         context.takeScreenshot("wildminds-forge-smithy");
         server.runCommand("tp @a 4.0 " + (Y + 1.4) + " " + (WALL + 3.6) + " 180 4");
         context.waitTicks(20);
         context.runOnClient(mc -> mc.particleEngine.clearParticles());
         context.waitTicks(1);
         context.takeScreenshot("wildminds-forge-items");
         context.runOnClient(mc -> {
            if (mc.gui.hud.isHidden()) {
               mc.gui.hud.toggle();
            }
         });

         // ---- the Wild Forge screen, holding iron (once the recipe toasts have gone)
         server.runCommand("tp @a " + (table.getX() + 0.5) + " " + Y + " " + (table.getZ() + 2.5) + " 180 30");
         context.waitTicks(140);
         server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 4));
            p.getInventory().add(new ItemStack(Items.STICK, 2));
            use(p, table, false);
         });
         context.waitFor(mc -> mc.gui.screen() != null && mc.gui.screen().getClass().getSimpleName().contains("Smithing"));
         context.waitTicks(5);
         // (the toast that picking up the ingots fires is the game's, not the forge's: cleared so the screen shows whole)
         context.runOnClient(mc -> mc.gui.toastManager().clear());
         context.waitTicks(2);
         context.takeScreenshot("wildminds-forge-screen");
         // (the glaive chosen: a mythic form, large)
         context.runOnClient(mc -> {
            if (mc.gui.screen() instanceof com.wildminds.client.SmithingTableScreen screen) {
               screen.select(9);
            }
         });
         context.runOnClient(mc -> mc.gui.toastManager().clear());
         context.waitTicks(3);
         context.takeScreenshot("wildminds-forge-screen-glaive");
         context.runOnClient(mc -> mc.gui.setScreen(null));
      }
   }
}
