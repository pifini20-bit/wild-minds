package com.wildminds.port.neoforged.neoforge.common.extensions;

import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;

/** What NeoForge's patch adds to Slot (injected into it; the background sprite is kept by {@code SlotMixin}). */
public interface SlotExtension {
    /** The index of this slot in its container. */
    default int getSlotIndex() {
        return ((Slot) this).slot;
    }

    default boolean isSameInventory(Slot other) {
        return ((Slot) this).container == other.container;
    }

    /** Sets the sprite drawn in the empty slot. */
    default Slot setBackground(Identifier sprite) {
        throw new IllegalStateException("SlotMixin not applied");
    }
}
