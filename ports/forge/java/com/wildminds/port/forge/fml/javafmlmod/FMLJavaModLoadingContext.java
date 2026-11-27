package com.wildminds.port.forge.fml.javafmlmod;

import com.wildminds.port.forge.eventbus.api.IEventBus;
import com.wildminds.port.forge.fml.ModLoadingContext;

/** Forge's FMLJavaModLoadingContext: the mod event bus of the mod being constructed. */
public class FMLJavaModLoadingContext {
    private static final FMLJavaModLoadingContext INSTANCE = new FMLJavaModLoadingContext();

    public static FMLJavaModLoadingContext get() {
        return INSTANCE;
    }

    public IEventBus getModEventBus() {
        return ModLoadingContext.get().getActiveContainer().getEventBus();
    }
}
