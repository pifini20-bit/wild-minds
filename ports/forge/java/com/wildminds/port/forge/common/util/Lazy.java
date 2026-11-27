package com.wildminds.port.forge.common.util;

import java.util.function.Supplier;

/** Forge's Lazy: computed once, on first use. */
public interface Lazy<T> extends Supplier<T> {
    static <T> Lazy<T> of(Supplier<T> supplier) {
        return new Lazy<>() {
            private Supplier<T> source = supplier;
            private T value;

            @Override
            public synchronized T get() {
                if (this.source != null) {
                    this.value = this.source.get();
                    this.source = null;
                }
                return this.value;
            }
        };
    }

    static <T> Lazy<T> concurrentOf(Supplier<T> supplier) {
        return of(supplier);
    }
}
