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
 * Game test checks that use the Tinkers' Construct port's classes directly (src/gametest-tconstruct), called from
 * {@code TinkersTests} and {@code TinkersClientTest} by reflection (from when the port was built only on request).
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

    /** Builds an iron pickaxe in a tinker station placed at relative (2, 2, 2). */
    static ItemStack ironPickaxe(GameTestHelper helper) {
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
        helper.assertTrue(result.is(slimeknights.tconstruct.tools.TinkerTools.pickaxe.get()), "the station makes a pickaxe (made " + result
                + "; pickaxe definition " + slimeknights.tconstruct.tools.ToolDefinitions.PICKAXE.getData() + ")");
        level.removeBlock(at, false);
        return result;
    }

    /** A tinker station puts an iron pick head, tool handle and tool binding together into an iron pickaxe. */
    public static void stationBuildsAPickaxe(GameTestHelper helper) {
        ItemStack result = ironPickaxe(helper);
        var tool = slimeknights.tconstruct.library.tools.nbt.ToolStack.from(result);
        var iron = slimeknights.tconstruct.tools.data.material.MaterialIds.iron;
        helper.assertTrue(tool.getMaterials().size() == 3 && tool.getMaterial(0).getId().equals(iron), "the pickaxe is made of iron (" + tool.getMaterials() + ")");
        Integer durability = result.get(net.minecraft.core.component.DataComponents.MAX_DAMAGE);
        helper.assertTrue(durability != null && durability > 0, "the pickaxe has durability (" + durability + ")");
        helper.succeed();
    }

    /** The iron pickaxe mines stone much faster than a bare hand, and can harvest iron ore. */
    public static void pickaxeMinesStone(GameTestHelper helper) {
        ItemStack pickaxe = ironPickaxe(helper);
        ServerLevel level = helper.getLevel();
        BlockPos stone = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlock(stone, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
        var player = com.wildminds.test.TestPlayers.inLevel(helper, net.minecraft.world.level.GameType.SURVIVAL, 1.5, 2, 3.5);
        var state = level.getBlockState(stone);
        float hand = state.getDestroyProgress(player, level, stone);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pickaxe);
        float withPick = state.getDestroyProgress(player, level, stone);
        helper.assertTrue(withPick > hand * 4, "the pickaxe mines stone faster (hand " + hand + ", pickaxe " + withPick + ")");
        helper.assertTrue(player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.IRON_ORE.defaultBlockState()), "the iron pickaxe harvests iron ore");
        helper.succeed();
    }

    /** Hitting a zombie with the pickaxe hurts it and wears the tool; killing it drops its loot through the drops event. */
    public static void pickaxeFightsAZombie(GameTestHelper helper) {
        ItemStack pickaxe = ironPickaxe(helper);
        ServerLevel level = helper.getLevel();
        var player = com.wildminds.test.TestPlayers.inLevel(helper, net.minecraft.world.level.GameType.SURVIVAL, 1.5, 2, 1.5);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pickaxe);
        var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(1, 2, 2));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        zombie.setDropChance(net.minecraft.world.entity.EquipmentSlot.HEAD, 2.0F);
        float before = zombie.getHealth();
        player.resetAttackStrengthTicker();
        for (int i = 0; i < 40; i++) player.tick();
        player.attack(zombie);
        float after = zombie.getHealth();
        helper.assertTrue(after < before, "the pickaxe hurts the zombie (health " + before + " -> " + after + ")");
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(held.getDamageValue() > 0, "attacking wears the pickaxe (damage " + held.getDamageValue() + ")");
        zombie.hurtServer(level, level.damageSources().playerAttack(player), 1000);
        helper.assertTrue(zombie.isDeadOrDying(), "the zombie dies");
        helper.succeedWhen(() -> {
            var items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8));
            helper.assertTrue(items.stream().anyMatch(e -> e.getItem().is(Items.LEATHER_HELMET)), "the zombie dropped its helmet (items " + items + ")");
        });
    }

    /** Tinkers' item brewing recipes reach vanilla brewing: gunpowder turns a glass bottle into a splash bottle. */
    public static void brewsASplashBottle(GameTestHelper helper) {
        var brewing = helper.getLevel().potionBrewing();
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        ItemStack gunpowder = new ItemStack(Items.GUNPOWDER);
        helper.assertTrue(brewing.isIngredient(gunpowder) && brewing.hasMix(bottle, gunpowder), "gunpowder brews with a glass bottle");
        ItemStack out = brewing.mix(gunpowder, bottle);
        helper.assertTrue(out.is(slimeknights.tconstruct.fluids.TinkerFluids.splashBottle.get()), "the glass bottle becomes a splash bottle (got " + out + ")");
        helper.succeed();
    }

    /** For the client test: fills the tank (or melter) block entity at {@code pos} with molten gold, by reflection there. */
    public static void fillWithMoltenGold(ServerLevel level, BlockPos pos, int amount) {
        var stack = new com.wildminds.port.neoforged.neoforge.fluids.FluidStack(TinkerFluids.moltenGold.get(), amount);
        var action = com.wildminds.port.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        if (level.getBlockEntity(pos) instanceof slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity tank) {
            tank.getTank().fill(stack, action);
        } else if (level.getBlockEntity(pos) instanceof MelterBlockEntity melter) {
            melter.getFluidHandler(null).fill(stack, action);
        }
    }

    /** For the client test (with JEI): shows JEI's recipes that use {@code stack} as their station; false without JEI's runtime. */
    public static boolean showJeiRecipes(ItemStack stack) {
        var runtime = slimeknights.tconstruct.plugin.jei.TConstructJEIPlugin.runtime;
        if (runtime == null) return false;
        var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.CRAFTING_STATION,
                mezz.jei.api.constants.VanillaTypes.ITEM_STACK, stack);
        runtime.getRecipesGui().show(focus);
        return true;
    }

    private TinkersChecks() {}
}
