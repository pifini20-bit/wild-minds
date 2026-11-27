package com.wildminds.port.forge.client.extensions.common;

import com.wildminds.port.forge.fluids.FluidStack;
import com.wildminds.port.forge.fluids.FluidType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

/** Forge's IClientFluidTypeExtensions: a fluid type's textures and tint. */
public interface IClientFluidTypeExtensions {
    IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() {};

    static IClientFluidTypeExtensions of(FluidType type) {
        IClientFluidTypeExtensions ext = type.clientExtensions();
        return ext != null ? ext : DEFAULT;
    }

    static IClientFluidTypeExtensions of(FluidStack stack) {
        return of(stack.getFluidType());
    }

    static IClientFluidTypeExtensions of(FluidState state) {
        return of(FluidType.of(state.getType()));
    }

    default int getTintColor() { return 0xFFFFFFFF; }
    default Identifier getStillTexture() { return null; }
    default Identifier getFlowingTexture() { return null; }
    @Nullable default Identifier getOverlayTexture() { return null; }
    @Nullable default Identifier getRenderOverlayTexture(net.minecraft.client.Minecraft mc) { return null; }

    default int getTintColor(FluidStack stack) { return getTintColor(); }
    default Identifier getStillTexture(FluidStack stack) { return getStillTexture(); }
    default Identifier getFlowingTexture(FluidStack stack) { return getFlowingTexture(); }
    default Identifier getOverlayTexture(FluidStack stack) { return getOverlayTexture(); }

    default int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return getTintColor(); }
    default Identifier getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return getStillTexture(); }
    default Identifier getFlowingTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return getFlowingTexture(); }
    default Identifier getOverlayTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return getOverlayTexture(); }
}
