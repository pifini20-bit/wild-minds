package com.wildminds.villager;

import com.wildminds.Config;
import com.wildminds.job.Products;
import com.wildminds.job.Work;
import com.wildminds.job.Workshop;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Meals. At lunch (about noon) and supper (towards evening) each villager has something to eat: a loaf from the baker's
 * shelf, a steak from the butcher's, fish from the fisherman's, whatever the village's cooks have ready, nearest first. It
 * holds it up, eats it (and is the better for it), and now and then says whose it was. What is eaten is gone from the
 * cook's shelf, so the cooks keep cooking (and their suppliers keep bringing). With nothing on any cook's shelf it goes
 * hungry: glum, slower at its work, and it says so; food handed to it then is more than welcome. A village with no cooks
 * at all lives on what it grows, as ever.
 */
public final class Meals {
   static final long LUNCH = 6000L;
   static final long SUPPER = 11000L;
   static final long LENGTH = 600L;
   static final long EAT = 50L;
   /** The meal each villager last had (or went without): the day, twice, and which. */
   private static final Map<Villager, Long> FED = new WeakHashMap<>();
   /** When (game time) each world's meal began. */
   private static final Map<ServerLevel, long[]> STARTS = new WeakHashMap<>();
   /** Who is eating just now: what, till when, and what it held before. */
   private static final Map<Villager, Eating> EATING = new WeakHashMap<>();

   record Eating(ItemStack food, long until, ItemStack before) {
   }

   private Meals() {
   }

   public static boolean on() {
      return Config.get.people() && Config.get.villagers.meals;
   }

   /** The meal it is ({@code day * 2}, or {@code + 1} for supper), or -1 between meals; and how far into it. */
   static long meal(ServerLevel level) {
      long clock = level.getOverworldClockTime();
      long t = clock % 24000L;
      long day = clock / 24000L;
      if (t >= LUNCH && t < LUNCH + LENGTH) {
         return day * 2;
      }

      return t >= SUPPER && t < SUPPER + LENGTH ? day * 2 + 1 : -1L;
   }

   public static void tick(MinecraftServer server) {
      if (server.getTickCount() % 10 != 0 || !on()) {
         return;
      }

      for (ServerLevel level : server.getAllLevels()) {
         long now = level.getGameTime();
         EATING.entrySet().removeIf(e -> {
            if (now < e.getValue().until() && e.getKey().isAlive()) {
               return false;
            }

            Villager v = e.getKey();
            if (ItemStack.matches(v.getMainHandItem(), e.getValue().food())) {
               v.setItemSlot(EquipmentSlot.MAINHAND, e.getValue().before());
            }

            return true;
         });
         long meal = meal(level);
         if (meal < 0) {
            continue;
         }

         // (how far into the meal, in ticks played: with the daylight cycle stopped, the clock stands still, but the meal goes on)
         long[] start = STARTS.get(level);
         if (start == null || start[0] != meal) {
            start = new long[] {meal, now};
            STARTS.put(level, start);
         }

         long into = now - start[1];
         for (Villager v : level.getEntities(com.wildminds.folk.Folk.WILD_FOLK, Villager::isAlive)) {
            if (FED.getOrDefault(v, -1L) == meal || v.isSleeping() || v.getBrain().isActive(Activity.PANIC)) {
               continue;
            }

            // (each in its own time through the meal; one at its work finishes the step first, unless the meal is ending)
            long when = Math.floorMod(v.getUUID().getLeastSignificantBits(), LENGTH / 2);
            if (into < when || (Workshop.atBench(v) && into < LENGTH - 40L)) {
               continue;
            }

            eat(level, v, meal);
         }
      }
   }

   /** {@code v} has its meal: from the nearest cook's shelf (its own, if it cooks), or goes without. */
   public static void eat(ServerLevel level, Villager v, long meal) {
      FED.put(v, meal);
      Villager cook = null;
      Products.Product food = null;
      double best = Double.MAX_VALUE;
      boolean cooks = false;
      for (Villager o : com.wildminds.folk.Folk.near(level, v.getBoundingBox().inflate(48.0, 8.0, 48.0), o -> o.isAlive() && !o.isBaby())) {
         Products.Trade trade = Products.of(o);
         if (trade == null || !cooks(trade)) {
            continue;
         }

         cooks = true;
         for (Map.Entry<String, Integer> e : Work.of(o).stock().entrySet()) {
            Products.Product p = Products.product(trade, e.getKey());
            double d = o.distanceToSqr(v);
            if (e.getValue() > 0 && p != null && edible(p) && d < best) {
               best = d;
               cook = o;
               food = p;
            }
         }
      }

      RandomSource r = v.getRandom();
      long now = level.getGameTime();
      if (cook == null) {
         if (cooks) {
            // (cooks, but nothing on their shelves)
            Life.of(v).note(Life.HUNGRY, "", now);
            if (r.nextInt(3) == 0) {
               Speech.say(v, Net.SPEECH, Component.literal(pick(r, "Nothing to eat again...", "My stomach's growling. The shelves are bare.",
                  "Not a crumb in the village. Someone ought to bake.")), 70);
            }
         }

         return;
      }

      Workshop.sold(cook, food.key());
      ItemStack one = food.make().get().copyWithCount(1);
      Life.of(v).note(Life.ATE, Names.of(cook), now);
      v.heal(2.0F);
      if (Gifts.holding(v).isEmpty() && !Workshop.atBench(v)) {
         ItemStack before = v.getMainHandItem().copy();
         v.setItemSlot(EquipmentSlot.MAINHAND, one.copy());
         EATING.put(v, new Eating(v.getMainHandItem(), now + EAT, before));
      }

      level.playSound(null, v.getX(), v.getY(), v.getZ(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.6F, 0.9F + r.nextFloat() * 0.2F);
      level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, one.getItem()), v.getX(), v.getEyeY() - 0.2, v.getZ(), 6, 0.15, 0.1, 0.15, 0.05);
      if (r.nextInt(5) == 0 && !Speech.spokeWithin(v, 300)) {
         Speech.say(v, Net.SPEECH, Component.literal(cook == v ? pick(r, "Can't beat my own " + food.plural() + ".", "One for the cook!")
            : pick(r, "Mm, " + Names.of(cook) + "'s " + food.plural() + "! The best.", "Lunch at last.", "Nothing like a good meal.",
               "Thank you, " + Names.of(cook) + "!")), 60);
      }
   }

   /** Whether {@code trade} makes anything to eat (a cook's trade). */
   static boolean cooks(Products.Trade trade) {
      for (Products.Product p : trade.products()) {
         if (edible(p)) {
            return true;
         }
      }

      return false;
   }

   static boolean edible(Products.Product p) {
      return p.make().get().has(DataComponents.FOOD);
   }

   /** Whether {@code v} is hungry (gone without its last meal, and not fed since). */
   public static boolean hungry(Villager v) {
      if (!on()) {
         return false;
      }

      Life life = Life.of(v);
      long now = v.level().getGameTime();
      return life.within(Life.HUNGRY, 12000L, now) && !life.within(Life.ATE, 6000L, now);
   }

   /** Fed by someone (a gift of food): no longer hungry. */
   public static void fed(Villager v, String by) {
      Life.of(v).note(Life.ATE, by, v.level().getGameTime());
   }

   /** What {@code v} is eating just now ("Eating bread"); null if nothing. */
   public static @Nullable String doing(Villager v) {
      Eating e = EATING.get(v);
      return e == null ? null : "Eating " + e.food().getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
   }

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }
}
