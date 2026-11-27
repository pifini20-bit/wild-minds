package com.wildminds.port.neoforged.fml;

import com.wildminds.port.neoforged.bus.api.BusBuilder;
import com.wildminds.port.neoforged.bus.api.Event;
import com.wildminds.port.neoforged.bus.api.IEventBus;
import com.wildminds.port.neoforged.fml.config.ConfigTracker;
import com.wildminds.port.neoforged.fml.config.IConfigSpec;
import com.wildminds.port.neoforged.fml.config.ModConfig;
import com.wildminds.port.neoforged.fml.event.IModBusEvent;

import java.util.function.Supplier;

/** A ported mod: its id, its mod event bus, its configs. */
public class ModContainer {
    private final String modId;
    private final IEventBus eventBus;
    private final ModInfo info;

    public ModContainer(String modId, String displayName, String version) {
        this.modId = modId;
        this.eventBus = BusBuilder.builder().markerType(IModBusEvent.class).allowPerPhasePost().build();
        this.info = new ModInfo(modId, displayName, version);
    }

    public String getModId() {
        return modId;
    }

    public String getNamespace() {
        return modId;
    }

    public ModInfo getModInfo() {
        return info;
    }

    public IEventBus getEventBus() {
        return eventBus;
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec spec) {
        registerConfig(type, spec, String.format("%s-%s.toml", modId, type.extension()));
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName) {
        if (spec.isEmpty()) return;
        ConfigTracker.INSTANCE.registerConfig(type, spec, this, fileName);
    }

    public <T> void registerExtensionPoint(Class<? extends T> point, Supplier<? extends T> extension) {
    }

    public <T> void registerExtensionPoint(Class<? extends T> point, T extension) {
    }

    public void acceptEvent(Event e) {
        if (e instanceof IModBusEvent) eventBus.post(e);
    }

    public record ModInfo(String getModId, String getDisplayName, String getVersionString) {
        public String getNamespace() {
            return getModId;
        }
    }
}
