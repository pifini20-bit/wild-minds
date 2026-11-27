package com.wildminds.net;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * A creature says something: a bubble over its head, drawn by the clients near it that have Wild Minds (within 32
 * blocks, tracking it). One line at a time: an ordinary line waits until the last has been up a while; a shout or an
 * emote cuts in.
 */
public final class Speech {
   /** How far a line carries. */
   static final double HEARD_WITHIN = 32.0;
   private static final Map<Entity, Long> SPOKE = new WeakHashMap<>();
   /** Tests (and anything else on the server) hear every line said. */
   public static final List<Consumer<Said>> LISTENERS = new ArrayList<>();

   /** A line said: who said it, the kind of bubble, and what. */
   public record Said(Entity who, byte kind, Component text) {
   }

   private Speech() {
   }

   /** Whether {@code who} has said something within the last {@code ticks}. */
   public static boolean spokeWithin(Entity who, int ticks) {
      Long at = SPOKE.get(who);
      return at != null && who.level().getGameTime() - at < ticks;
   }

   /** An ordinary line (speech or thought): said unless it spoke in the last two seconds. */
   public static boolean say(Entity who, byte kind, Component text, int ticks) {
      if (spokeWithin(who, 40)) {
         return false;
      }

      return force(who, kind, text, ticks, 0);
   }

   /** A line said now, whatever was said before (a shout, an emote, a turn in a conversation). */
   public static boolean force(Entity who, byte kind, Component text, int ticks, int tint) {
      if (who.level().isClientSide()) {
         return false;
      }

      SPOKE.put(who, who.level().getGameTime());
      Said said = new Said(who, kind, text);
      for (Consumer<Said> l : LISTENERS) {
         l.accept(said);
      }

      Net.Say payload = new Net.Say(who.getId(), kind, text, ticks, tint);
      for (ServerPlayer p : PlayerLookup.tracking(who)) {
         if (p.distanceToSqr(who) < HEARD_WITHIN * HEARD_WITHIN && ServerPlayNetworking.canSend(p, Net.Say.TYPE)) {
            ServerPlayNetworking.send(p, payload);
         }
      }

      if (who instanceof ServerPlayer self && ServerPlayNetworking.canSend(self, Net.Say.TYPE)) {
         ServerPlayNetworking.send(self, payload);
      }

      return true;
   }

   /** An emote over an animal's head ("!", "?", a note), coloured. */
   public static void emote(Entity who, String mark, int tint) {
      force(who, Net.EMOTE, Component.literal(mark), 40, tint);
   }
}
