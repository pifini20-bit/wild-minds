package com.wildminds.villager;

import java.util.Map;
import java.util.WeakHashMap;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.entity.npc.villager.Villager;

/** Who is talking with whom, and whose turn it is to speak. */
public final class Conversations {
   private static final Map<Villager, Talk> TALKS = new WeakHashMap<>();

   /** One conversation, shared by the two. */
   static final class Talk {
      final Villager a;
      final Villager b;
      Villager speaking;
      long turnEnds;
      /** The tone of the opener said last, awaiting its reply (null: none awaited). */
      @Nullable String tone;

      Talk(Villager a, Villager b) {
         this.a = a;
         this.b = b;
         this.speaking = a;
      }

      Villager other(Villager v) {
         return v == this.a ? this.b : this.a;
      }
   }

   private Conversations() {
   }

   static void begin(Villager a, Villager b) {
      Talk t = new Talk(a, b);
      TALKS.put(a, t);
      TALKS.put(b, t);
   }

   static @Nullable Talk of(Villager v) {
      return TALKS.get(v);
   }

   /** Whom {@code v} is talking with, if anyone. */
   public static @Nullable Villager partnerOf(Villager v) {
      Talk t = TALKS.get(v);
      return t == null ? null : t.other(v);
   }

   /** Ends {@code v}'s conversation, for both of them. */
   public static void end(Villager v) {
      Talk t = TALKS.remove(v);
      if (t != null) {
         TALKS.remove(t.other(v), t);
      }
   }
}
