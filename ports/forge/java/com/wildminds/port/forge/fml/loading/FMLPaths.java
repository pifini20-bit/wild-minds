package com.wildminds.port.forge.fml.loading;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public enum FMLPaths {
    GAMEDIR, CONFIGDIR, MODSDIR;

    public Path get() {
        return switch (this) {
            case GAMEDIR -> FabricLoader.getInstance().getGameDir();
            case CONFIGDIR -> FabricLoader.getInstance().getConfigDir();
            case MODSDIR -> FabricLoader.getInstance().getGameDir().resolve("mods");
        };
    }
}
