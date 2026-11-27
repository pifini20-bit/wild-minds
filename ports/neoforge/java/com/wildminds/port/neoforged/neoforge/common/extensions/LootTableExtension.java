package com.wildminds.port.neoforged.neoforge.common.extensions;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootPool;
import org.jetbrains.annotations.Nullable;

/**
 * What NeoForge's patch adds to LootTable (injected; implemented by {@code LootTableMixin}): pools by name, adding and
 * removing pools, and the table's id. Vanilla pools have no names, so a pool is named by its index ("pool0", ...),
 * and "main" is the first pool, as NeoForge names unnamed pools.
 */
public interface LootTableExtension {
    @Nullable
    default LootPool getPool(String name) {
        throw new IllegalStateException("LootTableMixin not applied");
    }

    @Nullable
    default LootPool removePool(String name) {
        throw new IllegalStateException("LootTableMixin not applied");
    }

    default void addPool(LootPool pool) {
        throw new IllegalStateException("LootTableMixin not applied");
    }

    @Nullable
    default Identifier getLootTableId() {
        throw new IllegalStateException("LootTableMixin not applied");
    }

    default void setLootTableId(Identifier id) {
        throw new IllegalStateException("LootTableMixin not applied");
    }
}
