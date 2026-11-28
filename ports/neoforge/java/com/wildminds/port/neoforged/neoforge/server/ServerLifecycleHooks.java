package com.wildminds.port.neoforged.neoforge.server;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

/** NeoForge's ServerLifecycleHooks, reduced to the running server (tracked through Fabric's lifecycle events). */
public final class ServerLifecycleHooks {
    @Nullable
    private static volatile MinecraftServer currentServer;

    static {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> currentServer = server);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> currentServer = null);
    }

    /** Called by the port's bootstrap so the listeners exist before any server starts. */
    public static void init() {
    }

    @Nullable
    public static MinecraftServer getCurrentServer() {
        return currentServer;
    }

    private ServerLifecycleHooks() {}
}
