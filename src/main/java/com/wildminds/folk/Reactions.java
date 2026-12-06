package com.wildminds.folk;

import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The Wild Folk notice what goes on about them: a potion working on a player beside them ("Whoa, you're quick!"), the
 * weather turning, and, once they are fond enough of you, a small present now and then.
 */
public final class Reactions {
   private static final int EVERY = 40;
   private static final double NOTICE = 10.0;
   /** how long a folk keeps quiet after reacting, in ticks */
   private static final long QUIET = 400L;
   /** a present at most once a day, from each of them to each player */
   private static final long DAY = 24000L;
   private static final int FOND = 16;

   private static final Map<UUID, Set<Holder<MobEffect>>> EFFECTS = new HashMap<>();
   private static final Map<UUID, Long> SPOKE = new HashMap<>();
   private static final Map<String, Long> GAVE = new HashMap<>();
   private static final Map<Level, Integer> SKY = new java.util.WeakHashMap<>();

   private static final List<Item> PRESENTS = List.of(Items.BREAD, Items.APPLE, Items.COOKIE, Items.DANDELION, Items.POPPY, Items.SWEET_BERRIES,
      Items.BAKED_POTATO, Items.HONEY_BOTTLE);

   private Reactions() {
   }

   public static void tick(MinecraftServer server) {
      if (server.getTickCount() % EVERY != 0 || !com.wildminds.Config.get.folk.reactions) {
         return;
      }

      long now = server.overworld().getGameTime();
      for (ServerLevel level : server.getAllLevels()) {
         for (ServerPlayer p : level.players()) {
            List<Villager> near = Folk.near(level, new AABB(p.blockPosition()).inflate(NOTICE), v -> v.isAlive() && !v.isSleeping());
            if (near.isEmpty()) {
               EFFECTS.remove(p.getUUID());
               continue;
            }

            effects(level, p, near, now);
            present(level, p, near, now);
         }

         weather(level, now);
      }
   }

   private static boolean quiet(Villager v, long now) {
      Long last = SPOKE.get(v.getUUID());
      return last != null && now - last < QUIET;
   }

   private static void speak(Villager v, long now, String line) {
      SPOKE.put(v.getUUID(), now);
      Speech.say(v, Net.SPEECH, Component.literal(line), 80 + line.length() * 2);
   }

   /** A potion that has just taken hold of the player. */
   private static void effects(ServerLevel level, ServerPlayer p, List<Villager> near, long now) {
      Set<Holder<MobEffect>> had = EFFECTS.getOrDefault(p.getUUID(), Set.of());
      Set<Holder<MobEffect>> has = new HashSet<>(p.getActiveEffectsMap().keySet());
      EFFECTS.put(p.getUUID(), has);
      Villager who = near.stream().filter(v -> !quiet(v, now)).min(java.util.Comparator.comparingDouble(v -> v.distanceToSqr(p))).orElse(null);
      if (who == null) {
         return;
      }

      for (Holder<MobEffect> e : has) {
         if (had.contains(e)) {
            continue;
         }

         speak(who, now, said(who, e));
         who.getLookControl().setLookAt(p);
         return;
      }
   }

   static String said(Villager v, Holder<MobEffect> e) {
      if (e.is(MobEffects.SPEED)) {
         return Pastime.pick(v, "Whoa, you're quick!", "Slow down, I can't keep up with you!");
      } else if (e.is(MobEffects.INVISIBILITY)) {
         return Pastime.pick(v, "Where did you go?", "Hello? Did you just... vanish?");
      } else if (e.is(MobEffects.NIGHT_VISION)) {
         return Pastime.pick(v, "Your eyes are glowing!", "Can you see in the dark now?");
      } else if (e.is(MobEffects.GLOWING)) {
         return Pastime.pick(v, "You're all lit up!", "Ha, you shine like a lantern.");
      } else if (e.is(MobEffects.LEVITATION) || e.is(MobEffects.SLOW_FALLING)) {
         return Pastime.pick(v, "You're floating!", "Is that... flying? Teach me!");
      } else if (e.is(MobEffects.STRENGTH)) {
         return Pastime.pick(v, "You look stronger. Show me your arm!", "Ooh, someone's been training.");
      } else if (e.is(MobEffects.REGENERATION)) {
         return Pastime.pick(v, "Your wounds are closing up!", "That looks like it feels better.");
      } else if (e.is(MobEffects.POISON) || e.is(MobEffects.WITHER)) {
         return Pastime.pick(v, "You look unwell! Are you alright?", "That doesn't look good. Be careful!");
      } else if (e.is(MobEffects.HUNGER)) {
         return Pastime.pick(v, "You must be starving.", "Your stomach is growling from here.");
      } else if (e.value().getCategory() == MobEffectCategory.HARMFUL) {
         return Pastime.pick(v, "Oh no, are you alright?", "You look a bit off. Sit for a while?");
      }

      return Pastime.pick(v, "Something's different about you.", "Ooh, what did you drink?");
   }

   /** Rain beginning or ending, or thunder, noticed by whoever is out in it. */
   private static void weather(ServerLevel level, long now) {
      int sky = level.isThundering() ? 2 : level.isRaining() ? 1 : 0;
      Integer was = SKY.put(level, sky);
      if (was == null || was == sky || level.players().isEmpty()) {
         return;
      }

      int said = 0;
      for (ServerPlayer p : level.players()) {
         for (Villager v : Folk.near(level, new AABB(p.blockPosition()).inflate(24.0), f -> f.isAlive() && !f.isSleeping())) {
            if (said >= 2 || quiet(v, now) || !level.canSeeSky(v.blockPosition())) {
               continue;
            }

            said++;
            speak(v, now, sky == 2 ? Pastime.pick(v, "That thunder is close!", "Did you see that sky?")
               : sky == 1 ? Pastime.pick(v, "Oh, it's starting to rain.", "I felt a drop!", "Rain! Good for the crops.")
               : Pastime.pick(v, "The rain's stopped. Look at that sky!", "Finally, some sun."));
         }
      }
   }

   /** A small present for a player the folk are fond of, once a day. */
   private static void present(ServerLevel level, ServerPlayer p, List<Villager> near, long now) {
      for (Villager v : near) {
         if (!(v instanceof WildFolk f) || f.travelling() || quiet(v, now) || p.distanceToSqr(v) > 16.0 || FolkMenu.halfHearts(v, p) < FOND) {
            continue;
         }

         String key = v.getUUID() + "/" + p.getUUID();
         Long last = GAVE.get(key);
         if (last != null && now - last < DAY) {
            continue;
         }

         GAVE.put(key, now);
         Item gift = PRESENTS.get(v.getRandom().nextInt(PRESENTS.size()));
         ItemStack stack = new ItemStack(gift, 1 + v.getRandom().nextInt(3));
         if (!p.getInventory().add(stack)) {
            p.drop(stack, false);
         }

         speak(v, now, Pastime.pick(v, "Here, I saved this for you!", "Take it, it's a gift.", "Made too many. Have one!"));
         v.playSound(Voices.YES, 1.0F, v.getVoicePitch());
         return;
      }
   }
}
