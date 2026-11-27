package com.wildminds.port.forge.common.util;

@FunctionalInterface
public interface NonNullFunction<T, R> {
    R apply(T t);
}
