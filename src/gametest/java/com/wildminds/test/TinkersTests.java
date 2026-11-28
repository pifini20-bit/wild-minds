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
 * The Tinkers' Construct port: its blocks, items and fluids are registered, its data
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
         HerdTests.check(helper, BuiltInRegistries.BLOCK.containsKey(tc(block)), "block tconstruct:" + block + " is registered");
      }
      for (String item : new String[]{"pickaxe", "sledge_hammer", "seared_brick"}) {
         HerdTests.check(helper, BuiltInRegistries.ITEM.containsKey(tc(item)), "item tconstruct:" + item + " is registered");
      }
      HerdTests.check(helper, BuiltInRegistries.FLUID.containsKey(tc("molten_iron")), "fluid tconstruct:molten_iron is registered");

      Class<?> registry = Class.forName("slimeknights.tconstruct.library.materials.MaterialRegistry");
      int materialCount = ((Collection<?>) registry.getMethod("getMaterials").invoke(null)).size();
      HerdTests.check(helper, materialCount >= 30, "materials loaded from data (" + materialCount + ")");

      Object modifierManager = Class.forName("slimeknights.tconstruct.library.modifiers.ModifierManager").getField("INSTANCE").get(null);
      Object modifiers = modifierManager.getClass().getMethod("getAllValues").invoke(modifierManager);
      long modifierCount = modifiers instanceof Collection<?> c ? c.size() : ((java.util.stream.Stream<?>) modifiers).count();
      HerdTests.check(helper, modifierCount >= 50, "modifiers loaded from data (" + modifierCount + ")");

      long melting = 0;
      for (RecipeHolder<?> recipe : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
         Identifier type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType());
         if (type != null && type.equals(tc("melting"))) melting++;
      }
      HerdTests.check(helper, melting >= 100, "melting recipes loaded (" + melting + ")");

      ServerLevel level = helper.getLevel();
      BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
      Block controller = BuiltInRegistries.BLOCK.getValue(tc("smeltery_controller"));
      level.setBlock(at, controller.defaultBlockState(), 3);
      HerdTests.check(helper, level.getBlockEntity(at) != null, "a placed smeltery controller has its block entity");

      Object pickaxe = BuiltInRegistries.ITEM.getValue(tc("pickaxe"));
      Class<?> modifiable = Class.forName("slimeknights.tconstruct.library.tools.item.IModifiable");
      Method build = Class.forName("slimeknights.tconstruct.library.tools.helper.ToolBuildHandler").getMethod("buildItemRandomMaterials", modifiable, net.minecraft.util.RandomSource.class);
      ItemStack tool = (ItemStack) build.invoke(null, pickaxe, level.getRandom());
      Integer durability = tool.get(DataComponents.MAX_DAMAGE);
      HerdTests.check(helper, durability != null && durability > 0, "a pickaxe built from materials has durability (" + durability + ")");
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

   @GameTest(environment = "wildminds-test:work", maxTicks = 20)
   public void villagerSmithsWorkAtTheSmithingModsBlocks(GameTestHelper helper) {
      java.util.function.Function<String, net.minecraft.world.level.block.state.BlockState> block =
         id -> BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(id)).defaultBlockState();
      for (String id : java.util.List.of("tconstruct:seared_melter", "tconstruct:seared_heater", "immersive_smithing:smiths_forge")) {
         var state = block.apply(id);
         var lit = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
         if (state.hasProperty(lit)) {
            HerdTests.check(helper, !com.wildminds.job.SmithingBlocks.heat(state.setValue(lit, false)), id + " is no fire unlit");
            state = state.setValue(lit, true);
         }
         HerdTests.check(helper, com.wildminds.job.SmithingBlocks.heat(state), id + " counts as a smith's fire");
      }
      for (String id : java.util.List.of("tconstruct:tinkers_anvil", "overgeared:iron_smithing_anvil", "immersive_smithing:smiths_anvil")) {
         HerdTests.check(helper, com.wildminds.job.SmithingBlocks.anvil(block.apply(id)), id + " counts as an anvil");
      }
      HerdTests.check(helper, !com.wildminds.job.SmithingBlocks.anvil(block.apply("minecraft:stone")), "stone is no anvil");
      var cast = com.wildminds.job.Products.product(com.wildminds.job.Products.trade("minecraft:toolsmith"), "ingot_cast");
      HerdTests.check(helper, cast != null && cast.make().get().is(BuiltInRegistries.ITEM.getValue(tc("ingot_cast"))), "a toolsmith makes Tinkers' ingot casts");
      var bricks = com.wildminds.job.Products.product(com.wildminds.job.Products.trade("minecraft:mason"), "seared_bricks");
      HerdTests.check(helper, bricks != null && bricks.make().get().is(BuiltInRegistries.ITEM.getValue(tc("seared_bricks"))), "a mason makes Tinkers' seared bricks");
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 200)
   public void tinkersWorldGenerationIsInTheBiomesAndItsIslandsPlace(GameTestHelper helper) throws Exception {
      var access = helper.getLevel().registryAccess();
      var biomes = access.lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
      java.util.function.BiPredicate<net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>, String> hasFeature = (biome, feature) ->
         biomes.getOrThrow(biome).value().getGenerationSettings().features().stream().flatMap(set -> set.stream())
            .anyMatch(f -> f.unwrapKey().map(k -> k.identifier().equals(tc(feature))).orElse(false));
      HerdTests.check(helper, hasFeature.test(net.minecraft.world.level.biome.Biomes.PLAINS, "earth_geode"), "plains have earth slime geodes");
      HerdTests.check(helper, hasFeature.test(net.minecraft.world.level.biome.Biomes.PLAINS, "sky_geode"), "plains have sky slime geodes");
      HerdTests.check(helper, !hasFeature.test(net.minecraft.world.level.biome.Biomes.OCEAN, "sky_geode"), "oceans have no sky slime geodes");
      HerdTests.check(helper, hasFeature.test(net.minecraft.world.level.biome.Biomes.NETHER_WASTES, "cobalt_ore_small"), "the nether has cobalt ore");
      var skySlime = BuiltInRegistries.ENTITY_TYPE.getValue(tc("sky_slime"));
      HerdTests.check(helper, biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).value().getMobSettings()
         .getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap().stream().anyMatch(spawn -> spawn.value().type() == skySlime), "sky slimes spawn in the plains");
      var structures = access.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
      for (String island : java.util.List.of("earth_slime_island", "sky_slime_island", "clay_island", "blood_island", "end_slime_island")) {
         HerdTests.check(helper, structures.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, tc(island))).isPresent(),
            "structure tconstruct:" + island + " is registered");
      }
      // an earth slime island placed here, as the /place command does
      var server = helper.getLevel().getServer();
      BlockPos at = helper.absolutePos(new BlockPos(1, 40, 1));
      int placed = server.getCommands().getDispatcher().execute("place structure tconstruct:earth_slime_island " + at.getX() + " " + at.getY() + " " + at.getZ(),
         server.createCommandSourceStack().withSuppressedOutput().withLevel(helper.getLevel()));
      HerdTests.check(helper, placed > 0, "an earth slime island places");
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 200)
   public void tinkersGadgetsWork(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      var player = TestPlayers.inLevel(helper, net.minecraft.world.level.GameType.SURVIVAL, 1.5, 2, 1.5);
      // a glow ball thrown at the ground leaves a glow (on the stone the player stands on)
      level.setBlock(helper.absolutePos(new BlockPos(1, 1, 1)), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
      player.setXRot(90);
      ItemStack glowBall = new ItemStack(BuiltInRegistries.ITEM.getValue(tc("glow_ball")), 4);
      player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, glowBall);
      glowBall.use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
      HerdTests.check(helper, glowBall.getCount() == 3, "throwing a glow ball uses one up");
      // a thrown quartz shuriken hurts a zombie in front
      var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(1, 2, 4));
      float health = zombie.getHealth();
      // (aimed at it, and thrown before the pig is on the player's back, where it could be in the way)
      player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, zombie.getEyePosition());
      ItemStack shuriken = new ItemStack(BuiltInRegistries.ITEM.getValue(tc("quartz_shuriken")), 4);
      player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, shuriken);
      shuriken.use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
      // a pig picked up with a piggyback pack rides on the player
      var pig = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.PIG, new BlockPos(2, 2, 1));
      ItemStack pack = new ItemStack(BuiltInRegistries.ITEM.getValue(tc("piggy_backpack")));
      player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pack);
      pack.interactLivingEntity(player, pig, net.minecraft.world.InteractionHand.MAIN_HAND);
      HerdTests.check(helper, pig.getVehicle() != null, "the piggyback pack puts the pig on the player's back (riding " + pig.getVehicle() + ")");
      var glow = BuiltInRegistries.BLOCK.getValue(tc("glow"));
      helper.succeedWhen(() -> {
         HerdTests.check(helper, zombie.getHealth() < health, "the shuriken hurts the zombie (health " + zombie.getHealth() + ")");
         boolean found = false;
         for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-1, 0, -1)), helper.absolutePos(new BlockPos(4, 4, 4)))) {
            if (level.getBlockState(pos).is(glow)) found = true;
         }
         var balls = level.getEntities(BuiltInRegistries.ENTITY_TYPE.getValue(tc("glow_ball")), e -> true);
         HerdTests.check(helper, found, "the glow ball left a glow (balls " + balls.stream().map(e -> e.position().toString()).toList()
            + ", player at " + player.position() + ", origin " + helper.absolutePos(BlockPos.ZERO) + ")");
      });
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
