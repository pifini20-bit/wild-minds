package com.wildminds.liveengine.platform.fabric;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.platform.net.Channel;
import com.wildminds.liveengine.platform.net.NetworkFactory;
import com.wildminds.liveengine.platform.net.PacketContext;

/**
 * The engine's channels on Fabric: each message is a play payload of its own ({@code <channel namespace>:<channel
 * path>/<name>}) carrying the message object, written and read by the message's own encoder and decoder.
 */
final class FabricNetwork implements NetworkFactory {
   @Override
   public Channel channel(Identifier id, String protocolVersion, boolean optional) {
      return new FabricChannel(id);
   }

   /** A message on the wire: its payload type and the message itself. */
   record Message(CustomPacketPayload.Type<Message> payloadType, Object message) implements CustomPacketPayload {
      @Override
      public Type<? extends CustomPacketPayload> type() {
         return this.payloadType;
      }
   }

   static final class FabricChannel implements Channel {
      private final Identifier id;
      private final Map<Class<?>, CustomPacketPayload.Type<Message>> types = new HashMap<>();

      FabricChannel(Identifier id) {
         this.id = id;
      }

      private <T> CustomPacketPayload.Type<Message> type(String name, Class<T> type, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder,
         boolean toServer) {
         if (!Identifier.isValidPath(name) || this.types.containsKey(type)) {
            throw new IllegalArgumentException("Message name '" + name + "' of " + type.getName() + " is not a valid resource path, or is taken on this channel");
         }
         CustomPacketPayload.Type<Message> payload = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(this.id.getNamespace(), this.id.getPath() + "/" + name));
         StreamCodec<RegistryFriendlyByteBuf, Message> codec = StreamCodec.of(
            (buf, m) -> encoder.accept(type.cast(m.message()), buf), buf -> new Message(payload, decoder.apply(buf)));
         if (toServer) {
            PayloadTypeRegistry.serverboundPlay().register(payload, codec);
         } else {
            PayloadTypeRegistry.clientboundPlay().register(payload, codec);
         }
         this.types.put(type, payload);
         return payload;
      }

      @Override
      public <T> void toServer(String name, Class<T> type, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder,
         BiConsumer<T, PacketContext> handler) {
         CustomPacketPayload.Type<Message> payload = this.type(name, type, encoder, decoder, true);
         ServerPlayNetworking.registerGlobalReceiver(payload, (m, context) -> handler.accept(type.cast(m.message()), new PacketContext() {
            @Override
            public void enqueueWork(Runnable work) {
               context.server().execute(work);
            }

            @Nullable
            @Override
            public ServerPlayer sender() {
               return context.player();
            }
         }));
      }

      @Override
      public <T> void toClient(String name, Class<T> type, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder,
         BiConsumer<T, PacketContext> handler) {
         CustomPacketPayload.Type<Message> payload = this.type(name, type, encoder, decoder, false);
         if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            FabricClientNetwork.receive(payload, m -> handler.accept(type.cast(m.message()), FabricClientNetwork.CONTEXT));
         }
      }

      private Message wrap(Object message) {
         CustomPacketPayload.Type<Message> type = this.types.get(message.getClass());
         if (type == null) {
            throw new IllegalArgumentException(message.getClass().getName() + " is not a message of channel " + this.id);
         }
         return new Message(type, message);
      }

      @Override
      public void sendToServer(Object message) {
         FabricClientNetwork.send(this.wrap(message));
      }

      @Override
      public void sendToPlayer(Object message, ServerPlayer player) {
         ServerPlayNetworking.send(player, this.wrap(message));
      }

      @Override
      public void sendToAll(Object message) {
         // (no server here: called on the server thread, so the players come from the first one's server)
         Message m = this.wrap(message);
         net.minecraft.server.MinecraftServer server = FabricServices.server();
         if (server != null) {
            for (ServerPlayer player : PlayerLookup.all(server)) {
               ServerPlayNetworking.send(player, m);
            }
         }
      }

      @Override
      public void sendToTracking(Object message, Entity entity) {
         Message m = this.wrap(message);
         for (ServerPlayer player : PlayerLookup.tracking(entity)) {
            ServerPlayNetworking.send(player, m);
         }
      }

      @Override
      public void sendToTrackingAndSelf(Object message, Entity entity) {
         Message m = this.wrap(message);
         for (ServerPlayer player : PlayerLookup.tracking(entity)) {
            if (player != entity) {
               ServerPlayNetworking.send(player, m);
            }
         }
         if (entity instanceof ServerPlayer self) {
            ServerPlayNetworking.send(self, m);
         }
      }

      @Override
      public void sendToNear(Object message, ServerLevel level, double x, double y, double z, double radius) {
         Message m = this.wrap(message);
         for (ServerPlayer player : PlayerLookup.around(level, new Vec3(x, y, z), radius)) {
            ServerPlayNetworking.send(player, m);
         }
      }
   }
}
