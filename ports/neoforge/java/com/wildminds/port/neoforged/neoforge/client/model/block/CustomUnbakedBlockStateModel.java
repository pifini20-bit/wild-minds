/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.client.model.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;

/**
 * Interface for modded {@link BlockStateModel.Unbaked} implementations.
 *
 * <p>The codecs must be registered in {@link RegisterBlockStateModels}.
 */
/** Wild Minds: NeoForge's custom block state model is Fabric's (same shape; registered with Fabric, read from "fabric:type"). */
public interface CustomUnbakedBlockStateModel extends net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel {
    @Override
    /**
     * Returns the codec for this type of unbaked block state model.
     */
    MapCodec<? extends CustomUnbakedBlockStateModel> codec();
}
