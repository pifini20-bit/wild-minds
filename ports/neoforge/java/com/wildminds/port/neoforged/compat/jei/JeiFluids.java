package com.wildminds.port.neoforged.compat.jei;

import com.wildminds.port.neoforged.neoforge.fluids.FluidStack;
import java.util.Collection;
import java.util.List;
import mezz.jei.api.fabric.constants.FabricTypes;
import mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient;
import mezz.jei.api.fabric.ingredients.fluids.JeiFluidIngredient;
import mezz.jei.api.ingredients.IIngredientTypeWithSubtypes;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.level.material.Fluid;

/**
 * NeoForge's JEI fluid type ({@code NeoForgeTypes.FLUID_STACK} of FluidStacks in millibuckets) on JEI for Fabric, whose
 * fluids are Fabric fluid variants in droplets: the ported plugins convert through here.
 */
public final class JeiFluids {
    /** JEI's fluid ingredient type on Fabric. */
    public static final IIngredientTypeWithSubtypes<Fluid, IJeiFluidIngredient> FLUID = FabricTypes.FLUID_STACK;
    private static final long DROPLETS = FluidConstants.BUCKET / 1000;

    public static IJeiFluidIngredient of(FluidStack stack) {
        return new JeiFluidIngredient(FluidVariant.of(stack.getFluid(), stack.getComponentsPatch()), stack.getAmount() * DROPLETS);
    }

    public static List<IJeiFluidIngredient> of(Collection<FluidStack> stacks) {
        return stacks.stream().filter(s -> !s.isEmpty()).map(JeiFluids::of).toList();
    }

    public static FluidStack toNeo(IJeiFluidIngredient ingredient) {
        FluidVariant variant = ingredient.getFluidVariant();
        return new FluidStack(variant.getFluid().builtInRegistryHolder(), (int) (ingredient.getAmount() / DROPLETS), variant.getComponentsPatch());
    }

    /** A tank capacity in millibuckets, in the droplets JEI's fluid renderer uses on Fabric. */
    public static long capacity(long millibuckets) {
        return millibuckets * DROPLETS;
    }

    private JeiFluids() {}
}
