package com.wildminds.port.forge.registries;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

import java.util.AbstractMap;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** A registry Forge has and vanilla does not (fluid types, display contexts...): ids and values, nothing synced. */
public final class SimpleForgeRegistry<V> implements IForgeRegistry<V> {
    private final ResourceKey<Registry<V>> key;
    private final Map<Identifier, V> byId = new LinkedHashMap<>();
    private final Map<V, Identifier> byValue = new IdentityHashMap<>();

    public SimpleForgeRegistry(ResourceKey<Registry<V>> key) {
        this.key = key;
    }

    @Override public ResourceKey<Registry<V>> getRegistryKey() { return this.key; }
    @Override public Identifier getRegistryName() { return this.key.identifier(); }
    @Override public void register(String key, V value) { register(Identifier.parse(key), value); }

    @Override
    public synchronized void register(Identifier id, V value) {
        if (this.byId.containsKey(id)) throw new IllegalStateException("Duplicate " + id + " in " + this.key);
        this.byId.put(id, value);
        this.byValue.put(value, id);
    }

    @Override public boolean containsKey(Identifier key) { return this.byId.containsKey(key); }
    @Override public boolean containsValue(V value) { return this.byValue.containsKey(value); }
    @Override public boolean isEmpty() { return this.byId.isEmpty(); }
    @Override @Nullable public V getValue(Identifier key) { return this.byId.get(key); }
    @Override @Nullable public Identifier getKey(V value) { return this.byValue.get(value); }
    @Override public Optional<ResourceKey<V>> getResourceKey(V value) { return Optional.ofNullable(getKey(value)).map(id -> ResourceKey.create(this.key, id)); }
    @Override public Set<Identifier> getKeys() { return new LinkedHashSet<>(this.byId.keySet()); }
    @Override public Collection<V> getValues() { return this.byId.values(); }

    @Override
    public Set<Map.Entry<ResourceKey<V>, V>> getEntries() {
        Set<Map.Entry<ResourceKey<V>, V>> out = new LinkedHashSet<>();
        this.byId.forEach((id, v) -> out.add(new AbstractMap.SimpleImmutableEntry<>(ResourceKey.create(this.key, id), v)));
        return out;
    }

    @Override public Optional<Holder<V>> getHolder(ResourceKey<V> key) { return Optional.ofNullable(this.byId.get(key.identifier())).map(Holder::direct); }
    @Override public Optional<Holder<V>> getHolder(Identifier location) { return Optional.ofNullable(this.byId.get(location)).map(Holder::direct); }
    @Override public Optional<Holder<V>> getHolder(V value) { return Optional.of(Holder.direct(value)); }
    @Override public Iterator<V> iterator() { return this.byId.values().iterator(); }
}
