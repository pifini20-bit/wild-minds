package com.wildminds.port.forge.server;

import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

public final class ServerLifecycleHooks {
    @Nullable
    private static volatile MinecraftServer server;

    @Nullable
    public static MinecraftServer getCurrentServer() {
        return server;
    }

    public static void setCurrentServer(@Nullable MinecraftServer s) {
        server = s;
    }

    private ServerLifecycleHooks() {}
}
