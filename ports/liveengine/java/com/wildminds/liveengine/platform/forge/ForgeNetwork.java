package com.wildminds.liveengine.platform.forge;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import com.wildminds.port.forge.network.NetworkDirection;
import com.wildminds.port.forge.network.NetworkRegistry;
import com.wildminds.port.forge.network.PacketDistributor;
import com.wildminds.port.forge.network.NetworkEvent.Context;
import com.wildminds.port.forge.network.PacketDistributor.TargetPoint;
import com.wildminds.port.forge.network.simple.SimpleChannel;
import com.wildminds.liveengine.platform.net.Channel;
import com.wildminds.liveengine.platform.net.NetworkFactory;
import com.wildminds.liveengine.platform.net.PacketContext;

final class ForgeNetwork implements NetworkFactory {
   @Override
   public Channel channel(Identifier id, String protocolVersion, boolean optional) {
      Predicate<String> accepted = optional ? NetworkRegistry.acceptMissingOr(protocolVersion) : protocolVersion::equals;
      return new ForgeNetwork.ForgeChannel(NetworkRegistry.newSimpleChannel(id, () -> protocolVersion, accepted, accepted));
   }

   private static final class ForgeChannel implements Channel {
      private final SimpleChannel channel;
      private final Set<String> names = new HashSet<>();
      private int nextId;

      ForgeChannel(SimpleChannel channel) {
         this.channel = channel;
      }

      @Override
      public <T> void toServer(
         String name, Class<T> type, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder, BiConsumer<T, PacketContext> handler
      ) {
         this.register(name, type, encoder, decoder, handler, NetworkDirection.PLAY_TO_SERVER);
      }

      @Override
      public <T> void toClient(
         String name, Class<T> type, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder, BiConsumer<T, PacketContext> handler
      ) {
         this.register(name, type, encoder, decoder, handler, NetworkDirection.PLAY_TO_CLIENT);
      }

      private <T> void register(
         String name,
         Class<T> type,
         BiConsumer<T, FriendlyByteBuf> encoder,
         Function<FriendlyByteBuf, T> decoder,
         BiConsumer<T, PacketContext> handler,
         NetworkDirection direction
      ) {
         if (Identifier.isValidPath(name) && this.names.add(name)) {
            this.channel.registerMessage(this.nextId++, type, encoder, decoder, (message, source) -> {
               Context context = (Context)source.get();
               handler.accept((T)message, new ForgeNetwork.ForgeContext(context));
               context.setPacketHandled(true);
            }, Optional.of(direction));
         } else {
            throw new IllegalArgumentException(
               "Message name '" + name + "' of " + type.getName() + " is not a valid resource path, or is taken on this channel"
            );
         }
      }

      @Override
      public void sendToServer(Object message) {
         this.channel.sendToServer(message);
      }

      @Override
      public void sendToPlayer(Object message, ServerPlayer player) {
         this.channel.send(PacketDistributor.PLAYER.with(() -> player), message);
      }

      @Override
      public void sendToAll(Object message) {
         this.channel.send(PacketDistributor.ALL.noArg(), message);
      }

      @Override
      public void sendToTracking(Object message, Entity entity) {
         this.channel.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), message);
      }

      @Override
      public void sendToTrackingAndSelf(Object message, Entity entity) {
         this.channel.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
      }

      @Override
      public void sendToNear(Object message, ServerLevel level, double x, double y, double z, double radius) {
         this.channel.send(PacketDistributor.NEAR.with(() -> new TargetPoint(x, y, z, radius, level.dimension())), message);
      }
   }

   private record ForgeContext(Context context) implements PacketContext {
      @Override
      public void enqueueWork(Runnable work) {
         this.context.enqueueWork(work);
      }

      @Nullable
      @Override
      public ServerPlayer sender() {
         return this.context.getSender();
      }
   }
}
