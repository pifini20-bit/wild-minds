package com.otectus.immersivesmithing.port;

import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

/** Forge's RegistryObject (Immersive Smithing port). */
public final class RegistryObject<T> implements Supplier<T> {
    private final Identifier id;
    private final T value;

    RegistryObject(Identifier id, T value) {
        this.id = id;
        this.value = value;
    }

    @Override
    public T get() {
        return this.value;
    }

    public Identifier getId() {
        return this.id;
    }

    public boolean isPresent() {
        return true;
    }
}
