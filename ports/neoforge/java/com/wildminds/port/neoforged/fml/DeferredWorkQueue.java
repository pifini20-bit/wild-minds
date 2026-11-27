package com.wildminds.port.neoforged.fml;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Fabric loads mods on one thread, so enqueued work simply runs now. */
public final class DeferredWorkQueue {
    public static final DeferredWorkQueue INSTANCE = new DeferredWorkQueue();

    public CompletableFuture<Void> enqueueWork(ModContainer container, Runnable work) {
        try {
            work.run();
            return CompletableFuture.completedFuture(null);
        } catch (Throwable t) {
            return CompletableFuture.failedFuture(t);
        }
    }

    public <T> CompletableFuture<T> enqueueWork(ModContainer container, Supplier<T> work) {
        try {
            return CompletableFuture.completedFuture(work.get());
        } catch (Throwable t) {
            return CompletableFuture.failedFuture(t);
        }
    }

    private DeferredWorkQueue() {}
}
