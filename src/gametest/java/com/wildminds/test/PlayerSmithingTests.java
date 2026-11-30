package com.wildminds.test;

import com.wildminds.smithing.PlayerSmithing;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class PlayerSmithingTests {
   private static InteractionResult use(ServerPlayer smith, BlockPos pos) {
      return UseBlockCallback.EVENT.invoker().interact(smith, smith.level(), InteractionHand.MAIN_HAND,
         new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
   }

   @GameTest(environment = "wildminds-test:day")
   public void rareMaterialsMakeNamedBillets(GameTestHelper test) {
      var level = test.getLevel();
      var table = test.absolutePos(new BlockPos(1, 2, 1));
      level.setBlockAndUpdate(table, Blocks.SMITHING_TABLE.defaultBlockState());
      var smith = TestPlayers.inLevel(test, GameType.SURVIVAL, 1, 3, 1, "Starforger");
      smith.setShiftKeyDown(true);

      for (var offering : java.util.List.of(
            new ItemStack(Items.DIAMOND, 4), new ItemStack(Items.NETHERITE_INGOT, 4))) {
         smith.getInventory().add(new ItemStack(Items.STICK, 2));
         smith.setItemInHand(InteractionHand.MAIN_HAND, offering);
         use(smith, table);
         var billet = smith.getMainHandItem();
         test.assertTrue(billet.is(PlayerSmithing.BILLET), "A rare forging material starts a billet");
         test.assertTrue(billet.getHoverName().getString().contains("pickaxe billet"), "Billet names its chosen pattern");
         var data = billet.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
         test.assertTrue(data.contains("forgeName") && data.contains("metal"), "Billet carries its forge identity between stations");
      }
      test.succeed();
   }

   @GameTest(environment = "wildminds-test:day")
   public void chooseAnOriginalGlaiveForm(GameTestHelper test) {
      var level = test.getLevel();
      var table = test.absolutePos(new BlockPos(1, 2, 1));
      level.setBlockAndUpdate(table, Blocks.SMITHING_TABLE.defaultBlockState());
      var smith = TestPlayers.inLevel(test, GameType.SURVIVAL, 1, 3, 1, "Glaivewright");
      smith.setShiftKeyDown(true);
      // Pattern cycling includes the nine traditional forms before the four original forms.
      for (int i = 0; i < 10; i++) {
         smith.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PlayerSmithing.HAMMER));
         use(smith, table);
      }
      smith.getInventory().add(new ItemStack(Items.STICK, 2));
      smith.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 4));
      use(smith, table);
      var billet = smith.getMainHandItem();
      var data = billet.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
      test.assertTrue(billet.is(PlayerSmithing.BILLET) && data.getStringOr("pattern", "").equals("glaive"),
         "A glaive is an original forge form, not a vanilla recipe");
      test.succeed();
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 380)
   public void shapeReheatAndQuenchAPickaxe(GameTestHelper test) {
      var level = test.getLevel();
      var table = test.absolutePos(new BlockPos(1, 2, 1));
      var fire = table.east();
      var anvil = table.south();
      var water = anvil.east();
      level.setBlockAndUpdate(table, Blocks.SMITHING_TABLE.defaultBlockState());
      level.setBlockAndUpdate(fire, Blocks.FURNACE.defaultBlockState());
      level.setBlockAndUpdate(anvil.below(), Blocks.STONE.defaultBlockState());
      level.setBlockAndUpdate(anvil, Blocks.ANVIL.defaultBlockState());
      level.setBlockAndUpdate(water, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
      var smith = TestPlayers.inLevel(test, GameType.SURVIVAL, 1, 3, 1, "Smith");
      smith.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 4));
      test.assertTrue(use(smith, table) == InteractionResult.SUCCESS, "Ordinary use is claimed by the custom forge planner");
      smith.setShiftKeyDown(true);
      smith.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PlayerSmithing.HAMMER));
      use(smith, table);
      smith.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 4));
      use(smith, table);
      test.assertTrue(smith.getMainHandItem().getCount() == 4, "Missing handles cost nothing");
      smith.getInventory().add(new ItemStack(Items.STICK, 2));
      use(smith, table);
      test.assertTrue(smith.getMainHandItem().is(PlayerSmithing.BILLET), "Cut a billet");
      test.assertTrue(CounterTests.count(smith, Items.IRON_INGOT) == 1 && CounterTests.count(smith, Items.STICK) == 0, "Exact material cost");
      use(smith, fire);
      use(smith, anvil);
      level.setBlockAndUpdate(fire, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
      use(smith, fire);
      use(smith, anvil);
      smith.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(PlayerSmithing.HAMMER));
      use(smith, anvil);
      use(smith, anvil);
      test.assertTrue(smith.getOffhandItem().getDamageValue() == 1, "Only a landed blow wears the hammer");
      use(smith, water);
      test.assertTrue(level.getBlockState(water).getValue(LayeredCauldronBlock.LEVEL) == 3, "Early quench preserves water");
      // Simulate a saved billet being handed back before it cools.
      smith.setItemInHand(InteractionHand.MAIN_HAND, smith.getMainHandItem().copy());
      test.runAfterDelay(20, () -> use(smith, anvil));
      test.runAfterDelay(40, () -> use(smith, anvil));
      test.runAfterDelay(60, () -> use(smith, anvil));
      test.runAfterDelay(245, () -> {
         use(smith, water);
         test.assertTrue(smith.getMainHandItem().is(PlayerSmithing.BILLET), "Cold metal cannot be quenched");
         level.setBlockAndUpdate(fire, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
         use(smith, fire);
         use(smith, water);
         test.assertTrue(smith.getOffhandItem().getDamageValue() == 4, "Four deliberate strikes");
         var pick = smith.getMainHandItem();
         test.assertTrue(pick.is(Items.IRON_PICKAXE), "Reheated work keeps its blows");
         test.assertTrue(pick.getMaxDamage() == Math.round(new ItemStack(Items.IRON_PICKAXE).getMaxDamage() * 1.35F), "Clean blows earn master temper");
         test.assertTrue(pick.get(DataComponents.LORE).lines().getFirst().getString().contains("Smith"), "Named maker");
         test.assertTrue(level.getBlockState(water).getValue(LayeredCauldronBlock.LEVEL) == 2, "Quenching consumes one water level");
         test.succeed();
      });
   }
}
