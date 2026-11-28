package com.otectus.immersivesmithing.port;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import java.util.function.Supplier;

/** Forge's DistExecutor (Immersive Smithing port): the inner supplier is only resolved on the given side. */
public final class DistExecutor {
    public static void unsafeRunWhenOn(Dist dist, Supplier<Runnable> toRun) {
        boolean client = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
        if ((dist == Dist.CLIENT) == client) toRun.get().run();
    }

    private DistExecutor() {}
}
