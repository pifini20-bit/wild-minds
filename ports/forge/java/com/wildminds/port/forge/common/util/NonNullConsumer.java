package com.wildminds.port.forge.common.util;

@FunctionalInterface
public interface NonNullConsumer<T> {
    void accept(T t);
}
