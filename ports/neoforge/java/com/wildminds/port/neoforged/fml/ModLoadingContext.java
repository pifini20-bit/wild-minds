package com.wildminds.port.neoforged.fml;

public final class ModLoadingContext {
    private static final ModLoadingContext INSTANCE = new ModLoadingContext();

    public static ModLoadingContext get() {
        return INSTANCE;
    }

    public ModContainer getActiveContainer() {
        return ModLoader.active();
    }

    public String getActiveNamespace() {
        ModContainer c = ModLoader.activeOrNull();
        return c == null ? "minecraft" : c.getModId();
    }

    private ModLoadingContext() {}
}
