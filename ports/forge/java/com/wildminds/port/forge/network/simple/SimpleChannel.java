package com.wildminds.port.forge.network.simple;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import com.wildminds.port.forge.network.NetworkDirection;
import com.wildminds.port.forge.network.NetworkEvent;
import com.wildminds.port.forge.network.PacketDistributor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Forge's SimpleChannel, on Fabric 26.2: every message goes through one payload type, a
 * discriminator and the message's own encoder and decoder. Handlers run on the receiving side's main thread.
 */
public final class SimpleChannel {
    public record Message(Object message) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return CHANNELS.get(this.message.getClass()).type;
        }
    }

    private record Entry<M>(int id, Class<M> type, BiConsumer<M, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, M> decoder,
                            BiConsumer<M, Supplier<NetworkEvent.Context>> handler, NetworkDirection direction) {}

    private static final Map<Class<?>, SimpleChannel> CHANNELS = new HashMap<>();
    private final CustomPacketPayload.Type<Message> type;
    private final List<Entry<?>> byId = new ArrayList<>();
    private final Map<Class<?>, Entry<?>> byType = new HashMap<>();
    private boolean registered;

    public SimpleChannel(Identifier id) {
        this.type = new CustomPacketPayload.Type<>(id);
        ALL.add(this);
    }

    public static SimpleChannel newSimpleChannel(Identifier id) {
        return new SimpleChannel(id);
    }

    public CustomPacketPayload.Type<Message> type() {
        return this.type;
    }

    private final StreamCodec<RegistryFriendlyByteBuf, Message> codec = new StreamCodec<>() {
        @Override
        public Message decode(RegistryFriendlyByteBuf buf) {
            Entry<?> entry = byId.get(buf.readVarInt());
            return new Message(entry.decoder().apply(buf));
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public void encode(RegistryFriendlyByteBuf buf, Message message) {
            Entry entry = byType.get(message.message().getClass());
            buf.writeVarInt(entry.id());
            entry.encoder().accept(message.message(), buf);
        }
    };

    /** Forge's registerMessage; the channel's payload type is registered with Fabric once the first message is added. */
    public <M> void registerMessage(int id, Class<M> type, BiConsumer<M, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, M> decoder,
                                    BiConsumer<M, Supplier<NetworkEvent.Context>> handler, java.util.Optional<NetworkDirection> direction) {
        new MessageBuilder<>(this, type, id, direction.orElse(null)).encoder(encoder).decoder(decoder).consumerMainThread(handler).add();
        register();
    }

    public <M> void registerMessage(int id, Class<M> type, BiConsumer<M, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, M> decoder,
                                    BiConsumer<M, Supplier<NetworkEvent.Context>> handler) {
        registerMessage(id, type, encoder, decoder, handler, java.util.Optional.empty());
    }

    /** To the player on the other end of a server-side connection. */
    public void sendTo(Object message, net.minecraft.network.Connection connection, NetworkDirection direction) {
        if (connection.getPacketListener() instanceof net.minecraft.server.network.ServerGamePacketListenerImpl game) {
            send(new PacketDistributor.PacketTarget(java.util.List.of(game.getPlayer())), message);
        }
    }

    /** All channels made, so the client half of the port can listen on each. */
    public static final java.util.List<SimpleChannel> ALL = new java.util.concurrent.CopyOnWriteArrayList<>();

    public <M> MessageBuilder<M> messageBuilder(Class<M> type, int id, NetworkDirection direction) {
        return new MessageBuilder<>(this, type, id, direction);
    }

    /** Registers the payload type, both ways, and the server's receiver. Called once every message is added. */
    public void register() {
        if (this.registered) return;
        this.registered = true;
        PayloadTypeRegistry.clientboundPlay().register(this.type, this.codec);
        PayloadTypeRegistry.serverboundPlay().register(this.type, this.codec);
        ServerPlayNetworking.registerGlobalReceiver(this.type, (payload, context) ->
                context.server().execute(() -> this.handle(payload.message(), context.player())));
        clientRegistration.accept(this);
    }

    /** Runs a received message's handler; the sender is null on the client. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void handle(Object message, ServerPlayer sender) {
        Entry entry = this.byType.get(message.getClass());
        if (entry == null) return;
        NetworkEvent.Context context = new NetworkEvent.Context(sender);
        entry.handler().accept(message, (Supplier<NetworkEvent.Context>) () -> context);
    }

    public void send(PacketDistributor.PacketTarget target, Object message) {
        Message payload = new Message(message);
        for (ServerPlayer player : target.players()) {
            if (ServerPlayNetworking.canSend(player, this.type)) ServerPlayNetworking.send(player, payload);
        }
    }

    /** Client to server; the client half of the port sets this up. */
    public static java.util.function.Consumer<SimpleChannel> clientRegistration = channel -> {};

    public static java.util.function.Consumer<CustomPacketPayload> toServer = payload -> {};

    public void sendToServer(Object message) {
        toServer.accept(new Message(message));
    }

    public static final class MessageBuilder<M> {
        private final SimpleChannel channel;
        private final Class<M> type;
        private final int id;
        private final NetworkDirection direction;
        private BiConsumer<M, FriendlyByteBuf> encoder;
        private Function<FriendlyByteBuf, M> decoder;
        private BiConsumer<M, Supplier<NetworkEvent.Context>> handler;

        MessageBuilder(SimpleChannel channel, Class<M> type, int id, NetworkDirection direction) {
            this.channel = channel;
            this.type = type;
            this.id = id;
            this.direction = direction;
        }

        public MessageBuilder<M> encoder(BiConsumer<M, FriendlyByteBuf> encoder) {
            this.encoder = encoder;
            return this;
        }

        public MessageBuilder<M> decoder(Function<FriendlyByteBuf, M> decoder) {
            this.decoder = decoder;
            return this;
        }

        public MessageBuilder<M> consumerMainThread(BiConsumer<M, Supplier<NetworkEvent.Context>> handler) {
            this.handler = handler;
            return this;
        }

        public MessageBuilder<M> consumerNetworkThread(BiConsumer<M, Supplier<NetworkEvent.Context>> handler) {
            this.handler = handler;
            return this;
        }

        public void add() {
            Entry<M> entry = new Entry<>(this.id, this.type, this.encoder, this.decoder, this.handler, this.direction);
            while (this.channel.byId.size() <= this.id) this.channel.byId.add(null);
            this.channel.byId.set(this.id, entry);
            this.channel.byType.put(this.type, entry);
            CHANNELS.put(this.type, this.channel);
        }
    }
}
