package com.wildminds.port.forge.fluids;

import com.wildminds.port.forge.fluids.capability.IFluidHandler;

public interface IFluidTank {
    FluidStack getFluid();
    int getFluidAmount();
    int getCapacity();
    boolean isFluidValid(FluidStack stack);
    int fill(FluidStack resource, IFluidHandler.FluidAction action);
    FluidStack drain(int maxDrain, IFluidHandler.FluidAction action);
    FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action);
}
