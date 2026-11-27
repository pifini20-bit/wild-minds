package com.wildminds.port.forge.items;

import net.minecraft.world.item.ItemStack;

/** Forge's IItemHandler: slots that items can be inserted into and extracted from. */
public interface IItemHandler {
    int getSlots();
    ItemStack getStackInSlot(int slot);
    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);
    ItemStack extractItem(int slot, int amount, boolean simulate);
    int getSlotLimit(int slot);
    boolean isItemValid(int slot, ItemStack stack);
}
