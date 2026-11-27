package com.wildminds.port.forge.registries;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Forge's IForgeRegistry: a vanilla registry ({@link VanillaForgeRegistry}) or one Forge alone has ({@link SimpleForgeRegistry}). */
public interface IForgeRegistry<V> extends Iterable<V> {
    ResourceKey<Registry<V>> getRegistryKey();

    Identifier getRegistryName();

    void register(String key, V value);

    void register(Identifier key, V value);

    boolean containsKey(Identifier key);

    boolean containsValue(V value);

    boolean isEmpty();

    @Nullable
    V getValue(Identifier key);

    @Nullable
    Identifier getKey(V value);

    Optional<ResourceKey<V>> getResourceKey(V value);

    Set<Identifier> getKeys();

    Collection<V> getValues();

    Set<Map.Entry<ResourceKey<V>, V>> getEntries();

    Optional<Holder<V>> getHolder(ResourceKey<V> key);

    Optional<Holder<V>> getHolder(Identifier location);

    Optional<Holder<V>> getHolder(V value);

    @Nullable
    default Identifier getDefaultKey() {
        return null;
    }

    /** The vanilla registry behind it, or null. */
    @Nullable
    default Registry<V> vanilla() {
        return null;
    }
}
