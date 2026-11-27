package com.wildminds.port.forge.registries;

import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

/**
 * 26.2 needs a block's or item's id on its properties before it is constructed; Forge mods create them in suppliers.
 * While a supplier runs, the key it is registered under is here, and the port's mixins put it on the properties made.
 */
public final class PendingIds {
    private static final ThreadLocal<ResourceKey<?>> PENDING = new ThreadLocal<>();

    @Nullable
    public static ResourceKey<?> current() {
        return PENDING.get();
    }

    public static void run(ResourceKey<?> key, Runnable work) {
        ResourceKey<?> before = PENDING.get();
        PENDING.set(key);
        try {
            work.run();
        } finally {
            PENDING.set(before);
        }
    }

    private PendingIds() {}
}
