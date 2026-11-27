package com.wildminds.job;

import com.wildminds.Config;
import com.wildminds.villager.Greet;
import com.wildminds.villager.Life;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Ordering from villagers in chat. Ask one to make something of its trade ("can you make me an iron sword?", "I need
 * 16 arrows", "how much for a cake?"): it names its price in emeralds (less for a friend, or the village's hero; more
 * for someone it dislikes), and how long it will take, and asks "Deal?". Say yes and the emeralds are taken from your
 * inventory; if it has the thing ready it hands it over at once, else it makes it (Workshop) and calls you when it is
 * done, and hands it over when you come by. Ask something no one in its trade makes, and it sends you to a neighbour
 * who does. Ask what it makes, what it is making, whether your order is ready; cancel an order (and get your emeralds
 * back) while it is still being made.
 */
public final class Orders {
   /** How many orders one villager takes on at once. */
   static final int MAX_ORDERS = 4;
   /** How many makings one order may be. */
   static final int MAX_TIMES = 4;
   static final long OFFER_TICKS = 1200L;
   private static final Map<Villager, Offer> OFFERS = new WeakHashMap<>();
   private static final Pattern DIGITS = Pattern.compile("\\b(\\d{1,3})\\b");
   private static final String[] WORDS = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve"};
   private static final String[] ASKING = {"make", "craft", "forge", "bake", "brew", "cook", "build", "sew", "stitch", "smith", "carve", "weave",
      "sell", "buy", "purchase", "want", "need", "order", "get me", "give me", "do you have", "have you got", "you have any", "got any", "how much",
      "price", "cost", "can i get", "could i get", "can i have", "could i have", "i would like", "id like", "ill take", "ill have", "afford", "for me"};

   /** What it offered a player: so many makings of a thing, for so many emeralds; ready now (from its stock) or to be made. */
   record Offer(UUID player, String product, int times, int price, boolean ready, long until) {
   }

   private Orders() {
   }

   /**
    * {@code p} said {@code text} ({@code norm}: as Intents reads it) to {@code v}: its answer if it was about its work
    * (an order, what it makes, how an order is coming along); null if not.
    */
   public static @Nullable String heard(Villager v, ServerPlayer p, String text, String norm) {
      if (!Config.get.jobs.orders || v.isBaby()) {
         return null;
      }

      ServerLevel level = (ServerLevel)v.level();
      long now = level.getGameTime();
      RandomSource r = v.getRandom();
      Products.Trade trade = Products.of(v);
      Work w = Work.of(v);
      String padded = " " + norm + " ";
      Offer offer = OFFERS.get(v);
      if (offer != null && (!offer.player.equals(p.getUUID()) || offer.until < now)) {
         offer = null;
         OFFERS.remove(v);
      }

      List<Products.Match> named = Products.named(norm, trade);
      // an offer it made: taken up, or turned down
      if (offer != null && named.isEmpty()) {
         if (yes(padded)) {
            return accept(level, v, p, trade, w, offer);
         }

         if (no(padded)) {
            OFFERS.remove(v);
            return pick(r, "Alright. Maybe another time.", "No worries.", "Suit yourself.", "Fair enough. Let me know if you change your mind.");
         }
      }

      List<Work.Order> theirs = new ArrayList<>();
      for (Work.Order o : w.orders) {
         if (o.player().equals(p.getUUID())) {
            theirs.add(o);
         }
      }

      // calling it off
      if (!theirs.isEmpty() && has(padded, "cancel", "never mind", "nevermind", "forget it", "forget the order", "forget my order",
         "dont want it", "changed my mind")) {
         return cancel(v, p, trade, w, theirs);
      }

      // how it is coming along
      if (!theirs.isEmpty() && named.isEmpty() && has(padded, "my order", "ready", "done yet", "finished", "how long", "when will", "hows it going", "is it done", "progress", "my sword", "my stuff")) {
         return progress(v, trade, w, theirs);
      }

      if (trade != null && has(padded, "what are you making", "what are you working on", "what are you doing", "what you making", "busy")) {
         String doing = Workshop.doing(v);
         return doing == null ? pick(r, "Nothing just now. Want me to make you something?", "I'm between jobs. Need anything made?")
            : pick(r, "", "Right now? ") + doing.replace(" (", ", about ").replace("%)", "% done.");
      }

      // what it makes
      if (named.isEmpty() && has(padded, "what do you make", "what can you make", "what do you sell", "what do you have", "what have you got",
         "what you got", "your wares", "for sale", "what do you craft", "what do you do", "what can you do", "whats on offer",
         "menu", "catalog", "catalogue", "what can i order", "what can i buy")) {
         return wares(v, trade, w);
      }

      if (named.isEmpty() || !asking(padded, norm)) {
         return null;
      }

      Products.Match match = named.getFirst();
      if (trade == null || match.trade() != trade) {
         return elsewhere(level, v, match, trade == null);
      }

      Products.Product product = match.product();
      int skill = v.getVillagerData().level();
      if (product.level() > skill) {
         return pick(r, "A " + product.name() + "? I'm not skilled enough for that yet. Trade with me a while and I'll get there.",
            "Not yet, I'm afraid. " + cap(product.plural()) + " take a master's hand. Maybe once I've more experience.");
      }

      int wanted = count(norm, match.at());
      int times = wanted <= 0 ? 1 : Math.max(1, (wanted + product.each() - 1) / product.each());
      String more = "";
      if (times > MAX_TIMES) {
         times = MAX_TIMES;
         more = pick(r, "That's a lot! I can do " + product.some(times) + " at a time. ", "Steady on! " + cap(product.some(times)) + " is all I can manage at once. ");
      }

      int stocked = w.stock.getOrDefault(product.key(), 0);
      boolean ready = stocked >= times;
      if (!ready && w.orders.size() >= MAX_ORDERS) {
         return pick(r, "I've got my hands full with orders. Come back a bit later?", "Sorry, I'm swamped. Ask me again once I've caught up.");
      }

      int price = price(v, p, product, times);
      OFFERS.put(v, new Offer(p.getUUID(), product.key(), times, price, ready, now + OFFER_TICKS));
      String cost = price + " emerald" + (price == 1 ? "" : "s");
      if (ready) {
         return more + pick(r, "I have " + product.some(times) + " ready right here. " + cost + ". Deal?",
            "You're in luck, I've " + product.some(times) + " on the shelf. That's " + cost + ". Deal?");
      }

      String when = when(v, product, times, w);
      boolean[] own = new boolean[1];
      Supplies.Wait wait = Supplies.check(level, v, product, own);
      if (wait != null) {
         when += wait.from() == v ? " I'll need to get some " + wait.supply().said + " first."
            : " I'm out of " + wait.supply().said + ", though. " + Names.of(wait.from()) + " brings it, so it'll be a little longer.";
      }

      return more + pick(r, cap(product.some(times)) + "? I can make that for " + cost + ". " + when + " Deal?",
         "Sure, " + product.some(times) + " for " + cost + ". " + when + " Deal?",
         cost + " and I'll make you " + product.some(times) + ". " + when + " Deal?");
   }

   /** It takes them up on its offer: the emeralds, and the thing now or once made. */
   static String accept(ServerLevel level, Villager v, ServerPlayer p, Products.@Nullable Trade trade, Work w, Offer offer) {
      RandomSource r = v.getRandom();
      Products.Product product = Products.product(trade, offer.product);
      OFFERS.remove(v);
      if (product == null) {
         return "Hm, I can't make that any more. Sorry.";
      }

      int have = p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), 0, p.inventoryMenu.getCraftSlots());
      if (have < offer.price) {
         OFFERS.put(v, offer);
         return pick(r, "You're short. That's " + offer.price + " emeralds, and you've got " + have + ".",
            "Come back when you have " + offer.price + " emeralds, friend.");
      }

      p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), offer.price, p.inventoryMenu.getCraftSlots());
      p.containerMenu.broadcastChanges();
      v.getGossips().add(p.getUUID(), GossipType.TRADING, 2);
      Life.of(v).note(Life.TRADED, p.getName().getString(), level.getGameTime());
      String name = p.getName().getString();
      if (offer.ready && w.stock.getOrDefault(product.key(), 0) >= offer.times) {
         w.stock.merge(product.key(), -offer.times, Integer::sum);
         w.stock.values().removeIf(n -> n <= 0);
         w.save();
         Workshop.give(v, p, product, offer.times);
         return pick(r, "Pleasure doing business! Here you go.", "Here, catch! Enjoy it, " + name + ".", "Done! Take good care of it.");
      }

      w.orders.add(new Work.Order(p.getUUID(), name, product.key(), offer.times, 0, offer.price));
      w.save();
      boolean night = v.getBrain().isActive(Activity.REST);
      return night ? pick(r, "Deal! First thing in the morning, I'll start on it.", "Deal. I'll get to it tomorrow, it's late.")
         : pick(r, "Deal! I'll get to work. I'll call you when it's ready.", "Deal! Give me a little while. I'll shout when it's done.",
            "Deal. Come back in a bit and it'll be ready, " + name + ".");
   }

   /** It calls off their orders still being made, and gives back what they paid. */
   static String cancel(Villager v, ServerPlayer p, Products.@Nullable Trade trade, Work w, List<Work.Order> theirs) {
      int back = 0;
      int called = 0;
      for (Work.Order o : theirs) {
         if (!o.ready()) {
            w.orders.remove(o);
            back += o.paid();
            called++;
         }
      }

      if (called == 0) {
         return "It's already done! Come and get it.";
      }

      if (w.source == Work.Source.ORDER) {
         w.making = null;
         w.progress = 0;
      }

      w.save();
      Workshop.letGo(v);
      if (back > 0) {
         ItemStack emeralds = new ItemStack(Items.EMERALD, back);
         if (!p.getInventory().add(emeralds)) {
            p.drop(emeralds, false);
         }
      }

      v.getGossips().add(p.getUUID(), GossipType.MINOR_NEGATIVE, 1);
      return pick(v.getRandom(), "Oh. Fine. Here's your " + back + " emerald" + (back == 1 ? "" : "s") + " back.",
         "Cancelled. Your emeralds, " + back + " of them. Shame, it was coming along nicely.");
   }

   /** How their orders are coming along. */
   static String progress(Villager v, Products.@Nullable Trade trade, Work w, List<Work.Order> theirs) {
      List<String> parts = new ArrayList<>();
      for (Work.Order o : theirs) {
         Products.Product p = Products.product(trade, o.product());
         if (p == null) {
            continue;
         }

         if (o.ready()) {
            parts.add("your " + Workshop.ordered(p, o.times()) + (o.times() * p.each() == 1 ? " is" : " are") + " ready, come closer and I'll hand "
               + (o.times() * p.each() == 1 ? "it" : "them") + " over");
         } else if (o.product().equals(w.making) && w.source == Work.Source.ORDER) {
            int percent = Math.min(99, w.progress * 100 / Math.max(1, Workshop.ticks(v, p)));
            parts.add("your " + Workshop.ordered(p, o.times()) + ": " + (o.times() > 1 ? o.done() + " of " + o.times() + " done, the next " : "") + "about "
               + percent + "% along");
         } else if (w.waiting != null && Supplies.needs(p).containsKey(w.waiting.supply())) {
            parts.add("your " + Workshop.ordered(p, o.times()) + ": I'm waiting for " + w.waiting.supply().said
               + (w.waiting.from() == v ? "" : " from " + Names.of(w.waiting.from())));
         } else {
            parts.add("your " + Workshop.ordered(p, o.times()) + (w.orders.indexOf(o) > 0 ? ": waiting its turn" : ": I'll start on it as soon as I'm at my bench"));
         }
      }

      return parts.isEmpty() ? "I don't have any order of yours." : cap(String.join("; ", parts)) + ".";
   }

   /** What it makes (at its level, with prices), and what it has ready. */
   static String wares(Villager v, Products.@Nullable Trade trade, Work w) {
      RandomSource r = v.getRandom();
      if (trade == null) {
         return pick(r, "Me? I don't make anything. Not yet, anyway.", "Nothing, I'm afraid. I haven't got a trade.");
      }

      int skill = v.getVillagerData().level();
      List<String> can = new ArrayList<>();
      for (Products.Product p : trade.products()) {
         if (p.level() <= skill) {
            can.add(p.plural() + " (" + p.price() + ")");
         }
      }

      StringBuilder s = new StringBuilder(pick(r, "I make ", "I can do ", "At my bench I make "));
      s.append(join(can)).append(", in emeralds.");
      List<String> have = new ArrayList<>();
      for (Map.Entry<String, Integer> e : w.stock.entrySet()) {
         Products.Product p = Products.product(trade, e.getKey());
         if (p != null && e.getValue() > 0) {
            have.add(p.some(e.getValue()));
         }
      }

      if (!have.isEmpty()) {
         s.append(" I've got ").append(join(have)).append(" ready now.");
      }

      s.append(pick(r, " Just ask!", " What'll it be?", ""));
      return s.toString();
   }

   /** Someone else makes that: who, near (or what trade it would take). */
   static String elsewhere(ServerLevel level, Villager v, Products.Match match, boolean jobless) {
      RandomSource r = v.getRandom();
      String profession = Products.professionOf(match.trade());
      Villager maker = null;
      if (profession != null) {
         maker = level.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(64.0), o -> o != v && o.isAlive() && !o.isBaby()
               && o.getVillagerData().profession().unwrapKey().map(k -> k.identifier().toString().equals(profession)).orElse(false))
            .stream().min(Comparator.comparingDouble(o -> o.distanceToSqr(v))).orElse(null);
      }

      String job = match.trade().job();
      String lead = jobless ? pick(r, "I don't make anything, I'm afraid. ", "Not me, I haven't a trade. ") : pick(r, "That's not my line of work. ", "I don't make those. ", "");
      if (maker != null) {
         return lead + pick(r, "Ask " + Names.of(maker) + ", our " + job + ".", "You want " + Names.of(maker) + " for that. The " + job + ".",
            Names.of(maker) + " the " + job + " makes " + match.product().plural() + ".");
      }

      return lead + pick(r, "Nobody here makes " + match.product().plural() + ". You'd need " + Products.article(job) + " " + job + ".",
         "We haven't got " + Products.article(job) + " " + job + " in the village. Shame, they'd make those.");
   }

   // ---- prices, times, numbers

   /** What {@code times} makings of {@code p} cost {@code buyer}: less for a friend or the village's hero, more for one it dislikes. */
   static int price(Villager v, ServerPlayer buyer, Products.Product p, int times) {
      double each = p.price();
      float regard = Greet.regard(v, buyer);
      if (regard > 0.5F) {
         each *= 0.85;
      } else if (regard < -0.2F) {
         each *= 1.5;
      }

      if (buyer.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
         each *= 0.7;
      }

      return Math.max(1, (int)Math.round(each * times));
   }

   /** How long before {@code v} has made it, said. */
   static String when(Villager v, Products.Product p, int times, Work w) {
      int ticks = Workshop.ticks(v, p) * times;
      for (Work.Order o : w.orders) {
         Products.Product q = Products.product(Products.of(v), o.product());
         if (q != null && !o.ready()) {
            ticks += Workshop.ticks(v, q) * (o.times() - o.done());
         }
      }

      int seconds = ticks / 20;
      String time = seconds < 40 ? "half a minute or so" : seconds < 90 ? "about a minute" : seconds < 240 ? "a few minutes" : "a good while";
      return pick(v.getRandom(), "It'll take me " + time + " at my bench.", "Give me " + time + ".", "About " + time + " of work.");
   }

   /** How many they asked for (said as a number or a word), before the thing's name at {@code at}; 0 if they did not say. */
   static int count(String norm, int at) {
      String before = at > 0 && at <= norm.length() + 1 ? norm.substring(0, Math.min(norm.length(), at)) : norm;
      Matcher m = DIGITS.matcher(before);
      int n = 0;
      while (m.find()) {
         n = Integer.parseInt(m.group(1));
      }

      if (n > 0) {
         return n;
      }

      String padded = " " + before + " ";
      if (padded.contains(" dozen ")) {
         return 12;
      }

      if (padded.contains(" couple ")) {
         return 2;
      }

      if (padded.contains(" few ")) {
         return 3;
      }

      for (int i = WORDS.length - 1; i >= 1; i--) {
         if (padded.contains(" " + WORDS[i] + " ")) {
            return i;
         }
      }

      return 0;
   }

   static boolean asking(String padded, String norm) {
      if (has(padded, ASKING)) {
         return true;
      }

      // a few words naming a thing ("an iron sword please", "bread?") is asking for it too
      return norm.trim().split(" ").length <= 5;
   }

   static boolean yes(String padded) {
      return has(padded, "yes", "yeah", "yep", "yup", "sure", "ok", "okay", "deal", "alright", "all right", "fine", "go ahead", "do it", "please",
         "of course", "absolutely", "sounds good", "agreed", "ill take it", "y");
   }

   static boolean no(String padded) {
      return has(padded, "no", "nope", "nah", "no thanks", "too much", "too expensive", "not now", "pass", "maybe later");
   }

   static boolean has(String padded, String... phrases) {
      for (String s : phrases) {
         if (padded.contains(" " + s + " ")) {
            return true;
         }
      }

      return false;
   }

   static String join(List<String> parts) {
      if (parts.size() <= 1) {
         return parts.isEmpty() ? "" : parts.getFirst();
      }

      return String.join(", ", parts.subList(0, parts.size() - 1)) + " and " + parts.getLast();
   }

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }

   static String cap(String s) {
      return Workshop.cap(s);
   }

   /** Tests: forgets every offer made. */
   public static void forget() {
      OFFERS.clear();
   }
}
