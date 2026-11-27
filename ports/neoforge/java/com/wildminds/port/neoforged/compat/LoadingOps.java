package com.wildminds.port.neoforged.compat;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import org.jetbrains.annotations.Nullable;

/**
 * The ops a JSON data file is being parsed with (set by the port's SimpleJsonResourceReloadListener mixin while it
 * scans a directory). In 26.2 recipes load before the built-in registries' tags are bound, so code that parses
 * ingredients with ops of its own (Mantle's loadables) uses these, which see the reload's pending tags.
 */
public final class LoadingOps {
    private static final ThreadLocal<DynamicOps<JsonElement>> CURRENT = new ThreadLocal<>();

    @Nullable
    public static DynamicOps<JsonElement> current() {
        return CURRENT.get();
    }

    public static void set(@Nullable DynamicOps<JsonElement> ops) {
        if (ops == null) CURRENT.remove();
        else CURRENT.set(ops);
    }

    private LoadingOps() {}
}
