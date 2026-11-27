package com.wildminds.test.tconstruct;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.entity.HeaterBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;

/**
 * Game test checks that use the Tinkers' Construct port's classes directly. Compiled only with -Ptconstruct
 * (src/gametest-tconstruct), and called from {@code TinkersTests} by reflection so the default build needs none of it.
 */
public final class TinkersChecks {
    /** A melter over a heater burning coal melts an iron ingot into molten iron. */
    public static void melterMeltsIron(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos heaterPos = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos melterPos = heaterPos.above();
        level.setBlock(heaterPos, TinkerSmeltery.searedHeater.get().defaultBlockState(), 3);
        level.setBlock(melterPos, TinkerSmeltery.searedMelter.get().defaultBlockState(), 3);
        HeaterBlockEntity heater = (HeaterBlockEntity) level.getBlockEntity(heaterPos);
        MelterBlockEntity melter = (MelterBlockEntity) level.getBlockEntity(melterPos);
        helper.assertTrue(heater != null && melter != null, "the heater and melter have their block entities");
        ItemStack leftCoal = heater.getItemCapability().insertItem(0, new ItemStack(Items.COAL, 8), false);
        helper.assertTrue(leftCoal.isEmpty(), "the heater takes coal");
        ItemStack leftIron = melter.getItemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT), false);
        helper.assertTrue(leftIron.isEmpty(), "the melter takes an iron ingot");
        helper.succeedWhen(() -> {
            var fluid = melter.getFluidHandler(null).getFluidInTank(0);
            helper.assertTrue(!fluid.isEmpty() && fluid.getFluid().isSame(TinkerFluids.moltenIron.get()) && fluid.getAmount() > 0,
                    "the melter holds molten iron (has " + fluid.getAmount() + " " + fluid.getFluid() + ")");
        });
    }

    /**
     * The melter's molten iron runs through a faucet on its side into an ingot cast on a casting table below, which
     * casts an iron ingot.
     */
    public static void faucetCastsAnIngot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos heaterPos = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos melterPos = heaterPos.above();
        BlockPos faucetPos = melterPos.east();
        BlockPos tablePos = faucetPos.below();
        level.setBlock(heaterPos, TinkerSmeltery.searedHeater.get().defaultBlockState(), 3);
        level.setBlock(melterPos, TinkerSmeltery.searedMelter.get().defaultBlockState(), 3);
        level.setBlock(faucetPos, TinkerSmeltery.searedFaucet.get().defaultBlockState()
                .setValue(slimeknights.tconstruct.smeltery.block.FaucetBlock.FACING, net.minecraft.core.Direction.EAST), 3);
        level.setBlock(tablePos, TinkerSmeltery.searedTable.get().defaultBlockState(), 3);
        HeaterBlockEntity heater = (HeaterBlockEntity) level.getBlockEntity(heaterPos);
        MelterBlockEntity melter = (MelterBlockEntity) level.getBlockEntity(melterPos);
        var table = (slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity) level.getBlockEntity(tablePos);
        var faucet = (slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity) level.getBlockEntity(faucetPos);
        helper.assertTrue(heater != null && melter != null && table != null && faucet != null, "the smeltery blocks have their block entities");
        heater.getItemCapability().insertItem(0, new ItemStack(Items.COAL, 8), false);
        melter.getItemHandler().insertItem(0, new ItemStack(Items.IRON_INGOT), false);
        table.setItem(0, new ItemStack(TinkerSmeltery.ingotCast.get()));
        boolean[] poured = {false};
        helper.onEachTick(() -> {
            if (!poured[0] && melter.getFluidHandler(null).getFluidInTank(0).getAmount() >= 90) {
                poured[0] = true;
                faucet.activate();
            }
        });
        helper.succeedWhen(() -> {
            ItemStack out = table.getItem(1);
            helper.assertTrue(out.is(Items.IRON_INGOT), "the table cast an iron ingot (output " + out + ", poured " + poured[0]
                    + ", table holds " + table.getItem(0) + ")");
        });
    }

    /** A tinker station puts an iron pick head, tool handle and tool binding together into an iron pickaxe. */
    public static void stationBuildsAPickaxe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlock(at, slimeknights.tconstruct.tables.TinkerTables.tinkerStation.get().defaultBlockState(), 3);
        var station = (slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity) level.getBlockEntity(at);
        helper.assertTrue(station != null, "the tinker station has its block entity");
        var iron = slimeknights.tconstruct.tools.data.material.MaterialIds.iron;
        int slot = slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity.INPUT_SLOT;
        station.setItem(slot, slimeknights.tconstruct.tools.TinkerToolParts.pickHead.get().withMaterial(iron));
        station.setItem(slot + 1, slimeknights.tconstruct.tools.TinkerToolParts.toolHandle.get().withMaterial(iron));
        station.setItem(slot + 2, slimeknights.tconstruct.tools.TinkerToolParts.toolBinding.get().withMaterial(iron));
        ItemStack result = station.calcResult(null);
        if (!result.is(slimeknights.tconstruct.tools.TinkerTools.pickaxe.get())) {
            long recipes = level.getServer().getRecipeManager().getRecipes().stream()
                    .filter(h -> h.value().getType() == slimeknights.tconstruct.library.recipe.TinkerRecipeTypes.TINKER_STATION.get()).count();
            var definition = slimeknights.tconstruct.library.tools.definition.ToolDefinitionLoader.getInstance();
            String error;
            try {
                var f = station.getClass().getDeclaredField("currentError");
                f.setAccessible(true);
                error = String.valueOf(f.get(station));
                var w = station.getClass().getDeclaredField("inventoryWrapper");
                w.setAccessible(true);
                Object wrapper = w.get(station);
                var pick = level.getServer().getRecipeManager().getRecipes().stream()
                        .filter(h -> h.id().identifier().getPath().equals("tools/building/pickaxe")).findFirst().orElse(null);
                var input = (net.minecraft.world.item.crafting.RecipeInput) wrapper;
                error += "; pickaxe recipe " + (pick == null ? "missing" : pick.value().getClass().getSimpleName() + " matches "
                        + ((slimeknights.tconstruct.library.recipe.tinkerstation.ITinkerStationRecipe) pick.value()).matches((slimeknights.tconstruct.library.recipe.tinkerstation.ITinkerStationContainer) wrapper, level))
                        + "; input size " + input.size() + " empty " + input.isEmpty()
                        + "; parts " + ((slimeknights.tconstruct.library.recipe.tinkerstation.building.ToolBuildingRecipe) pick.value()).getToolParts();
            } catch (ReflectiveOperationException e) {
                error = e.toString();
            }
            helper.fail("the station makes a pickaxe (made " + result + "; " + recipes + " station recipes; error " + error
                    + "; pickaxe parts " + slimeknights.tconstruct.tools.ToolDefinitions.PICKAXE.getData() + ")");
        }
        var tool = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(result);
        helper.assertTrue(tool.getMaterials().size() == 3 && tool.getMaterial(0).getId().equals(iron), "the pickaxe is made of iron (" + tool.getMaterials() + ")");
        Integer durability = result.get(net.minecraft.core.component.DataComponents.MAX_DAMAGE);
        helper.assertTrue(durability != null && durability > 0, "the pickaxe has durability (" + durability + ")");
        helper.succeed();
    }

    private TinkersChecks() {}
}
