package com.wildminds.port.neoforged.compat.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Client-only: the client's level (kept apart so common code loads no client classes). */
public final class ClientLevelAccess {
    @Nullable
    public static Level level() {
        return Minecraft.getInstance().level;
    }

    private ClientLevelAccess() {}
}
