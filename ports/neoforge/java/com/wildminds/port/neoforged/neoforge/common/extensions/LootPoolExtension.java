package com.wildminds.port.neoforged.neoforge.common.extensions;

import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import org.jetbrains.annotations.Nullable;

/** What NeoForge's patch adds to LootPool (injected; implemented by {@code LootPoolMixin}): its name and rolls. */
public interface LootPoolExtension {
    @Nullable
    default String getName() {
        throw new IllegalStateException("LootPoolMixin not applied");
    }

    default NumberProvider getRolls() {
        throw new IllegalStateException("LootPoolMixin not applied");
    }

    default NumberProvider getBonusRolls() {
        throw new IllegalStateException("LootPoolMixin not applied");
    }
}
