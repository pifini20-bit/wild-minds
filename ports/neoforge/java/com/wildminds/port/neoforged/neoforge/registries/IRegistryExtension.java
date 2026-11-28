/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.registries;

import com.wildminds.port.neoforged.neoforge.registries.callback.AddCallback;
import com.wildminds.port.neoforged.neoforge.registries.callback.RegistryCallback;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;

/**
 * NeoForge's registry extension, injected into vanilla's {@link Registry}. On Fabric there is no NeoForge registry
 * superclass, so every method has a default: add callbacks use Fabric's entry-added event, aliases resolve to
 * themselves (Fabric syncs ids by name), and every registry counts as synced.
 */
public interface IRegistryExtension<T> {
    @SuppressWarnings("unchecked")
    private Registry<T> self() {
        return (Registry<T>) this;
    }

    default boolean doesSync() {
        return true;
    }

    default int getMaxId() {
        return Integer.MAX_VALUE - 1;
    }

    default void addCallback(RegistryCallback<T> callback) {
        if (callback instanceof AddCallback<T> add) {
            Registry<T> registry = self();
            RegistryEntryAddedCallback.event(registry).register((rawId, id, object) ->
                    add.onAdd(registry, rawId, ResourceKey.create(registry.key(), id), object));
        }
    }

    default <C extends RegistryCallback<T>> void addCallback(Class<C> type, C callback) {
        addCallback(callback);
    }

    default void addAlias(Identifier from, Identifier to) {
    }

    default Identifier resolve(Identifier name) {
        return name;
    }

    default ResourceKey<T> resolve(ResourceKey<T> key) {
        return key;
    }

    default int getId(ResourceKey<T> key) {
        return self().getOptional(key).map(self()::getId).orElse(-1);
    }

    default int getId(Identifier name) {
        return self().getOptional(name).map(self()::getId).orElse(-1);
    }

    default boolean containsValue(T value) {
        return self().getKey(value) != null;
    }

    @Nullable
    default Identifier getKeyOrNull(T element) {
        return self().getKey(element);
    }
}
