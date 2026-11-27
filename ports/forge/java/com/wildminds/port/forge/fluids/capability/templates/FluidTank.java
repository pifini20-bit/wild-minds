package com.wildminds.port.forge.fluids.capability.templates;

import com.wildminds.port.forge.fluids.FluidStack;
import com.wildminds.port.forge.fluids.IFluidTank;
import com.wildminds.port.forge.fluids.capability.IFluidHandler;
import net.minecraft.nbt.CompoundTag;

import java.util.function.Predicate;

/** Forge's FluidTank: one tank with a capacity and a validator. */
public class FluidTank implements IFluidHandler, IFluidTank {
    protected Predicate<FluidStack> validator;
    protected FluidStack fluid = FluidStack.EMPTY;
    protected int capacity;

    public FluidTank(int capacity) {
        this(capacity, e -> true);
    }

    public FluidTank(int capacity, Predicate<FluidStack> validator) {
        this.capacity = capacity;
        this.validator = validator;
    }

    public FluidTank setCapacity(int capacity) { this.capacity = capacity; return this; }
    public FluidTank setValidator(Predicate<FluidStack> validator) { if (validator != null) this.validator = validator; return this; }
    @Override public boolean isFluidValid(FluidStack stack) { return this.validator.test(stack); }
    @Override public int getCapacity() { return this.capacity; }
    @Override public FluidStack getFluid() { return this.fluid; }
    @Override public int getFluidAmount() { return this.fluid.getAmount(); }
    public boolean isEmpty() { return this.fluid.isEmpty(); }
    public int getSpace() { return Math.max(0, this.capacity - this.fluid.getAmount()); }
    public void setFluid(FluidStack stack) { this.fluid = stack; }

    public FluidTank readFromNBT(CompoundTag nbt) {
        setFluid(FluidStack.loadFluidStackFromNBT(nbt));
        return this;
    }

    public CompoundTag writeToNBT(CompoundTag nbt) {
        this.fluid.writeToNBT(nbt);
        return nbt;
    }

    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int tank) { return getFluid(); }
    @Override public int getTankCapacity(int tank) { return getCapacity(); }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { return isFluidValid(stack); }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !isFluidValid(resource)) return 0;
        if (action.simulate()) {
            if (this.fluid.isEmpty()) return Math.min(this.capacity, resource.getAmount());
            if (!this.fluid.isFluidEqual(resource)) return 0;
            return Math.min(this.capacity - this.fluid.getAmount(), resource.getAmount());
        }
        if (this.fluid.isEmpty()) {
            this.fluid = new FluidStack(resource, Math.min(this.capacity, resource.getAmount()));
            onContentsChanged();
            return this.fluid.getAmount();
        }
        if (!this.fluid.isFluidEqual(resource)) return 0;
        int filled = this.capacity - this.fluid.getAmount();
        if (resource.getAmount() < filled) {
            this.fluid.grow(resource.getAmount());
            filled = resource.getAmount();
        } else {
            this.fluid.setAmount(this.capacity);
        }
        if (filled > 0) onContentsChanged();
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !resource.isFluidEqual(this.fluid)) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int drained = Math.min(maxDrain, this.fluid.getAmount());
        FluidStack stack = new FluidStack(this.fluid, drained);
        if (action.execute() && drained > 0) {
            this.fluid.shrink(drained);
            onContentsChanged();
        }
        return stack;
    }

    protected void onContentsChanged() {
    }
}
