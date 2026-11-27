package com.wildminds.port.forge.network;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Forge's PacketDistributor . */
public final class PacketDistributor<T> {
    public static final PacketDistributor<ServerPlayer> PLAYER = new PacketDistributor<>(player -> List.of(player));
    public static final PacketDistributor<net.minecraft.world.entity.Entity> TRACKING_ENTITY = new PacketDistributor<>(PlayerLookup::tracking);
    public static final PacketDistributor<net.minecraft.world.entity.Entity> TRACKING_ENTITY_AND_SELF = new PacketDistributor<>(entity -> {
        java.util.List<ServerPlayer> out = new java.util.ArrayList<>(PlayerLookup.tracking(entity));
        if (entity instanceof ServerPlayer p && !out.contains(p)) out.add(p);
        return out;
    });
    public static final PacketDistributor<Void> ALL = new PacketDistributor<>(v -> com.wildminds.port.forge.server.ServerLifecycleHooks.getCurrentServer() == null
            ? List.of() : com.wildminds.port.forge.server.ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers());
    public static final PacketDistributor<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>> DIMENSION = new PacketDistributor<>(key -> {
        var server = com.wildminds.port.forge.server.ServerLifecycleHooks.getCurrentServer();
        var level = server == null ? null : server.getLevel(key);
        return level == null ? List.of() : PlayerLookup.level(level);
    });
    public static final PacketDistributor<LevelChunk> TRACKING_CHUNK = new PacketDistributor<>(chunk ->
            chunk.getLevel() instanceof ServerLevel level ? PlayerLookup.tracking(level, chunk.getPos()) : List.of());

    public record PacketTarget(Collection<ServerPlayer> players) {}

    private final Function<T, Collection<ServerPlayer>> players;

    private PacketDistributor(Function<T, Collection<ServerPlayer>> players) {
        this.players = players;
    }

    public PacketTarget noArg() {
        return new PacketTarget(this.players.apply(null));
    }

    public PacketTarget with(Supplier<T> target) {
        return new PacketTarget(this.players.apply(target.get()));
    }
}
