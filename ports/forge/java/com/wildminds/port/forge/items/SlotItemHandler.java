package com.wildminds.port.forge.items;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Forge's SlotItemHandler: a menu slot over an item handler. */
public class SlotItemHandler extends Slot {
    private static final Container EMPTY = new SimpleContainer(0);
    private final IItemHandler itemHandler;
    private final int index;

    public SlotItemHandler(IItemHandler itemHandler, int index, int x, int y) {
        super(EMPTY, index, x, y);
        this.itemHandler = itemHandler;
        this.index = index;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && this.itemHandler.isItemValid(this.index, stack);
    }

    @Override
    public ItemStack getItem() {
        return this.itemHandler.getStackInSlot(this.index);
    }

    @Override
    public void set(ItemStack stack) {
        ((IItemHandlerModifiable) this.itemHandler).setStackInSlot(this.index, stack);
        setChanged();
    }

    @Override
    public void setByPlayer(ItemStack stack) {
        set(stack);
    }

    @Override
    public void setChanged() {
    }

    @Override
    public int getMaxStackSize() {
        return this.itemHandler.getSlotLimit(this.index);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        ItemStack max = stack.copyWithCount(stack.getMaxStackSize());
        ItemStack current = getItem();
        if (this.itemHandler instanceof IItemHandlerModifiable handler) {
            handler.setStackInSlot(this.index, ItemStack.EMPTY);
            ItemStack remainder = handler.insertItem(this.index, max, true);
            handler.setStackInSlot(this.index, current);
            return max.getCount() - remainder.getCount();
        }
        ItemStack remainder = this.itemHandler.insertItem(this.index, max, true);
        return current.getCount() + max.getCount() - remainder.getCount();
    }

    @Override
    public boolean mayPickup(Player player) {
        return !this.itemHandler.extractItem(this.index, 1, true).isEmpty();
    }

    @Override
    public ItemStack remove(int amount) {
        return this.itemHandler.extractItem(this.index, amount, false);
    }

    public IItemHandler getItemHandler() {
        return this.itemHandler;
    }
}
