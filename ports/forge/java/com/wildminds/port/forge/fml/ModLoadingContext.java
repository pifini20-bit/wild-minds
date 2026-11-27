package com.wildminds.port.forge.fml;

import com.wildminds.port.forge.common.ForgeConfigSpec;
import com.wildminds.port.forge.fml.config.ModConfig;

/** Forge's ModLoadingContext: the mod being constructed, and its configs. */
public class ModLoadingContext {
    private static final ModLoadingContext INSTANCE = new ModLoadingContext();

    public static ModLoadingContext get() {
        return INSTANCE;
    }

    public ModContainer getActiveContainer() {
        return ModLoader.active();
    }

    public String getActiveNamespace() {
        return ModLoader.active().getModId();
    }

    public void registerConfig(ModConfig.Type type, ForgeConfigSpec spec) {
        registerConfig(type, spec, ModLoader.active().getModId() + "-" + type.extension() + ".toml");
    }

    public void registerConfig(ModConfig.Type type, ForgeConfigSpec spec, String fileName) {
        ModConfig config = new ModConfig(type, spec, ModLoader.active(), fileName);
        ModLoader.active().addConfig(config);
        config.load();
    }
}
