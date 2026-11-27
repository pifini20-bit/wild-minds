package com.wildminds.port.forge.client.extensions.common;

import com.wildminds.port.forge.common.extensions.IForgeItem;
import net.minecraft.world.item.Item;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** What each item gave in {@link IForgeItem#initializeClient}, asked once. */
public final class ClientExtensions {
    private static final Map<Item, IClientItemExtensions> ITEMS = new ConcurrentHashMap<>();

    public static IClientItemExtensions item(Item item) {
        return ITEMS.computeIfAbsent(item, i -> {
            IClientItemExtensions[] out = {IClientItemExtensions.DEFAULT};
            if (i instanceof IForgeItem f) f.initializeClient(e -> out[0] = e);
            return out[0];
        });
    }

    private ClientExtensions() {}
}
