package com.otectus.immersivesmithing.port;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Forge's PacketDistributor (Immersive Smithing port), for the targets the mod uses. */
public final class PacketDistributor<T> {
    public static final PacketDistributor<ServerPlayer> PLAYER = new PacketDistributor<>(player -> List.of(player));
    public static final PacketDistributor<LevelChunk> TRACKING_CHUNK = new PacketDistributor<>(chunk ->
            chunk.getLevel() instanceof ServerLevel level ? PlayerLookup.tracking(level, chunk.getPos()) : List.of());

    public record PacketTarget(Collection<ServerPlayer> players) {}

    private final Function<T, Collection<ServerPlayer>> players;

    private PacketDistributor(Function<T, Collection<ServerPlayer>> players) {
        this.players = players;
    }

    public PacketTarget with(Supplier<T> target) {
        return new PacketTarget(this.players.apply(target.get()));
    }
}
