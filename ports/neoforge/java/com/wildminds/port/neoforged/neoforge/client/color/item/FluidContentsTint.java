/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.client.color.item;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import com.wildminds.port.neoforged.neoforge.client.fluid.FluidTintSource;
import com.wildminds.port.neoforged.neoforge.transfer.fluid.FluidUtil;
import org.jspecify.annotations.Nullable;

/**
 * Returns the tint color of the fluid contained in the item stack.
 * Notably, this is used internally by {@link DynamicFluidContainerModel}.
 */
public final class FluidContentsTint implements ItemTintSource {
    public static final FluidContentsTint INSTANCE = new FluidContentsTint();
    public static final MapCodec<FluidContentsTint> MAP_CODEC = MapCodec.unit(INSTANCE);

    private FluidContentsTint() {}

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
        var fluid = FluidUtil.getFirstStackContained(stack);
        net.minecraft.client.color.block.BlockTintSource tintSource = Minecraft.getInstance()
                .getModelManager()
                .getFluidStateModelSet()
                .get(fluid.getFluid().defaultFluidState())
                .tintSource();
        if (tintSource == null) return -1;
        return tintSource instanceof FluidTintSource fluidTint ? fluidTint.colorAsStack(fluid) : tintSource.color(fluid.getFluid().defaultFluidState().createLegacyBlock());
    }

    @Override
    public MapCodec<? extends ItemTintSource> type() {
        return MAP_CODEC;
    }
}
