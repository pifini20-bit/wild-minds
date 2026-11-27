package com.wildminds.port.forge.items.wrapper;

import com.wildminds.port.forge.items.IItemHandlerModifiable;
import com.wildminds.port.forge.items.ItemHandlerHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Forge's InvWrapper: a vanilla Container as an item handler. */
public class InvWrapper implements IItemHandlerModifiable {
    private final Container inv;

    public InvWrapper(Container inv) {
        this.inv = inv;
    }

    public Container getInv() { return this.inv; }
    @Override public int getSlots() { return this.inv.getContainerSize(); }
    @Override public ItemStack getStackInSlot(int slot) { return this.inv.getItem(slot); }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !this.inv.canPlaceItem(slot, stack)) return stack;
        ItemStack inSlot = this.inv.getItem(slot);
        int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
        if (!inSlot.isEmpty()) {
            if (!ItemHandlerHelper.canItemStacksStack(stack, inSlot)) return stack;
            limit -= inSlot.getCount();
        }
        if (limit <= 0) return stack;
        int moved = Math.min(limit, stack.getCount());
        if (!simulate) {
            if (inSlot.isEmpty()) this.inv.setItem(slot, stack.copyWithCount(moved));
            else inSlot.grow(moved);
            this.inv.setChanged();
        }
        return moved >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount == 0) return ItemStack.EMPTY;
        ItemStack inSlot = this.inv.getItem(slot);
        if (inSlot.isEmpty()) return ItemStack.EMPTY;
        int n = Math.min(amount, inSlot.getCount());
        if (simulate) return inSlot.copyWithCount(n);
        ItemStack out = this.inv.removeItem(slot, n);
        this.inv.setChanged();
        return out;
    }

    @Override public void setStackInSlot(int slot, ItemStack stack) { this.inv.setItem(slot, stack); }
    @Override public int getSlotLimit(int slot) { return this.inv.getMaxStackSize(); }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return this.inv.canPlaceItem(slot, stack); }
}
