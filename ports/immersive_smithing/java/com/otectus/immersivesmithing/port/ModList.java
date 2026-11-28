package com.otectus.immersivesmithing.port;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.util.List;
import java.util.Optional;

/** Forge's ModList on Fabric (Immersive Smithing port). */
public final class ModList {
    private static final ModList INSTANCE = new ModList();

    public record ModInfo(String getModId, String getVersionString, String getDisplayName) {
        public String getVersion() { return getVersionString; }
        public ModInfo getModInfo() { return this; }
    }

    public static ModList get() {
        return INSTANCE;
    }

    public boolean isLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public Optional<ModInfo> getModContainerById(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).map(ModList::info);
    }

    public List<ModInfo> getMods() {
        return FabricLoader.getInstance().getAllMods().stream().map(ModList::info).toList();
    }

    private static ModInfo info(ModContainer mod) {
        return new ModInfo(mod.getMetadata().getId(), mod.getMetadata().getVersion().getFriendlyString(), mod.getMetadata().getName());
    }

    private ModList() {}
}
