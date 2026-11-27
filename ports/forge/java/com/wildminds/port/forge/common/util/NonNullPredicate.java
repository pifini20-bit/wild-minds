package com.wildminds.port.forge.common.util;

@FunctionalInterface
public interface NonNullPredicate<T> {
    boolean test(T t);
}
