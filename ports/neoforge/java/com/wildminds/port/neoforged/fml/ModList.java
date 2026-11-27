package com.wildminds.port.neoforged.fml;

import net.fabricmc.loader.api.FabricLoader;

import java.util.Optional;

/** Mods known to Fabric, plus the ported mods (which live inside the Wild Minds jar). */
public final class ModList {
    private static final ModList INSTANCE = new ModList();

    public static ModList get() {
        return INSTANCE;
    }

    public boolean isLoaded(String modId) {
        return ModLoader.containers().containsKey(modId) || FabricLoader.getInstance().isModLoaded(modId);
    }

    public Optional<? extends ModContainer> getModContainerById(String modId) {
        return Optional.ofNullable(ModLoader.containers().get(modId));
    }

    public int size() {
        return FabricLoader.getInstance().getAllMods().size();
    }

    private ModList() {}
}
