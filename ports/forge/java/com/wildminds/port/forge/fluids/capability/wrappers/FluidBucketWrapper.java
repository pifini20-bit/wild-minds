package com.wildminds.port.forge.fluids.capability.wrappers;

import com.wildminds.port.forge.fluids.FluidStack;
import com.wildminds.port.forge.fluids.FluidType;
import com.wildminds.port.forge.fluids.capability.IFluidHandlerItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Forge's FluidBucketWrapper: a bucket (empty, or of any bucketable fluid) as a one-bucket tank. */
public class FluidBucketWrapper implements IFluidHandlerItem {
    protected ItemStack container;

    public FluidBucketWrapper(ItemStack container) {
        this.container = container;
    }

    @Override public ItemStack getContainer() { return this.container; }

    public FluidStack getFluid() {
        if (this.container.getItem() instanceof BucketItem bucket) {
            Fluid fluid = BucketContent.of(bucket);
            if (fluid != Fluids.EMPTY) return new FluidStack(fluid, FluidType.BUCKET_VOLUME);
        }
        return FluidStack.EMPTY;
    }

    protected void setFluid(FluidStack stack) {
        this.container = stack.isEmpty() ? new ItemStack(Items.BUCKET) : new ItemStack(stack.getFluid().getBucket());
    }

    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int tank) { return getFluid(); }
    @Override public int getTankCapacity(int tank) { return FluidType.BUCKET_VOLUME; }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (this.container.getCount() != 1 || resource.getAmount() < FluidType.BUCKET_VOLUME || !this.container.is(Items.BUCKET)
                || !getFluid().isEmpty() || resource.getFluid().getBucket() == Items.AIR) return 0;
        if (action.execute()) setFluid(resource);
        return FluidType.BUCKET_VOLUME;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (this.container.getCount() != 1 || resource.getAmount() < FluidType.BUCKET_VOLUME) return FluidStack.EMPTY;
        FluidStack contained = getFluid();
        if (contained.isEmpty() || !contained.isFluidEqual(resource)) return FluidStack.EMPTY;
        if (action.execute()) setFluid(FluidStack.EMPTY);
        return contained;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (this.container.getCount() != 1 || maxDrain < FluidType.BUCKET_VOLUME) return FluidStack.EMPTY;
        FluidStack contained = getFluid();
        if (contained.isEmpty()) return FluidStack.EMPTY;
        if (action.execute()) setFluid(FluidStack.EMPTY);
        return contained;
    }

    /** The fluid of a bucket item. */
    public static final class BucketContent {
        public static Fluid of(BucketItem bucket) {
            return ((BucketFluidAccess) bucket).wildminds$content();
        }
    }

    /** Given to BucketItem by the port's mixin. */
    public interface BucketFluidAccess {
        Fluid wildminds$content();
    }
}
