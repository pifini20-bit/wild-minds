package com.wildminds.port.forge.common;

import com.wildminds.port.forge.eventbus.api.EventBus;
import com.wildminds.port.forge.eventbus.api.IEventBus;

/** Forge's MinecraftForge: the game event bus, fed by the port's Fabric event bridges and mixins. */
public final class MinecraftForge {
    public static final IEventBus EVENT_BUS = new EventBus();

    private MinecraftForge() {}
}
