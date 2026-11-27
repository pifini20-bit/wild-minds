/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.event;

import com.wildminds.port.neoforged.bus.api.Event;
import com.wildminds.port.neoforged.fml.event.IModBusEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Adds blocks to block entity types' valid blocks (Fabric's {@code FabricBlockEntityType#addValidBlock}). */
public class BlockEntityTypeAddBlocksEvent extends Event implements IModBusEvent {
    public void modify(BlockEntityType<?> blockEntityType, Block... blocksToAdd) {
        for (Block block : blocksToAdd) blockEntityType.addValidBlock(block);
    }
}
