package com.wildminds.net;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * What the server tells clients that have Wild Minds: a creature says something (a speech bubble over its head, a shout,
 * a thought, or an emote), and how the villagers near a player are (their name, trade, mood and what they are doing).
 */
public final class Net {
   private Net() {
   }

   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(Say.TYPE, Say.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(Status.TYPE, Status.CODEC);
   }

   /** The kinds of bubble. */
   public static final byte SPEECH = 0;
   public static final byte SHOUT = 1;
   public static final byte THOUGHT = 2;
   public static final byte EMOTE = 3;

   /** {@code entityId} says {@code text} (a {@code kind} of bubble), for {@code ticks}; {@code tint} colours it (0: its kind's). */
   public record Say(int entityId, byte kind, Component text, int ticks, int tint) implements CustomPacketPayload {
      public static final Type<Say> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wildminds", "say"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Say> CODEC = StreamCodec.of((buf, s) -> {
         buf.writeVarInt(s.entityId);
         buf.writeByte(s.kind);
         ComponentSerialization.STREAM_CODEC.encode(buf, s.text);
         buf.writeVarInt(s.ticks);
         buf.writeInt(s.tint);
      }, buf -> new Say(buf.readVarInt(), buf.readByte(), ComponentSerialization.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readInt()));

      @Override
      public Type<Say> type() {
         return TYPE;
      }
   }

   /** One villager's state, as its status tag shows it. */
   public record Entry(int entityId, String name, Component job, byte mood, Component doing) {
   }

   /** The villagers near a player, and how they are. */
   public record Status(List<Entry> entries) implements CustomPacketPayload {
      public static final Type<Status> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wildminds", "status"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((buf, s) -> {
         buf.writeVarInt(s.entries.size());
         for (Entry e : s.entries) {
            buf.writeVarInt(e.entityId);
            buf.writeUtf(e.name, 64);
            ComponentSerialization.STREAM_CODEC.encode(buf, e.job);
            buf.writeByte(e.mood);
            ComponentSerialization.STREAM_CODEC.encode(buf, e.doing);
         }
      }, buf -> {
         int n = Math.min(buf.readVarInt(), 256);
         List<Entry> out = new ArrayList<>(n);
         for (int i = 0; i < n; i++) {
            out.add(new Entry(buf.readVarInt(), buf.readUtf(64), ComponentSerialization.STREAM_CODEC.decode(buf), buf.readByte(),
               ComponentSerialization.STREAM_CODEC.decode(buf)));
         }

         return new Status(out);
      });

      @Override
      public Type<Status> type() {
         return TYPE;
      }
   }
}
