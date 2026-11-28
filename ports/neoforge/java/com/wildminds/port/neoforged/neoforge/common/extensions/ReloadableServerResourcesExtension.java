package com.wildminds.port.neoforged.neoforge.common.extensions;

import com.wildminds.port.neoforged.neoforge.common.conditions.ICondition;
import com.wildminds.port.neoforged.neoforge.resource.ListenerKey;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/**
 * What NeoForge's patch adds to ReloadableServerResources (injected into it; implemented by
 * {@code ReloadableServerResourcesMixin}): the current reload's condition context and registry lookup.
 */
public interface ReloadableServerResourcesExtension {
    default ICondition.IContext getConditionContext() {
        throw new IllegalStateException("ReloadableServerResourcesMixin not applied");
    }

    default HolderLookup.Provider getRegistryLookup() {
        throw new IllegalStateException("ReloadableServerResourcesMixin not applied");
    }

    default <T extends PreparableReloadListener> T getListener(ListenerKey<T> key) {
        throw new IllegalStateException("ReloadableServerResourcesMixin not applied");
    }
}
