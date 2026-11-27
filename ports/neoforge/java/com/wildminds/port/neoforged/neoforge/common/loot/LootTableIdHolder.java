package com.wildminds.port.neoforged.neoforge.common.loot;

import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * NeoForge keeps the id of the loot table being rolled on the LootContext (a patch). Here the port's loot modifier hook
 * (on Fabric's loot drop event, which knows the table's key) holds it for the thread while modifiers run.
 */
public final class LootTableIdHolder {
    private static final ThreadLocal<Identifier> CURRENT = new ThreadLocal<>();

    @Nullable
    public static Identifier current() {
        return CURRENT.get();
    }

    public static void set(@Nullable Identifier id) {
        if (id == null) CURRENT.remove();
        else CURRENT.set(id);
    }

    private LootTableIdHolder() {}
}
