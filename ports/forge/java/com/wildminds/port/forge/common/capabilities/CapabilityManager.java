package com.wildminds.port.forge.common.capabilities;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Forge's CapabilityManager: one capability per type name. */
public final class CapabilityManager {
    private static final Map<String, Capability<?>> CAPS = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public static <T> Capability<T> get(CapabilityToken<T> token) {
        return (Capability<T>) CAPS.computeIfAbsent(token.getType(), Capability::new);
    }

    @SuppressWarnings("unchecked")
    static <T> Capability<T> get(Class<T> type) {
        return (Capability<T>) CAPS.computeIfAbsent(type.getName(), Capability::new);
    }

    private CapabilityManager() {}
}
