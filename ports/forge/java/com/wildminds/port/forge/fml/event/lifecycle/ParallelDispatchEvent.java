package com.wildminds.port.forge.fml.event.lifecycle;

import com.wildminds.port.forge.eventbus.api.Event;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Forge's parallel lifecycle events; here everything runs on the main thread, so enqueued work runs at once. */
public class ParallelDispatchEvent extends Event {
    public CompletableFuture<Void> enqueueWork(Runnable work) {
        work.run();
        return CompletableFuture.completedFuture(null);
    }

    public <T> CompletableFuture<T> enqueueWork(Supplier<T> work) {
        return CompletableFuture.completedFuture(work.get());
    }
}
