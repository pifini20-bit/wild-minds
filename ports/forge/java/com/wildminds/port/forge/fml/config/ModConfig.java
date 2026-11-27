package com.wildminds.port.forge.fml.config;

import com.wildminds.port.forge.common.ForgeConfigSpec;
import com.wildminds.port.forge.fml.ModContainer;
import net.fabricmc.loader.api.FabricLoader;

/** Forge's ModConfig: a spec, read from {@code config/<file>} (Fabric keeps server configs there too). */
public class ModConfig {
    public enum Type {
        COMMON, CLIENT, SERVER;

        public String extension() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private final Type type;
    private final ForgeConfigSpec spec;
    private final ModContainer container;
    private final String fileName;

    public ModConfig(Type type, ForgeConfigSpec spec, ModContainer container, String fileName) {
        this.type = type;
        this.spec = spec;
        this.container = container;
        this.fileName = fileName;
    }

    public void load() {
        this.spec.load(FabricLoader.getInstance().getConfigDir().resolve(this.fileName));
    }

    public Type getType() { return this.type; }
    public ForgeConfigSpec getSpec() { return this.spec; }
    public String getModId() { return this.container.getModId(); }
    public String getFileName() { return this.fileName; }
}
