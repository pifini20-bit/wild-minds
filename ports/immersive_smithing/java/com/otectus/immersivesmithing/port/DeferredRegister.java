package com.otectus.immersivesmithing.port;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.function.Supplier;

/**
 * Forge's DeferredRegister (Immersive Smithing port). Entries are registered as soon as they are declared; while an
 * entry is made, {@link #PENDING} holds its key, so the block and item properties made for it get their id (see
 * mixin/PropertiesIdMixin), which 26.2 requires before construction.
 */
public final class DeferredRegister<T> {
    public static final ThreadLocal<ResourceKey<?>> PENDING = new ThreadLocal<>();
    private final Registry<T> registry;
    private final String namespace;

    private DeferredRegister(Registry<T> registry, String namespace) {
        this.registry = registry;
        this.namespace = namespace;
    }

    public static <T> DeferredRegister<T> create(Registry<T> registry, String namespace) {
        return new DeferredRegister<>(registry, namespace);
    }

    @SuppressWarnings("unchecked")
    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> key, String namespace) {
        return new DeferredRegister<>((Registry<T>) BuiltInRegistries.REGISTRY.getValue(key.identifier()), namespace);
    }

    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> supplier) {
        Identifier id = Identifier.fromNamespaceAndPath(this.namespace, name);
        ResourceKey<T> key = ResourceKey.create(this.registry.key(), id);
        ResourceKey<?> before = PENDING.get();
        PENDING.set(key);
        try {
            I value = supplier.get();
            Registry.register(this.registry, key, value);
            return new RegistryObject<>(id, value);
        } finally {
            PENDING.set(before);
        }
    }

    /** Forge registered on the mod bus; here everything is registered already. */
    public void register(Object bus) {
    }
}
