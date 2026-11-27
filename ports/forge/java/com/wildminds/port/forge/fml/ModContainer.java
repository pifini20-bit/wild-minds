package com.wildminds.port.forge.fml;

import com.wildminds.port.forge.eventbus.api.EventBus;
import com.wildminds.port.forge.eventbus.api.IEventBus;
import com.wildminds.port.forge.fml.config.ModConfig;

import java.util.ArrayList;
import java.util.List;

/** Forge's ModContainer for one ported mod: its id and its mod event bus. */
public class ModContainer {
    private final String modId;
    private final IEventBus bus = new EventBus();
    final List<ModConfig> configs = new ArrayList<>();

    public ModContainer(String modId) {
        this.modId = modId;
    }

    public String getModId() {
        return this.modId;
    }

    public String getNamespace() {
        return this.modId;
    }

    public IEventBus getEventBus() {
        return this.bus;
    }

    public ModList.ModInfo getModInfo() {
        return ModList.get().getModContainerById(this.modId).map(ModContainer::getModInfo).orElse(new ModList.ModInfo(this.modId, "0", this.modId));
    }

    public void addConfig(ModConfig config) {
        this.configs.add(config);
    }
}
