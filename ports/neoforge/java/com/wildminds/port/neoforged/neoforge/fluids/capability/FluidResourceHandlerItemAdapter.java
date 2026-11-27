/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.fluids.capability;

import net.minecraft.world.item.ItemStack;
import com.wildminds.port.neoforged.neoforge.transfer.ResourceHandler;
import com.wildminds.port.neoforged.neoforge.transfer.access.ItemAccess;
import com.wildminds.port.neoforged.neoforge.transfer.fluid.FluidResource;

@Deprecated(since = "1.21.9", forRemoval = true)
public class FluidResourceHandlerItemAdapter extends FluidResourceHandlerAdapter implements IFluidHandlerItem {
    private final ItemAccess itemAccess;

    public FluidResourceHandlerItemAdapter(ResourceHandler<FluidResource> handler, ItemAccess itemAccess) {
        super(handler);
        this.itemAccess = itemAccess;
    }

    @Override
    public ItemStack getContainer() {
        return itemAccess.getResource().toStack(itemAccess.getAmount());
    }
}
