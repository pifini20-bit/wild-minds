package com.wildminds.test;

import java.lang.reflect.Method;
import java.util.Collection;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;

/**
 * The Tinkers' Construct port (built with -Ptconstruct): its blocks, items and fluids are registered, its data
 * (materials, modifiers, melting recipes) loads, a smeltery controller gets its block entity, and a pickaxe built from
 * materials has durability. Without the port in the build the checks are skipped. The port's classes are reached by
 * reflection so this compiles in both builds.
 */
public class TinkersTests {
   static Identifier tc(String path) {
      return Identifier.fromNamespaceAndPath("tconstruct", path);
   }

   static boolean ported() {
      return BuiltInRegistries.ITEM.containsKey(tc("pickaxe"));
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 40)
   public void tinkersRegistersItsContentAndLoadsItsData(GameTestHelper helper) throws Exception {
      if (!ported()) {
         helper.succeed();
         return;
      }
      for (String block : new String[]{"smeltery_controller", "seared_melter", "seared_heater", "foundry_controller", "part_builder", "tinker_station"}) {
         SmithingTests.check(helper, BuiltInRegistries.BLOCK.containsKey(tc(block)), "block tconstruct:" + block + " is registered");
      }
      for (String item : new String[]{"pickaxe", "sledge_hammer", "seared_brick"}) {
         SmithingTests.check(helper, BuiltInRegistries.ITEM.containsKey(tc(item)), "item tconstruct:" + item + " is registered");
      }
      SmithingTests.check(helper, BuiltInRegistries.FLUID.containsKey(tc("molten_iron")), "fluid tconstruct:molten_iron is registered");

      Class<?> registry = Class.forName("slimeknights.tconstruct.library.materials.MaterialRegistry");
      int materialCount = ((Collection<?>) registry.getMethod("getMaterials").invoke(null)).size();
      SmithingTests.check(helper, materialCount >= 30, "materials loaded from data (" + materialCount + ")");

      Object modifierManager = Class.forName("slimeknights.tconstruct.library.modifiers.ModifierManager").getField("INSTANCE").get(null);
      Object modifiers = modifierManager.getClass().getMethod("getAllValues").invoke(modifierManager);
      long modifierCount = modifiers instanceof Collection<?> c ? c.size() : ((java.util.stream.Stream<?>) modifiers).count();
      SmithingTests.check(helper, modifierCount >= 50, "modifiers loaded from data (" + modifierCount + ")");

      long melting = 0;
      for (RecipeHolder<?> recipe : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
         Identifier type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType());
         if (type != null && type.equals(tc("melting"))) melting++;
      }
      SmithingTests.check(helper, melting >= 100, "melting recipes loaded (" + melting + ")");

      ServerLevel level = helper.getLevel();
      BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
      Block controller = BuiltInRegistries.BLOCK.getValue(tc("smeltery_controller"));
      level.setBlock(at, controller.defaultBlockState(), 3);
      SmithingTests.check(helper, level.getBlockEntity(at) != null, "a placed smeltery controller has its block entity");

      Object pickaxe = BuiltInRegistries.ITEM.getValue(tc("pickaxe"));
      Class<?> modifiable = Class.forName("slimeknights.tconstruct.library.tools.item.IModifiable");
      Method build = Class.forName("slimeknights.tconstruct.library.tools.helper.ToolBuildHandler").getMethod("buildItemRandomMaterials", modifiable, net.minecraft.util.RandomSource.class);
      ItemStack tool = (ItemStack) build.invoke(null, pickaxe, level.getRandom());
      Integer durability = tool.get(DataComponents.MAX_DAMAGE);
      SmithingTests.check(helper, durability != null && durability > 0, "a pickaxe built from materials has durability (" + durability + ")");
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 1200)
   public void aTinkersMelterOverAHeaterMeltsIron(GameTestHelper helper) throws Exception {
      if (!ported()) {
         helper.succeed();
         return;
      }
      checks("melterMeltsIron", helper);
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 1800)
   public void aTinkersFaucetPoursMoltenIronIntoAnIngotCast(GameTestHelper helper) throws Exception {
      if (!ported()) {
         helper.succeed();
         return;
      }
      checks("faucetCastsAnIngot", helper);
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 40)
   public void aTinkerStationBuildsAnIronPickaxe(GameTestHelper helper) throws Exception {
      if (!ported()) {
         helper.succeed();
         return;
      }
      checks("stationBuildsAPickaxe", helper);
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 40)
   public void aTinkersPickaxeMinesStoneFasterThanAHand(GameTestHelper helper) throws Exception {
      if (!ported()) {
         helper.succeed();
         return;
      }
      checks("pickaxeMinesStone", helper);
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 100)
   public void aTinkersPickaxeHurtsAndKillsAZombie(GameTestHelper helper) throws Exception {
      if (!ported()) {
         helper.succeed();
         return;
      }
      checks("pickaxeFightsAZombie", helper);
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 20)
   public void tinkersBrewingRecipesWorkInVanillaBrewing(GameTestHelper helper) throws Exception {
      if (!ported()) {
         helper.succeed();
         return;
      }
      checks("brewsASplashBottle", helper);
   }

   /** Runs a check from src/gametest-tconstruct (compiled only with the port). */
   static void checks(String name, GameTestHelper helper) throws Exception {
      try {
         Class.forName("com.wildminds.test.tconstruct.TinkersChecks").getMethod(name, GameTestHelper.class).invoke(null, helper);
      } catch (java.lang.reflect.InvocationTargetException e) {
         if (e.getCause() instanceof RuntimeException r) throw r;
         throw e;
      }
   }
}
