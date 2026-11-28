package com.wildminds;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.liveengine.FaunaMind;
import com.wildminds.liveengine.Representation;
import com.wildminds.liveengine.Reservoirs;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/**
 * What a creature remembers across a world's save and load (saved with it): the players and the kin it knows and how
 * it feels about each (familiarity, fear, anger), and its needs. So a cow you tended stays easy with you, a horse you
 * struck stays wary of you, and a villager's friends are still its friends tomorrow. Kept up to date every ten seconds.
 */
public final class Memories {
   /** One it remembers. */
   public record Known(String id, boolean player, boolean kin, String name, float familiarity, float alarm, float anger) {
      static final Codec<Known> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.STRING.fieldOf("id").forGetter(Known::id),
         Codec.BOOL.optionalFieldOf("player", false).forGetter(Known::player),
         Codec.BOOL.optionalFieldOf("kin", false).forGetter(Known::kin),
         Codec.STRING.optionalFieldOf("name", "").forGetter(Known::name),
         Codec.FLOAT.optionalFieldOf("familiarity", 0.0F).forGetter(Known::familiarity),
         Codec.FLOAT.optionalFieldOf("alarm", 0.0F).forGetter(Known::alarm),
         Codec.FLOAT.optionalFieldOf("anger", 0.0F).forGetter(Known::anger)
      ).apply(i, Known::new));
   }

   /** All it remembers, and its needs. */
   public record Saved(List<Known> known, float fatigue, float hunger, float thirst) {
      static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Known.CODEC.listOf().fieldOf("known").forGetter(Saved::known),
         Codec.FLOAT.optionalFieldOf("fatigue", 0.0F).forGetter(Saved::fatigue),
         Codec.FLOAT.optionalFieldOf("hunger", 0.0F).forGetter(Saved::hunger),
         Codec.FLOAT.optionalFieldOf("thirst", 0.0F).forGetter(Saved::thirst)
      ).apply(i, Saved::new));
   }

   public static final AttachmentType<Saved> MEMORY = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "memory"),
      b -> b.persistent(Saved.CODEC));
   static final int KEPT = 48;

   private Memories() {
   }

   public static void init() {
      // (the attachment is made with the class)
   }

   /** A mind just made: what its body remembers from before comes back to it. */
   public static void restore(FaunaMind mind, Entity body) {
      Saved saved = body.getAttached(MEMORY);
      if (saved == null || !Config.get.memory.persistent) {
         return;
      }

      for (Known k : saved.known()) {
         try {
            mind.knowledge().restore(UUID.fromString(k.id()), k.player(), k.kin(), k.name(), k.familiarity(), k.alarm(), k.anger(), mind.age());
         } catch (IllegalArgumentException e) {
            // (a bad id: forgotten)
         }
      }

      mind.reservoirs().set(Reservoirs.FATIGUE, saved.fatigue());
      mind.reservoirs().set(Reservoirs.HUNGER, saved.hunger());
      mind.reservoirs().set(Reservoirs.THIRST, saved.thirst());
   }

   /** Its body keeps what its mind would remember (every ten seconds, so a save finds it current). */
   public static void keep(FaunaMind mind, Entity body) {
      if (mind.age() % 200L == 7L) {
         keepNow(mind, body);
      }
   }

   /** Its body keeps what its mind remembers, now. */
   public static void keepNow(FaunaMind mind, Entity body) {
      if (!Config.get.memory.persistent) {
         return;
      }

      List<Known> known = new ArrayList<>();
      for (Representation r : mind.knowledge().worthRemembering(KEPT)) {
         known.add(new Known(r.id().toString(), r.isPlayer(), r.kin(), r.name(), r.familiarity(), r.alarm(), r.anger()));
      }

      body.setAttached(MEMORY, new Saved(known, mind.reservoirs().level(Reservoirs.FATIGUE), mind.reservoirs().level(Reservoirs.HUNGER),
         mind.reservoirs().level(Reservoirs.THIRST)));
   }
}
