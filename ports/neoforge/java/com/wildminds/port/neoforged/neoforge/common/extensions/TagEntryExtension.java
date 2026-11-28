package com.wildminds.port.neoforged.neoforge.common.extensions;

import net.minecraft.tags.TagEntry;

/** NeoForge's TagEntry getters (injected into TagEntry). */
public interface TagEntryExtension {
    default boolean isTag() {
        return ((TagEntry) this).tag;
    }

    default net.minecraft.resources.Identifier getId() {
        return ((TagEntry) this).id;
    }

    default boolean isRequired() {
        return ((TagEntry) this).required;
    }
}
