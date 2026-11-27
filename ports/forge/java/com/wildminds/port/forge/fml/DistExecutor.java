package com.wildminds.port.forge.fml;

import com.wildminds.port.forge.api.distmarker.Dist;
import com.wildminds.port.forge.fml.loading.FMLEnvironment;

import java.util.concurrent.Callable;
import java.util.function.Supplier;

public final class DistExecutor {
    public static void unsafeRunWhenOn(Dist dist, Supplier<Runnable> toRun) {
        if (FMLEnvironment.dist == dist) toRun.get().run();
    }

    public static void safeRunWhenOn(Dist dist, Supplier<SafeRunnable> toRun) {
        if (FMLEnvironment.dist == dist) toRun.get().run();
    }

    public static <T> T unsafeCallWhenOn(Dist dist, Supplier<Callable<T>> toRun) {
        if (FMLEnvironment.dist != dist) return null;
        try {
            return toRun.get().call();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> T safeCallWhenOn(Dist dist, Supplier<SafeCallable<T>> toRun) {
        return unsafeCallWhenOn(dist, () -> toRun.get());
    }

    public static <T> T unsafeRunForDist(Supplier<Supplier<T>> client, Supplier<Supplier<T>> server) {
        return FMLEnvironment.dist == Dist.CLIENT ? client.get().get() : server.get().get();
    }

    public static <T> T safeRunForDist(Supplier<SafeSupplier<T>> client, Supplier<SafeSupplier<T>> server) {
        return FMLEnvironment.dist == Dist.CLIENT ? client.get().get() : server.get().get();
    }

    public interface SafeRunnable extends Runnable, java.io.Serializable {}
    public interface SafeCallable<T> extends Callable<T>, java.io.Serializable {}
    public interface SafeSupplier<T> extends Supplier<T>, java.io.Serializable {}

    private DistExecutor() {}
}
