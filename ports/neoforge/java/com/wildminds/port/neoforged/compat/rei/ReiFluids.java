package com.wildminds.port.neoforged.compat.rei;

import com.wildminds.port.neoforged.neoforge.fluids.FluidStack;

/**
 * Architectury's Forge fluid hooks for REI on Fabric: NeoForge FluidStacks (millibuckets) to Architectury's
 * (droplets on Fabric) and back.
 */
public final class ReiFluids {
    private static long perMillibucket() {
        return dev.architectury.fluid.FluidStack.bucketAmount() / 1000;
    }

    public static dev.architectury.fluid.FluidStack fromForge(FluidStack stack) {
        if (stack.isEmpty()) return dev.architectury.fluid.FluidStack.empty();
        return dev.architectury.fluid.FluidStack.create(stack.getFluid(), stack.getAmount() * perMillibucket(), stack.getComponentsPatch());
    }

    public static FluidStack toForge(dev.architectury.fluid.FluidStack stack) {
        if (stack.isEmpty()) return FluidStack.EMPTY;
        return new FluidStack(stack.getFluid().builtInRegistryHolder(), (int) (stack.getAmount() / perMillibucket()), stack.getPatch());
    }

    private ReiFluids() {}
}
