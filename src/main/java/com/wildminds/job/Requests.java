package com.wildminds.job;

import com.wildminds.Config;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Life;
import com.wildminds.villager.Names;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Requests. A villager with an order to make and short of a material for it (iron, wood, wheat...) that no one in its
 * village brings, or that it has waited on a long while, asks the players about it: "If you've any iron to spare, I'd pay
 * 4 emeralds for 8." Hand it over in chat ("this is for you", holding it) and it takes what it needs, pays for it (in
 * proportion, for part), and thinks the better of you. Ask "do you need anything?" and it says what it is short of.
 */
public final class Requests {
   /** A request: what, how much, for how many emeralds, since when. */
   public record Request(Supplies.Supply supply, int count, int reward, long since) {
   }

   /** How long a villager waits on its village's supplier before asking players too (ticks). */
   static final long WAIT = 2400L;
   private static final Map<Villager, Request> REQUESTS = new WeakHashMap<>();
   /** When each first waited for what it waits for. */
   private static final Map<Villager, Long> WAITING = new WeakHashMap<>();
   /** When each last asked a player. */
   private static final Map<Villager, Long> ASKED = new WeakHashMap<>();

   private Requests() {
   }

   public static boolean on() {
      return Config.get.people() && Config.get.villagers.requests && Workshop.on();
   }

   /** What {@code v} asks for just now, or null. */
   public static @Nullable Request of(Villager v) {
      return REQUESTS.get(v);
   }

   /** Every five seconds: who needs what for their orders that nobody brings (or long awaited); asked of players near. */
   public static void tick(MinecraftServer server) {
      if (!on() || server.getTickCount() % 100 != 0) {
         return;
      }

      for (ServerLevel level : server.getAllLevels()) {
         long now = level.getGameTime();
         for (Villager v : level.getEntities(com.wildminds.folk.Folk.WILD_FOLK, o -> o.isAlive() && !o.isBaby())) {
            Request r = need(level, v, now);
            if (r == null) {
               REQUESTS.remove(v);
               continue;
            }

            Request old = REQUESTS.get(v);
            REQUESTS.put(v, old != null && old.supply() == r.supply() ? new Request(r.supply(), r.count(), r.reward(), old.since()) : r);
            ask(level, v, REQUESTS.get(v), now);
         }
      }
   }

   /** What {@code v} would ask for: what its orders need of a material nobody brings, or that it has waited on long; null if nothing. */
   static @Nullable Request need(ServerLevel level, Villager v, long now) {
      Products.Trade trade = Products.of(v);
      Work w = Work.of(v);
      if (trade == null || w.orders.isEmpty()) {
         WAITING.remove(v);
         return null;
      }

      Supplies.Wait wait = w.waiting;
      if (wait == null) {
         WAITING.remove(v);
      } else {
         WAITING.putIfAbsent(v, now);
      }

      for (Work.Order o : w.orders) {
         Products.Product p = o.ready() || o.extras().own() ? null : Products.product(trade, o.product());
         if (p == null) {
            continue;
         }

         for (Map.Entry<Supplies.Supply, Integer> e : Supplies.needs(p).entrySet()) {
            Supplies.Supply s = e.getKey();
            int want = e.getValue() * (o.times() - o.done());
            int have = Supplies.have(v, s);
            if (have >= want) {
               continue;
            }

            boolean nobody = Supplies.bringer(level, v, s) == null;
            boolean long_ = wait != null && wait.supply() == s && now - WAITING.getOrDefault(v, now) >= WAIT;
            if (nobody || long_) {
               int count = Math.max(1, Math.min(64, want - have));
               return new Request(s, count, Math.max(1, (int)Math.round(count * value(s))), now);
            }
         }
      }

      return null;
   }

   /** What one of {@code s} is worth to it, in emeralds. */
   static double value(Supplies.Supply s) {
      return switch (s) {
         case DIAMOND -> 2.0;
         case GOLD -> 0.8;
         case IRON -> 0.5;
         case COPPER, REDSTONE, LAPIS, WOOL -> 0.3;
         case COAL -> 0.25;
         case PRODUCE -> 0.2;
         case GRAIN -> 0.15;
         default -> 0.1;
      };
   }

   /** It asks a player near (now and then) for what it needs. */
   static void ask(ServerLevel level, Villager v, Request r, long now) {
      Player near = level.getNearestPlayer(v, 8.0);
      if (near == null || near.isSpectator() || now - ASKED.getOrDefault(v, Long.MIN_VALUE / 2) < 2400L || Speech.spokeWithin(v, 200)) {
         return;
      }

      ASKED.put(v, now);
      Speech.say(v, Net.SPEECH, Component.literal(line(v, r)), 90);
   }

   /** Its request, said. */
   public static String line(Villager v, Request r) {
      String what = said(r);
      return pick(v.getRandom(), "If you've " + what + " to spare, I'd pay " + r.reward() + " emerald" + (r.reward() == 1 ? "" : "s") + " for them.",
         "I'm short of " + r.supply().said + " for an order. " + cap(what) + " would fetch you " + r.reward() + " emerald" + (r.reward() == 1 ? "" : "s") + ".",
         "Could you bring me " + what + "? There's " + r.reward() + " emerald" + (r.reward() == 1 ? "" : "s") + " in it for you.");
   }

   /** What it asks for, said ("8 iron ingots", "16 wood (logs or planks)"). */
   static String said(Request r) {
      return switch (r.supply()) {
         case WOOD -> r.count() + " wood (logs or planks)";
         case STONE -> r.count() + " cobblestone";
         case PRODUCE -> r.count() + " potatoes, carrots or the like";
         default -> r.count() + " " + Products.plural(new ItemStack(r.supply().item).getHoverName().getString().toLowerCase(java.util.Locale.ROOT));
      };
   }

   /** How many of what it asks for {@code stack} is, each (a log four wood, a plank one); 0 if it is not that at all. */
   public static int units(Supplies.Supply s, ItemStack stack) {
      return switch (s) {
         case WOOD -> stack.is(ItemTags.LOGS) ? 4 : stack.is(ItemTags.PLANKS) ? 1 : 0;
         case IRON -> stack.is(Items.IRON_INGOT) || stack.is(Items.RAW_IRON) ? 1 : 0;
         case GOLD -> stack.is(Items.GOLD_INGOT) || stack.is(Items.RAW_GOLD) ? 1 : 0;
         case COPPER -> stack.is(Items.COPPER_INGOT) || stack.is(Items.RAW_COPPER) ? 1 : 0;
         case COAL -> stack.is(ItemTags.COALS) ? 1 : 0;
         case STONE -> stack.is(Items.COBBLESTONE) || stack.is(Items.STONE) ? 1 : 0;
         case PRODUCE -> stack.is(Items.POTATO) || stack.is(Items.CARROT) || stack.is(Items.BEETROOT) || stack.is(Items.PUMPKIN) ? 1 : 0;
         case WOOL -> stack.is(ItemTags.WOOL) ? 1 : 0;
         default -> stack.is(s.item) ? 1 : 0;
      };
   }

   /**
    * {@code p} hands {@code v} what it holds ({@code held}): if it is what {@code v} asked for, it takes what it needs of it,
    * pays for it, and says thanks. True if it was (the gift taken as that); false to take it as any other gift.
    */
   public static boolean handed(Villager v, ServerPlayer p, ItemStack held) {
      Request r = REQUESTS.get(v);
      int each = r == null ? 0 : units(r.supply(), held);
      if (!on() || each == 0) {
         return false;
      }

      int take = Math.min(held.getCount(), (r.count() + each - 1) / each);
      int got = take * each;
      if (!p.getAbilities().instabuild) {
         held.shrink(take);
      }

      Work w = Work.of(v);
      w.supplies.merge(r.supply().key(), got, Integer::sum);
      w.save();
      int pay = Math.max(1, (int)Math.round(r.reward() * Math.min(1.0, (double)got / r.count())));
      ItemStack emeralds = new ItemStack(Items.EMERALD, pay);
      if (!p.getInventory().add(emeralds)) {
         p.drop(emeralds, false);
      }

      p.containerMenu.broadcastChanges();
      v.getGossips().add(p.getUUID(), GossipType.MINOR_POSITIVE, 10);
      Life.of(v).note(Life.PRAISED, p.getName().getString(), v.level().getGameTime());
      var mind = com.wildminds.villager.People.mind(v);
      mind.knowledge().feel(mind, p, 0.0F, 0.0F);
      var known = mind.knowledge().get(p.getUUID());
      if (known != null) {
         known.befriend(0.08F);
      }

      v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
      ((ServerLevel)v.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + v.getBbHeight() + 0.2, v.getZ(),
         5, 0.3, 0.2, 0.3, 0.0);
      int left = r.count() - got;
      if (left > 0) {
         REQUESTS.put(v, new Request(r.supply(), left, Math.max(1, r.reward() - pay), r.since()));
         Speech.force(v, Net.SPEECH, Component.literal("Thank you, " + p.getName().getString() + "! Here's " + pay + " emerald" + (pay == 1 ? "" : "s")
            + ". I could still use " + left + " more."), 80, 0);
      } else {
         REQUESTS.remove(v);
         Speech.force(v, Net.SPEECH, Component.literal(pick(v.getRandom(), "Just what I needed! Here's your " + pay + " emerald" + (pay == 1 ? "" : "s") + ".",
            "Wonderful, " + p.getName().getString() + "! Now I can get on. " + pay + " emerald" + (pay == 1 ? "" : "s") + ", as promised.")), 80, 0);
      }

      return true;
   }

   /** What it says when asked whether it needs anything ("do you need anything?"); null if not asked. */
   public static @Nullable String heard(Villager v, String norm) {
      if (!on()) {
         return null;
      }

      String padded = " " + norm + " ";
      if (!(padded.contains(" do you need anything ") || padded.contains(" need anything ") || padded.contains(" can i help ")
         || padded.contains(" what do you need ") || padded.contains(" need any help ") || padded.contains(" anything i can do "))) {
         return null;
      }

      Request r = REQUESTS.get(v);
      return r == null ? pick(v.getRandom(), "No, I'm fine, thanks for asking.", "Not just now. Kind of you, though.") : line(v, r);
   }

   /** Its request, for the ledger ("asks for 8 iron ingots, 4 emeralds"), or "". */
   public static String ledger(Villager v) {
      Request r = REQUESTS.get(v);
      return r == null ? "" : "asks for " + said(r) + ", " + r.reward() + " emerald" + (r.reward() == 1 ? "" : "s");
   }

   static String cap(String s) {
      return Workshop.cap(s);
   }

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }
}
