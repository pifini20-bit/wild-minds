package com.wildminds.port.neoforged.neoforge.network.registration;

import com.wildminds.port.neoforged.neoforge.network.handling.IPayloadContext;
import com.wildminds.port.neoforged.neoforge.network.handling.IPayloadHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * NeoForge's payload registrar on Fabric networking: payload types go in Fabric's play-phase type registry, server
 * bound handlers are registered at once, client bound ones are kept for the client half of the port
 * ({@link #CLIENT_HANDLERS}, registered by its client entrypoint).
 */
public final class PayloadRegistrar {
    /** Client bound handlers: the client entrypoint registers each with ClientPlayNetworking. */
    public static final List<ClientHandler<?>> CLIENT_HANDLERS = new ArrayList<>();
    /** Set by the client entrypoint once it has registered the handlers made so far; later ones register at once. */
    public static Consumer<ClientHandler<?>> clientRegistration = CLIENT_HANDLERS::add;

    public record ClientHandler<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, IPayloadHandler<T> handler) {}

    private final String version;

    public PayloadRegistrar(String version) {
        this.version = version;
    }

    public PayloadRegistrar versioned(String version) {
        return new PayloadRegistrar(version);
    }

    public PayloadRegistrar optional() {
        return this;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        clientRegistration.accept(new ClientHandler<>(type, handler));
        return this;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        return this;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        PayloadTypeRegistry.serverboundPlay().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.handle(payload, new ServerContext(context.player())));
        return this;
    }

    public <T extends CustomPacketPayload> PayloadRegistrar playBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
        playToServer(type, codec, handler);
        clientRegistration.accept(new ClientHandler<>(type, handler));
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        return this;
    }

    private record ServerContext(ServerPlayer player) implements IPayloadContext {
        @Override
        public void reply(CustomPacketPayload payload) {
            ServerPlayNetworking.send(player, payload);
        }

        @Override
        public void disconnect(Component reason) {
            player.connection.disconnect(reason);
        }

        @Override
        public CompletableFuture<Void> enqueueWork(Runnable task) {
            return player.level().getServer().submit(task);
        }

        @Override
        public <T> CompletableFuture<T> enqueueWork(Supplier<T> task) {
            return player.level().getServer().submit(task);
        }

        @Override
        public PacketFlow flow() {
            return PacketFlow.SERVERBOUND;
        }
    }
}
