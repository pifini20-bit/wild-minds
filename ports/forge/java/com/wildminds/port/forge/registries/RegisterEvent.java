package com.wildminds.port.forge.registries;

import com.wildminds.port.forge.eventbus.api.Event;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Forge's RegisterEvent: posted once per registry, in vanilla order, by the port's bootstrap. */
public class RegisterEvent extends Event {
    private final ResourceKey<? extends Registry<?>> registryKey;
    private final IForgeRegistry<?> registry;

    public RegisterEvent(ResourceKey<? extends Registry<?>> registryKey, IForgeRegistry<?> registry) {
        this.registryKey = registryKey;
        this.registry = registry;
    }

    public ResourceKey<? extends Registry<?>> getRegistryKey() { return this.registryKey; }

    @Nullable
    @SuppressWarnings("unchecked")
    public <T> IForgeRegistry<T> getForgeRegistry() { return (IForgeRegistry<T>) this.registry; }

    @Nullable
    @SuppressWarnings("unchecked")
    public <T> Registry<T> getVanillaRegistry() { return (Registry<T>) this.registry.vanilla(); }

    @SuppressWarnings("unchecked")
    public <T> void register(ResourceKey<? extends Registry<T>> key, Identifier name, Supplier<T> value) {
        if (!this.registryKey.equals(key)) return;
        IForgeRegistry<T> r = (IForgeRegistry<T>) this.registry;
        PendingIds.run(ResourceKey.create(key, name), () -> r.register(name, value.get()));
    }

    public <T> void register(ResourceKey<? extends Registry<T>> key, Consumer<RegisterHelper<T>> consumer) {
        if (!this.registryKey.equals(key)) return;
        consumer.accept((name, value) -> register(key, name, () -> value));
    }

    @FunctionalInterface
    public interface RegisterHelper<T> {
        void register(Identifier name, T value);

        default void register(String name, T value) {
            register(Identifier.parse(name), value);
        }

        default void register(ResourceKey<T> key, T value) {
            register(key.identifier(), value);
        }
    }
}
