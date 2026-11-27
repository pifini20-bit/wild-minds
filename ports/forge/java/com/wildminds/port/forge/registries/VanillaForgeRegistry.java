package com.wildminds.port.forge.registries;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** A vanilla registry seen through Forge's interface. */
public final class VanillaForgeRegistry<V> implements IForgeRegistry<V> {
    private final Registry<V> registry;

    public VanillaForgeRegistry(Registry<V> registry) {
        this.registry = registry;
    }

    @Override public Registry<V> vanilla() { return this.registry; }
    @Override @SuppressWarnings("unchecked") public ResourceKey<Registry<V>> getRegistryKey() { return (ResourceKey<Registry<V>>) this.registry.key(); }
    @Override public Identifier getRegistryName() { return this.registry.key().identifier(); }
    @Override public void register(String key, V value) { register(Identifier.parse(key), value); }
    @Override public void register(Identifier key, V value) { Registry.register(this.registry, key, value); }
    @Override public boolean containsKey(Identifier key) { return this.registry.containsKey(key); }
    @Override public boolean containsValue(V value) { return this.registry.getKey(value) != null; }
    @Override public boolean isEmpty() { return this.registry.size() == 0; }
    @Override @Nullable public V getValue(Identifier key) { return this.registry.containsKey(key) ? this.registry.getValue(key) : null; }
    @Override @Nullable public Identifier getKey(V value) { return this.registry.getKey(value); }
    @Override public Optional<ResourceKey<V>> getResourceKey(V value) { return this.registry.getResourceKey(value); }
    @Override public Set<Identifier> getKeys() { return this.registry.keySet(); }
    @Override public Collection<V> getValues() { return this.registry.stream().toList(); }
    @Override public Set<Map.Entry<ResourceKey<V>, V>> getEntries() { return this.registry.entrySet(); }
    @Override public Optional<Holder<V>> getHolder(ResourceKey<V> key) { return this.registry.get(key).map(h -> (Holder<V>) h); }
    @Override public Optional<Holder<V>> getHolder(Identifier location) { return this.registry.get(location).map(h -> (Holder<V>) h); }
    @Override public Optional<Holder<V>> getHolder(V value) { return Optional.of(this.registry.wrapAsHolder(value)); }
    @Override public Iterator<V> iterator() { return this.registry.iterator(); }
    @Override @Nullable public Identifier getDefaultKey() { return this.registry instanceof net.minecraft.core.DefaultedRegistry<?> d ? d.getDefaultKey() : null; }

    /** Tags, as Forge's {@code tags()} manager did for the few calls the ported mods make. */
    public Set<V> tagValues(net.minecraft.tags.TagKey<V> tag) {
        return this.registry.getTagOrEmpty(tag).iterator().hasNext()
                ? java.util.stream.StreamSupport.stream(this.registry.getTagOrEmpty(tag).spliterator(), false).map(Holder::value).collect(Collectors.toSet())
                : Set.of();
    }
}
