package com.wildminds.port.forge.registries;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Forge's RegistryObject: a registry entry by name, resolved once it is registered. */
public final class RegistryObject<T> implements Supplier<T> {
    private final Identifier name;
    @Nullable private final ResourceKey<T> key;
    private final IForgeRegistry<?> registry;
    @Nullable private T value;

    @SuppressWarnings("unchecked")
    RegistryObject(Identifier name, IForgeRegistry<?> registry) {
        this.name = name;
        this.registry = registry;
        this.key = ResourceKey.create((ResourceKey<? extends Registry<T>>) (Object) registry.getRegistryKey(), name);
    }

    public static <T, U extends T> RegistryObject<U> create(Identifier name, IForgeRegistry<T> registry) {
        return new RegistryObject<>(name, registry);
    }

    public static <T, U extends T> RegistryObject<U> create(Identifier name, ResourceKey<? extends Registry<T>> registryKey, String modid) {
        return new RegistryObject<>(name, ForgeRegistries.byKey(registryKey));
    }

    public static <T, U extends T> RegistryObject<U> createOptional(Identifier name, ResourceKey<? extends Registry<T>> registryKey, String modid) {
        return create(name, registryKey, modid);
    }

    void set(T value) {
        this.value = value;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T get() {
        if (this.value == null) {
            Object v = this.registry.getValue(this.name);
            if (v == null) throw new NullPointerException("Registry Object not present: " + this.name);
            this.value = (T) v;
        }
        return this.value;
    }

    public Identifier getId() { return this.name; }
    @Nullable public ResourceKey<T> getKey() { return this.key; }

    public boolean isPresent() {
        return this.value != null || this.registry.containsKey(this.name);
    }

    @SuppressWarnings("unchecked")
    public Optional<Holder<T>> getHolder() {
        return ((IForgeRegistry<T>) this.registry).getHolder(this.name);
    }

    public void ifPresent(Consumer<? super T> consumer) { if (isPresent()) consumer.accept(get()); }
    public Optional<T> filter(Predicate<? super T> p) { return isPresent() && p.test(get()) ? Optional.of(get()) : Optional.empty(); }
    public <U> Optional<U> map(Function<? super T, ? extends U> f) { return isPresent() ? Optional.ofNullable(f.apply(get())) : Optional.empty(); }
    public T orElse(T other) { return isPresent() ? get() : other; }
    public T orElseGet(Supplier<? extends T> other) { return isPresent() ? get() : other.get(); }
    public Optional<T> asOptional() { return isPresent() ? Optional.of(get()) : Optional.empty(); }

    @Override
    public boolean equals(Object o) {
        return o instanceof RegistryObject<?> r && r.name.equals(this.name) && Objects.equals(r.registry.getRegistryName(), this.registry.getRegistryName());
    }

    @Override
    public int hashCode() {
        return this.name.hashCode();
    }

    @Override
    public String toString() {
        return "RegistryObject[" + this.name + "]";
    }
}
