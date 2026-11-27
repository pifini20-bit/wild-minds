package com.wildminds.port.forge.common.capabilities;

import com.wildminds.port.forge.fluids.capability.IFluidHandler;
import com.wildminds.port.forge.fluids.capability.IFluidHandlerItem;
import com.wildminds.port.forge.items.IItemHandler;

public final class ForgeCapabilities {
    public static final Capability<IItemHandler> ITEM_HANDLER = CapabilityManager.get(IItemHandler.class);
    public static final Capability<IFluidHandler> FLUID_HANDLER = CapabilityManager.get(IFluidHandler.class);
    public static final Capability<IFluidHandlerItem> FLUID_HANDLER_ITEM = CapabilityManager.get(IFluidHandlerItem.class);

    private ForgeCapabilities() {}
}
