package com.wildminds.port.forge.registries;

import com.wildminds.port.forge.eventbus.api.IEventBus;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/** Forge's DeferredRegister: entries declared up front, registered when {@link RegisterEvent} fires for their registry. */
public class DeferredRegister<T> {
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String modid;
    private final Map<RegistryObject<T>, Supplier<? extends T>> entries = new LinkedHashMap<>();
    private boolean seenRegisterEvent;

    protected DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        this.registryKey = registryKey;
        this.modid = modid;
    }

    public static <B> DeferredRegister<B> create(IForgeRegistry<B> registry, String modid) {
        return new DeferredRegister<>(registry.getRegistryKey(), modid);
    }

    public static <B> DeferredRegister<B> create(ResourceKey<? extends Registry<B>> key, String modid) {
        return new DeferredRegister<>(key, modid);
    }

    public static <B> DeferredRegister<B> create(Identifier registryName, String modid) {
        return new DeferredRegister<>(ResourceKey.createRegistryKey(registryName), modid);
    }

    @SuppressWarnings("unchecked")
    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> sup) {
        if (this.seenRegisterEvent) throw new IllegalStateException("Cannot register new entries after RegisterEvent has been fired.");
        Identifier id = Identifier.fromNamespaceAndPath(this.modid, name);
        RegistryObject<I> ret = new RegistryObject<>(id, ForgeRegistries.byKey(this.registryKey));
        if (this.entries.putIfAbsent((RegistryObject<T>) ret, sup) != null) throw new IllegalArgumentException("Duplicate registration " + name);
        return ret;
    }

    public <I extends T> RegistryObject<I> register(String name, Function<Identifier, ? extends I> func) {
        return register(name, () -> func.apply(Identifier.fromNamespaceAndPath(this.modid, name)));
    }

    public TagKey<T> createTagKey(String path) {
        return TagKey.create(this.registryKey, Identifier.fromNamespaceAndPath(this.modid, path));
    }

    public TagKey<T> createTagKey(Identifier location) {
        return TagKey.create(this.registryKey, location);
    }

    public void register(IEventBus bus) {
        bus.addListener(this::addEntries);
    }

    @SuppressWarnings("unchecked")
    private void addEntries(RegisterEvent event) {
        if (!event.getRegistryKey().equals(this.registryKey)) return;
        this.seenRegisterEvent = true;
        IForgeRegistry<T> registry = event.getForgeRegistry();
        for (Map.Entry<RegistryObject<T>, Supplier<? extends T>> e : this.entries.entrySet()) {
            Identifier id = e.getKey().getId();
            PendingIds.run(ResourceKey.create(this.registryKey, id), () -> {
                T value = e.getValue().get();
                registry.register(id, value);
                e.getKey().set(value);
            });
        }
    }

    public Collection<RegistryObject<T>> getEntries() {
        return Collections.unmodifiableSet(this.entries.keySet());
    }

    public ResourceKey<? extends Registry<T>> getRegistryKey() {
        return this.registryKey;
    }

    public Identifier getRegistryName() {
        return this.registryKey.identifier();
    }

    public String getNamespace() {
        return this.modid;
    }
}
