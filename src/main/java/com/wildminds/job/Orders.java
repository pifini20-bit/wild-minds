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
import com.wildminds.mixin.VillagerAccessor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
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
   public static final int MAX_ORDERS = 4;
   /** How many makings one order may be. */
   public static final int MAX_TIMES = 4;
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
      boolean ready = commissionLuck(p) == 0 && stocked >= times;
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

      if (product.brought() != null) {
         String it = new ItemStack(product.brought()).getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
         int bring = bring(product, times);
         when += " You'll have to bring me " + (bring == 1 ? Products.article(it) + " " + it : bring + " " + Products.plural(it)) + " for it, mind.";
      }

      return more + pick(r, cap(product.some(times)) + "? I can make that for " + cost + ". " + when + " Deal?",
         "Sure, " + product.some(times) + " for " + cost + ". " + when + " Deal?",
         cost + " and I'll make you " + product.some(times) + ". " + when + " Deal?");
   }

   /** It takes them up on its offer: the emeralds, and the thing now or once made. */
   static String accept(ServerLevel level, Villager v, ServerPlayer p, Products.@Nullable Trade trade, Work w, Offer offer) {
      Products.Product product = Products.product(trade, offer.product);
      OFFERS.remove(v);
      if (product == null) {
         return "Hm, I can't make that any more. Sorry.";
      }

      Result r = place(level, v, p, product, offer.times, offer.price, false);
      if (r.placed() == Placed.SHORT || r.placed() == Placed.UNBROUGHT) {
         OFFERS.put(v, offer);
      }

      return r.line();
   }

   static int commissionLuck(ServerPlayer buyer) {
      var luck = buyer.getEffect(MobEffects.LUCK);
      return Config.get.jobs.quality && luck != null ? Math.clamp((long)luck.getAmplifier() + 1, 0, 256) : 0;
   }

   /** How placing an order went: to be made, handed over from the shelf, or why not. */
   public enum Placed {
      MADE,
      HANDED,
      SHORT,
      UNBROUGHT,
      FULL,
      UNSKILLED
   }

   public record Result(Placed placed, String line) {
      public boolean ok() {
         return this.placed == Placed.MADE || this.placed == Placed.HANDED;
      }
   }

   /** What {@code p} must bring for {@code times} makings of {@code product} (a netherite ingot each), or 0. */
   static int bring(Products.Product product, int times) {
      return product.brought() == null ? 0 : times;
   }

   /**
    * {@code p} orders {@code times} makings of {@code product} from {@code v} for {@code price} emeralds (and what it must
    * bring): paid for now, then handed over from its shelf if it has them ready ({@code toHand}: straight into their
    * inventory, else thrown to them), or made, in turn. A trade with it, as a trade is: it warms to them and gains the
    * experience a trade would give it.
    */
   public static Result place(ServerLevel level, Villager v, ServerPlayer p, Products.Product product, int times, int price, boolean toHand) {
      return place(level, v, p, product, times, price, toHand, Extras.NONE);
   }

   /**
    * As above, with what else they ask for ({@code extras}): with their own materials, they hand them over now (and the
    * thing is made from them, never taken from its shelf).
    */
   public static Result place(ServerLevel level, Villager v, ServerPlayer p, Products.Product product, int times, int price, boolean toHand,
      Extras extras) {
      RandomSource r = v.getRandom();
      Work w = Work.of(v);
      if (product.level() > v.getVillagerData().level()) {
         return new Result(Placed.UNSKILLED, pick(r, "I'm not skilled enough for that yet.", cap(product.plural()) + " take a more practised hand than mine, for now."));
      }

      int luck = commissionLuck(p);
      boolean shelf = luck == 0 && !extras.own() && w.stock.getOrDefault(product.key(), 0) >= times;
      if (!shelf && w.orders.size() >= MAX_ORDERS) {
         return new Result(Placed.FULL, pick(r, "I've got my hands full with orders. Come back a bit later?", "Sorry, I'm swamped. Ask me again once I've caught up."));
      }

      int have = p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), 0, p.inventoryMenu.getCraftSlots());
      if (have < price) {
         return new Result(Placed.SHORT, pick(r, "You're short. That's " + price + " emeralds, and you've got " + have + ".",
            "Come back when you have " + price + " emeralds, friend."));
      }

      int bring = bring(product, times);
      if (bring > 0) {
         Item what = product.brought();
         int brought = p.getInventory().clearOrCountMatchingItems(s -> s.is(what), 0, p.inventoryMenu.getCraftSlots());
         if (brought < bring) {
            String it = new ItemStack(what).getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
            return new Result(Placed.UNBROUGHT, pick(r, "I'll need " + (bring == 1 ? Products.article(it) + " " + it : bring + " of " + Products.plural(it))
               + " from you for that. I can't make netherite out of thin air.", "Bring me the " + it + (bring == 1 ? "" : "s") + " first, and I'll get to it."));
         }

         p.getInventory().clearOrCountMatchingItems(s -> s.is(what), bring, p.inventoryMenu.getCraftSlots());
      }

      // their own materials: all of them, or no order
      List<ItemStack> given = new ArrayList<>();
      if (extras.own()) {
         String lacking = lacking(p, product, times);
         if (lacking != null) {
            if (bring > 0) {
               ItemStack back = new ItemStack(product.brought(), bring);
               if (!p.getInventory().add(back)) {
                  p.drop(back, false);
               }
            }

            return new Result(Placed.UNBROUGHT, pick(r, "You said you'd bring the materials, but you're short of " + lacking + ".",
               "I'll need " + lacking + " more from you for that."));
         }

         given = take(p, product, times);
      }

      p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), price, p.inventoryMenu.getCraftSlots());
      p.containerMenu.broadcastChanges();
      v.getGossips().add(p.getUUID(), GossipType.TRADING, 2);
      Life.of(v).note(Life.TRADED, p.getName().getString(), level.getGameTime());
      // (the experience a trade would give it: orders count towards its next level)
      int xp = Math.min(60, times * Math.min(30, 2 + product.price()));
      ((VillagerAccessor)v).wildminds$rewardTradeXp(new MerchantOffer(new ItemCost(Items.EMERALD, Math.max(1, Math.min(64, price))), product.make().get(), 1, xp, 0.0F));
      String name = p.getName().getString();
      if (shelf) {
         w.stock.merge(product.key(), -times, Integer::sum);
         w.stock.values().removeIf(n -> n <= 0);
         w.save();
         if (toHand) {
            hand(v, p, product, times, extras, List.of());
         } else {
            Workshop.give(v, p, product, times, extras);
         }

         return new Result(Placed.HANDED, pick(r, "Pleasure doing business! Here you go.", "Here, catch! Enjoy it, " + name + ".", "Done! Take good care of it."));
      }

      if (w.source == Work.Source.PRACTICE && w.making != null) {
         // (a practice piece is put by for a customer)
         w.making = null;
         w.progress = 0;
         w.fresh();
      }

      w.orders.add(new Work.Order(p.getUUID(), name, product.key(), times, 0, price, bring, extras, List.copyOf(given), List.of(), luck));
      w.save();
      boolean night = v.getBrain().isActive(Activity.REST);
      return new Result(Placed.MADE, night ? pick(r, "Deal! First thing in the morning, I'll start on it.", "Deal. I'll get to it tomorrow, it's late.")
         : pick(r, "Deal! I'll get to work. I'll call you when it's ready.", "Deal! Give me a little while. I'll shout when it's done.",
            "Deal. Come back in a bit and it'll be ready, " + name + "."));
   }

   /** {@code times} makings of {@code product}, from {@code v} straight into {@code p}'s inventory (what does not fit, at their feet). */
   static void hand(Villager v, ServerPlayer p, Products.Product product, int times, Extras extras, List<Integer> grades) {
      Work w = Work.of(v);
      for (int i = 0; i < times; i++) {
         Quality q = w.deliveryGrade(product.key(), i, times, grades);
         ItemStack s = Config.get.jobs.quality ? q.apply((ServerLevel)v.level(), v, product.make().get()) : product.make().get();
         s = extras.apply((ServerLevel)v.level(), s);
         if (!p.getInventory().add(s)) {
            p.drop(s, false);
         }
      }

      w.save();
      p.containerMenu.broadcastChanges();
      v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
      v.level().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.ITEM_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.4F, 1.3F);
   }

   /** It calls off their orders still being made, and gives back what they paid. */
   static String cancel(Villager v, ServerPlayer p, Products.@Nullable Trade trade, Work w, List<Work.Order> theirs) {
      int back = 0;
      int called = 0;
      Work.Order first = w.open();
      boolean working = first != null && theirs.contains(first) && w.source == Work.Source.ORDER;
      for (Work.Order o : theirs) {
         if (!o.ready()) {
            w.orders.remove(o);
            back += o.paid();
            called++;
            refund(p, trade, o);
         }
      }

      if (called == 0) {
         return "It's already done! Come and get it.";
      }

      if (working) {
         w.making = null;
         w.progress = 0;
         Workshop.letGo(v);
      }

      w.save();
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

   /** What {@code p} is short of, to make {@code times} of {@code product} from their own materials ("2 iron ingots"); null if nothing. */
   public static @Nullable String lacking(ServerPlayer p, Products.Product product, int times) {
      List<String> short_ = new ArrayList<>();
      for (Products.Need n : product.needs()) {
         int have = p.getInventory().clearOrCountMatchingItems(n::test, 0, p.inventoryMenu.getCraftSlots());
         int want = n.count() * times;
         if (have < want) {
            String what = n.item() != null ? new ItemStack(n.item()).getHoverName().getString().toLowerCase(java.util.Locale.ROOT)
               : n.tag() != null ? n.tag().location().getPath().replace('_', ' ') : "?";
            short_.add((want - have) + " " + what);
         }
      }

      return short_.isEmpty() ? null : join(short_);
   }

   /** {@code times} makings' materials of {@code product}, taken from {@code p} (what was taken, to give back if called off). */
   static List<ItemStack> take(ServerPlayer p, Products.Product product, int times) {
      List<ItemStack> out = new ArrayList<>();
      var inv = p.getInventory();
      for (Products.Need n : product.needs()) {
         int left = n.count() * times;
         for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && n.test(s)) {
               int k = Math.min(left, s.getCount());
               out.add(s.copyWithCount(k));
               s.shrink(k);
               left -= k;
            }
         }
      }

      p.containerMenu.broadcastChanges();
      return out;
   }

   /** What {@code p} brought for order {@code o} (a netherite ingot each), back to them. */
   static void refund(ServerPlayer p, Products.@Nullable Trade trade, Work.Order o) {
      // the materials of their own they handed over
      for (ItemStack s : o.given()) {
         ItemStack back = s.copy();
         if (!p.getInventory().add(back)) {
            p.drop(back, false);
         }
      }

      Products.Product product = Products.product(trade, o.product());
      if (o.brought() > 0 && product != null && product.brought() != null) {
         ItemStack back = new ItemStack(product.brought(), o.brought());
         if (!p.getInventory().add(back)) {
            p.drop(back, false);
         }
      }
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
            List<Steps.Step> steps = Workshop.stepsOf(trade, p);
            String step = steps.size() > 1 ? " (" + steps.get(Math.max(0, Workshop.stage(v, trade, p))).doing() + " now)" : "";
            parts.add("your " + Workshop.ordered(p, o.times()) + ": " + (o.times() > 1 ? o.done() + " of " + o.times() + " done, the next " : "") + "about "
               + percent + "% along" + step);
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

   /**
    * What {@code times} makings of {@code p} cost {@code buyer}: less for a friend or the village's hero, more for one it
    * dislikes; a quarter less, what it has ready, on market day.
    */
   public static int price(Villager v, ServerPlayer buyer, Products.Product p, int times) {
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

      // a knight of its kingdom: a tenth off
      each *= com.wildminds.village.Crown.discount(v, buyer);
      // market day: what is ready on its shelf, a quarter off
      if (com.wildminds.village.Market.selling(v) && commissionLuck(buyer) == 0 && Work.of(v).stock.getOrDefault(p.key(), 0) >= times) {
         each *= 0.75;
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
