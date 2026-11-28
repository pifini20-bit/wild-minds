/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.common.conditions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlagSet;

/**
 * NeoForge's condition context. NeoForge reads the pending tags' contents through a patch on PendingTags; here they are
 * read through each pending registry's lookup, which already sees the pending tags.
 */
public class ConditionContext implements ICondition.IContext {
    /** The context of the reload in progress (set by the port's ReloadableServerResources mixin), for data loaders that
     * get no condition context of their own. */
    public static volatile ICondition.IContext current = ICondition.IContext.EMPTY;

    private final List<Registry.PendingTags<?>> pendingTags;
    private final FeatureFlagSet enabledFeatures;
    private final RegistryAccess registryAccess;

    public ConditionContext(List<Registry.PendingTags<?>> pendingTags, RegistryAccess registryAccess, FeatureFlagSet enabledFeatures) {
        this.pendingTags = new ArrayList<>(pendingTags);
        this.registryAccess = registryAccess;
        this.enabledFeatures = enabledFeatures;
    }

    public void clear() {
        this.pendingTags.clear();
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private <T> Optional<HolderSet.Named<T>> find(TagKey<T> key) {
        for (Registry.PendingTags<?> tags : pendingTags) {
            if (tags.key() == key.registry()) {
                Optional<HolderSet.Named<T>> set = ((Registry.PendingTags) tags).lookup().get(key);
                // a tag the reload doesn't define comes back as the registry's unbound set
                return set.filter(ConditionContext::bound);
            }
        }
        return Optional.empty();
    }

    private static boolean bound(HolderSet.Named<?> set) {
        try {
            set.size();
            return true;
        } catch (IllegalStateException unbound) {
            return false;
        }
    }

    @Override
    public <T> boolean isTagLoaded(TagKey<T> key) {
        return find(key).isPresent();
    }

    @Override
    public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
        return find(key).<Collection<Holder<T>>>map(set -> set.stream().toList()).orElse(List.of());
    }

    @Override
    public RegistryAccess registryAccess() {
        return registryAccess;
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return enabledFeatures;
    }
}
