package com.wildminds.port.neoforged.fml.loading;

import com.wildminds.port.neoforged.api.distmarker.Dist;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public final class FMLLoader {
    private static final FMLLoader CURRENT = new FMLLoader();

    public static FMLLoader getCurrent() {
        return CURRENT;
    }

    public Dist getDist() {
        return FMLEnvironment.getDist();
    }

    public boolean isProduction() {
        return FMLEnvironment.isProduction();
    }

    public Path getGameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    private FMLLoader() {}
}
