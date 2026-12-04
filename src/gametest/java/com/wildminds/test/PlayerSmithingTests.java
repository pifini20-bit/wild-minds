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
         // (the offering in hand first: added to an empty inventory, the sticks would land in the hand's slot and be replaced)
         smith.setItemInHand(InteractionHand.MAIN_HAND, offering);
         smith.getInventory().add(new ItemStack(Items.STICK, 2));
         use(smith, table);
         var billet = smith.getMainHandItem();
         test.assertTrue(billet.is(PlayerSmithing.BILLET), "A rare forging material starts a billet");
         test.assertTrue(billet.getHoverName().getString().toLowerCase(java.util.Locale.ROOT).contains("pickaxe billet"), "Billet names its chosen pattern");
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

   static String model(ServerPlayer smith) {
      return String.valueOf(smith.getMainHandItem().get(DataComponents.ITEM_MODEL));
   }

   static net.minecraft.nbt.CompoundTag data(ServerPlayer smith) {
      return smith.getMainHandItem().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
   }

   /** The billet shows its metal, then its heat; a rushed blow is not clean; quenched once dimming, a temper grade is lost. */
   @GameTest(environment = "wildminds-test:day", maxTicks = 300)
   public void glaiveHeatRhythmAndADimQuench(GameTestHelper test) {
      var level = test.getLevel();
      var table = test.absolutePos(new BlockPos(1, 2, 1));
      var fire = table.east();
      var anvil = table.south();
      var water = anvil.east();
      level.setBlockAndUpdate(table, Blocks.SMITHING_TABLE.defaultBlockState());
      level.setBlockAndUpdate(fire, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
      level.setBlockAndUpdate(anvil.below(), Blocks.STONE.defaultBlockState());
      level.setBlockAndUpdate(anvil, Blocks.ANVIL.defaultBlockState());
      level.setBlockAndUpdate(water, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
      var smith = TestPlayers.inLevel(test, GameType.SURVIVAL, 1, 3, 1, "Glaivesmith");
      smith.setShiftKeyDown(true);
      for (int i = 0; i < 10; i++) {
         smith.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PlayerSmithing.HAMMER));
         use(smith, table);
      }

      smith.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 4));
      smith.getInventory().add(new ItemStack(Items.STICK, 2));
      use(smith, table);
      test.assertTrue(data(smith).getStringOr("pattern", "").equals("glaive"), "A glaive billet: " + data(smith));
      test.assertTrue(model(smith).equals("wildminds:billet_iron"), "A cut billet shows its metal: " + model(smith));
      use(smith, fire);
      test.assertTrue(model(smith).equals("wildminds:hot_billet"), "Heated, it glows: " + model(smith));
      smith.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(PlayerSmithing.HAMMER));
      use(smith, anvil);
      test.runAfterDelay(2, () -> use(smith, anvil));
      test.runAfterDelay(10, () -> use(smith, anvil));
      test.runAfterDelay(30, () -> use(smith, anvil));
      test.runAfterDelay(50, () -> use(smith, anvil));
      test.runAfterDelay(70, () -> {
         use(smith, anvil);
         var data = data(smith);
         test.assertTrue(data.getIntOr("blows", 0) == 5 && data.getIntOr("clean", 0) == 4, "Five blows; too soon is no blow, rushed is not clean: " + data);
         test.assertTrue(model(smith).equals("wildminds:hot_shaped_billet"), "Shaped while bright: a glowing blank: " + model(smith));
      });
      test.runAfterDelay(180, () -> {
         use(smith, water);
         var glaive = smith.getMainHandItem();
         test.assertTrue(glaive.is(Items.IRON_SWORD), "A glaive, forged on a sword's frame: " + glaive);
         test.assertTrue(model(smith).equals("wildminds:glaive_iron"), "The glaive has its own look: " + model(smith));
         test.assertTrue(glaive.getMaxDamage() == new ItemStack(Items.IRON_SWORD).getMaxDamage(),
            "Four clean blows of five would be well tempered; quenched dimming, the grade is lost: " + glaive.getMaxDamage());
         test.succeed();
      });
   }

   /** The Wild Forge's pictures: every form previews as its item; the mythic forms in each metal have their own look. */
   @GameTest(environment = "wildminds-test:day")
   public void theWildForgeShowsEveryForm(GameTestHelper test) {
      var forms = PlayerSmithing.forms();
      test.assertTrue(forms.size() == 13, "Thirteen forms: " + forms.size());
      for (int i = 0; i < forms.size(); i++) {
         for (var metal : java.util.List.of(Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.NETHERITE_INGOT)) {
            var shown = PlayerSmithing.preview(i, metal);
            test.assertTrue(!shown.isEmpty(), forms.get(i).name() + " previews as an item");
            String id = forms.get(i).id();
            if (id.equals("glaive") || id.equals("warhammer") || id.equals("arcane_staff") || id.equals("aegis")) {
               String look = String.valueOf(shown.get(DataComponents.ITEM_MODEL));
               test.assertTrue(look.equals("wildminds:" + id + "_" + PlayerSmithing.material(metal)[3]), "Its own look: " + look);
            }
         }
      }

      test.assertTrue(PlayerSmithing.material(Items.STICK) == null && PlayerSmithing.isMaterial(Items.DIAMOND), "Only metals and gems are forged");
      test.succeed();
   }
}
