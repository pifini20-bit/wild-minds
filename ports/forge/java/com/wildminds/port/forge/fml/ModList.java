package com.wildminds.port.forge.fml;

import net.fabricmc.loader.api.FabricLoader;

import java.util.List;
import java.util.Optional;

/** Forge's ModList on Fabric: what is loaded, and the ported mods' containers. */
public final class ModList {
    private static final ModList INSTANCE = new ModList();

    public record ModInfo(String getModId, String getVersionString, String getDisplayName) {}

    public static ModList get() {
        return INSTANCE;
    }

    public boolean isLoaded(String modId) {
        return ModLoader.containers().containsKey(modId) || FabricLoader.getInstance().isModLoaded(modId);
    }

    public Optional<? extends ModContainer> getModContainerById(String modId) {
        ModContainer ported = ModLoader.containers().get(modId);
        if (ported != null) return Optional.of(ported);
        return FabricLoader.getInstance().getModContainer(modId).map(m -> new ModContainer(modId));
    }

    public Optional<ModInfo> getModFileById(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).map(m -> new ModInfo(modId,
                m.getMetadata().getVersion().getFriendlyString(), m.getMetadata().getName()));
    }

    public List<ModInfo> getMods() {
        return FabricLoader.getInstance().getAllMods().stream().map(m -> new ModInfo(m.getMetadata().getId(),
                m.getMetadata().getVersion().getFriendlyString(), m.getMetadata().getName())).toList();
    }

    public int size() {
        return FabricLoader.getInstance().getAllMods().size();
    }

    private ModList() {}
}
