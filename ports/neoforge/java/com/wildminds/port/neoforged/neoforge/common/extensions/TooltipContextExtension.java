package com.wildminds.port.neoforged.neoforge.common.extensions;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * NeoForge's TooltipContext#level (injected into Item.TooltipContext). Vanilla's contexts don't carry the level, and
 * tooltips are built on the client, so this answers the client's level there and null on a server.
 */
public interface TooltipContextExtension {
    @Nullable
    default Level level() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? com.wildminds.port.neoforged.compat.client.ClientLevelAccess.level() : null;
    }
}
