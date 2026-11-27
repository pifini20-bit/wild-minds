package com.wildminds.port.forge.common.util;

import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Forge's LazyOptional: a capability value made on demand, which its owner can invalidate. */
public class LazyOptional<T> {
    private static final LazyOptional<Void> EMPTY = new LazyOptional<>(null);

    @Nullable private final NonNullSupplier<T> supplier;
    @Nullable private T resolved;
    private boolean isValid = true;
    private final Set<NonNullConsumer<LazyOptional<T>>> listeners = new HashSet<>();

    private LazyOptional(@Nullable NonNullSupplier<T> supplier) {
        this.supplier = supplier;
    }

    public static <T> LazyOptional<T> of(@Nullable NonNullSupplier<T> supplier) {
        return supplier == null ? empty() : new LazyOptional<>(supplier);
    }

    @SuppressWarnings("unchecked")
    public static <T> LazyOptional<T> empty() {
        return (LazyOptional<T>) EMPTY;
    }

    @SuppressWarnings("unchecked")
    public <X> LazyOptional<X> cast() {
        return (LazyOptional<X>) this;
    }

    @Nullable
    private T getValue() {
        if (!this.isValid || this.supplier == null) return null;
        if (this.resolved == null) this.resolved = Objects.requireNonNull(this.supplier.get(), "LazyOptional supplier gave null");
        return this.resolved;
    }

    public boolean isPresent() {
        return this.supplier != null && this.isValid;
    }

    public void ifPresent(NonNullConsumer<? super T> consumer) {
        T v = getValue();
        if (v != null) consumer.accept(v);
    }

    public <U> LazyOptional<U> lazyMap(NonNullFunction<? super T, ? extends U> mapper) {
        return isPresent() ? LazyOptional.of(() -> mapper.apply(getValue())) : empty();
    }

    public <U> Optional<U> map(NonNullFunction<? super T, ? extends U> mapper) {
        T v = getValue();
        return v == null ? Optional.empty() : Optional.ofNullable(mapper.apply(v));
    }

    public Optional<T> filter(NonNullPredicate<? super T> predicate) {
        T v = getValue();
        return v != null && predicate.test(v) ? Optional.of(v) : Optional.empty();
    }

    public Optional<T> resolve() {
        return Optional.ofNullable(getValue());
    }

    public T orElse(T other) {
        T v = getValue();
        return v != null ? v : other;
    }

    public T orElseGet(NonNullSupplier<? extends T> other) {
        T v = getValue();
        return v != null ? v : other.get();
    }

    public <X extends Throwable> T orElseThrow(NonNullSupplier<? extends X> exception) throws X {
        T v = getValue();
        if (v == null) throw exception.get();
        return v;
    }

    public T orElseThrow() {
        T v = getValue();
        if (v == null) throw new java.util.NoSuchElementException("No value present");
        return v;
    }

    public void addListener(NonNullConsumer<LazyOptional<T>> listener) {
        if (isPresent()) this.listeners.add(listener);
        else listener.accept(this);
    }

    public void removeListener(NonNullConsumer<LazyOptional<T>> listener) {
        this.listeners.remove(listener);
    }

    public void invalidate() {
        if (this.isValid && this != EMPTY) {
            this.isValid = false;
            this.listeners.forEach(l -> l.accept(this));
        }
    }
}
