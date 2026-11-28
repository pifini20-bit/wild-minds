package com.wildminds.port.neoforged.neoforge.capabilities;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * Stands in for NeoForge's patch on ServerLevel that keeps block capability caches' invalidation listeners: listeners
 * per level and position, dropped once they report they are no longer needed ({@code onInvalidate} returns false).
 */
public final class CapabilityListeners {
    private static final Map<Level, Map<BlockPos, List<ICapabilityInvalidationListener>>> LISTENERS = new WeakHashMap<>();

    public static synchronized void register(ServerLevel level, BlockPos pos, ICapabilityInvalidationListener listener) {
        LISTENERS.computeIfAbsent(level, l -> new HashMap<>()).computeIfAbsent(pos.immutable(), p -> new ArrayList<>()).add(listener);
    }

    public static synchronized void invalidate(Level level, BlockPos pos) {
        Map<BlockPos, List<ICapabilityInvalidationListener>> byPos = LISTENERS.get(level);
        if (byPos == null) return;
        List<ICapabilityInvalidationListener> list = byPos.get(pos);
        if (list == null) return;
        list.removeIf(l -> !l.onInvalidate());
        if (list.isEmpty()) byPos.remove(pos);
    }

    public static synchronized void invalidate(Level level, ChunkPos chunk) {
        Map<BlockPos, List<ICapabilityInvalidationListener>> byPos = LISTENERS.get(level);
        if (byPos == null) return;
        for (BlockPos pos : List.copyOf(byPos.keySet())) {
            if (pos.getX() >> 4 == chunk.x() && pos.getZ() >> 4 == chunk.z()) invalidate(level, pos);
        }
    }

    private CapabilityListeners() {}
}
