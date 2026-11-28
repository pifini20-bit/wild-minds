package com.wildminds.villager;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.Villager;
import org.jspecify.annotations.Nullable;

/**
 * What has happened in a villager's life lately (saved with them): trades and with whom, who hurt them, neighbours who
 * died before them (and whether they were friends), being pushed about, dangers lived through. Their mood and what they
 * talk about come from it.
 */
public final class Life {
   public static final String TRADED = "traded";
   public static final String HURT = "hurt";
   public static final String SAW_DEATH = "saw_death";
   public static final String FRIEND_DIED = "friend_died";
   public static final String CROWDED = "crowded";
   public static final String DANGER = "danger";
   public static final String INSULTED = "insulted";
   public static final String PRAISED = "praised";
   public static final String MARRIED = "married";
   public static final String SPOUSE_DIED = "spouse_died";
   public static final String HUNGRY = "hungry";
   public static final String ATE = "ate";
   /** It rose a level in its trade (who: the rank). */
   public static final String ROSE = "rose";
   static final int KEPT = 16;

   /** One thing that happened: what, when (game time), and who it was about. */
   public record Event(String type, long time, String who) {
      static final Codec<Event> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.STRING.fieldOf("type").forGetter(Event::type),
         Codec.LONG.fieldOf("time").forGetter(Event::time),
         Codec.STRING.optionalFieldOf("who", "").forGetter(Event::who)
      ).apply(i, Event::new));
   }

   public static final AttachmentType<List<Event>> EVENTS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "life"),
      b -> b.persistent(Event.CODEC.listOf()));
   private static final Map<Villager, Life> LIVES = new WeakHashMap<>();
   private final Villager v;
   private final List<Event> events = new ArrayList<>();

   private Life(Villager v) {
      this.v = v;
      List<Event> saved = v.getAttached(EVENTS);
      if (saved != null) {
         this.events.addAll(saved);
      }
   }

   public static Life of(Villager v) {
      return LIVES.computeIfAbsent(v, Life::new);
   }

   /** Something happened. */
   public void note(String type, String who, long now) {
      this.events.add(new Event(type, now, who));
      while (this.events.size() > KEPT) {
         this.events.remove(0);
      }

      this.v.setAttached(EVENTS, List.copyOf(this.events));
   }

   public boolean within(String type, long ticks, long now) {
      return this.latest(type, ticks, now) != null;
   }

   public int count(String type, long ticks, long now) {
      int n = 0;
      for (Event e : this.events) {
         if (e.type().equals(type) && now - e.time() < ticks) {
            n++;
         }
      }

      return n;
   }

   /** The latest {@code type} within {@code ticks}, if any. */
   public @Nullable Event latest(String type, long ticks, long now) {
      for (int i = this.events.size() - 1; i >= 0; i--) {
         Event e = this.events.get(i);
         if (e.type().equals(type) && now - e.time() < ticks) {
            return e;
         }
      }

      return null;
   }

   public List<Event> events() {
      return this.events;
   }
}
