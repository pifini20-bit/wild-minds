package com.wildminds.port.neoforged.fml.loading;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public enum FMLPaths {
    GAMEDIR, MODSDIR, CONFIGDIR;

    public Path get() {
        return switch (this) {
            case GAMEDIR -> FabricLoader.getInstance().getGameDir();
            case MODSDIR -> FabricLoader.getInstance().getGameDir().resolve("mods");
            case CONFIGDIR -> FabricLoader.getInstance().getConfigDir();
        };
    }
}
