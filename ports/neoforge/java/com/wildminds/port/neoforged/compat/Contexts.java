package com.wildminds.port.neoforged.compat;

import net.minecraft.util.context.ContextKeySet;
import net.minecraft.util.context.ContextMap;

/** NeoForge's com.wildminds.port.neoforged.compat.Contexts.EMPTY_KEYS and com.wildminds.port.neoforged.compat.Contexts.EMPTY_MAP (added by its patches). */
public final class Contexts {
    public static final ContextKeySet EMPTY_KEYS = new ContextKeySet.Builder().build();
    public static final ContextMap EMPTY_MAP = new ContextMap.Builder().create(EMPTY_KEYS);

    private Contexts() {}
}
