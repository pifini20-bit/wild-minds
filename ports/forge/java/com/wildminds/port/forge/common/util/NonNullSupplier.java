package com.wildminds.port.forge.common.util;

@FunctionalInterface
public interface NonNullSupplier<T> {
    T get();
}
