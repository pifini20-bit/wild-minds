package com.wildminds.port.forge.common.capabilities;

import com.wildminds.port.forge.common.util.LazyOptional;
import com.wildminds.port.forge.common.util.NonNullSupplier;
import org.jetbrains.annotations.Nullable;

/** Forge's Capability: a named key for a kind of interface objects expose (items, fluids...). */
public final class Capability<T> {
    private final String name;

    Capability(String name) {
        this.name = name;
    }

    public String getName() {
        return this.name;
    }

    public boolean isRegistered() {
        return true;
    }

    public <R> LazyOptional<R> orEmpty(Capability<R> toCheck, LazyOptional<T> inst) {
        return this == toCheck ? inst.cast() : LazyOptional.empty();
    }

    public <R> LazyOptional<R> orEmpty(Capability<R> toCheck, NonNullSupplier<T> inst) {
        return this == toCheck ? LazyOptional.of(inst).cast() : LazyOptional.empty();
    }

    @Override
    public String toString() {
        return "Capability[" + this.name + "]";
    }
}
