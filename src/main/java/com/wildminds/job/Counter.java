package com.wildminds.job;

import com.wildminds.Config;
import com.wildminds.mixin.VillagerAccessor;
import com.wildminds.net.CounterNet;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import org.jspecify.annotations.Nullable;

/**
 * A villager's workshop counter: right-click a villager that makes things (not sneaking) and, if you have Wild Minds
 * too, its counter opens instead of the game's trades window. Pick the kind of thing (a smith's pickaxe, axe, sword,
 * helmet...) and the material (stone, copper, iron, gold, diamond, netherite), see what it costs, what it takes, how
 * long, and how it is made, step by step; order it (paid for at once), and watch it being made, step by step, on the
 * counter and at its workstation; collect it when it is done, or call it off. Its classic trades are a button away,
 * or a sneaking right-click.
 */
public final class Counter {
   /** How far a villager may wander from a player at its counter before the counter closes. */
   static final double REACH = 32.0;
   private static final Map<UUID, Session> SESSIONS = new HashMap<>();

   /** A player at a villager's counter: the villager, the level it was at (its offers change with it), and its last word. */
   static final class Session {
      final Villager villager;
      int level;
      String said = "";

      Session(Villager villager) {
         this.villager = villager;
         this.level = villager.getVillagerData().level();
      }
   }

   private Counter() {
   }

   public static void register() {
      CounterNet.register();
      // (right-clicking one of the Wild Folk opens its menu (FolkMenu), whose Workshop button opens this)
      ServerPlayNetworking.registerGlobalReceiver(CounterNet.Commission.TYPE, (c, ctx) -> commission(ctx.player(), c.villager(), c.key(), c.times(),
         c.extras()));
      ServerPlayNetworking.registerGlobalReceiver(CounterNet.Collect.TYPE, (c, ctx) -> collect(ctx.player(), c.villager()));
      ServerPlayNetworking.registerGlobalReceiver(CounterNet.Cancel.TYPE, (c, ctx) -> cancel(ctx.player(), c.villager(), c.index()));
      ServerPlayNetworking.registerGlobalReceiver(CounterNet.Classic.TYPE, (c, ctx) -> classic(ctx.player(), c.villager()));
      ServerPlayNetworking.registerGlobalReceiver(CounterNet.Close.TYPE, (c, ctx) -> SESSIONS.remove(ctx.player().getUUID()));
   }

   /** Whether {@code player}, right-clicking {@code e} (not sneaking) with {@code held}, would open its counter: a grown villager of a trade that makes things. */
   public static boolean opens(Player player, Entity e, ItemStack held) {
      return Config.get.jobs.counter && Config.get.jobs.orders && e instanceof com.wildminds.folk.WildFolk v && v.isAlive() && !v.isBaby() && !v.isSleeping() && !v.isTrading()
         && Products.of(v) != null && !player.isSecondaryUseActive() && !held.is(Items.NAME_TAG) && !held.is(Items.LEAD)
         && !(held.getItem() instanceof SpawnEggItem);
   }

   private static InteractionResult used(Player player, net.minecraft.world.level.Level level, InteractionHand hand, Entity e,
      net.minecraft.world.phys.@Nullable EntityHitResult hit) {
      if (level.isClientSide() || !(player instanceof ServerPlayer sp) || player.isSpectator()) {
         return InteractionResult.PASS;
      }

      if (!opens(player, e, player.getItemInHand(hand)) || !ServerPlayNetworking.canSend(sp, CounterNet.Open.TYPE)) {
         return InteractionResult.PASS;
      }

      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.SUCCESS;
      }

      open(sp, (Villager)e);
      return InteractionResult.SUCCESS;
   }

   /** Opens {@code v}'s counter for {@code p}. */
   public static void open(ServerPlayer p, Villager v) {
      Session s = new Session(v);
      SESSIONS.put(p.getUUID(), s);
      ServerPlayNetworking.send(p, catalogue(p, v));
      ServerPlayNetworking.send(p, live(p, s));
      if (v.getRandom().nextInt(3) == 0) {
         Speech.say(v, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(v.getRandom(), "What can I make you?", "Need something made?",
            "Welcome! Have a look.", "Take your time.")), 60);
      }
   }

   /** Whether {@code p} has {@code v}'s counter open. */
   public static boolean viewing(ServerPlayer p, Villager v) {
      Session s = SESSIONS.get(p.getUUID());
      return s != null && s.villager == v;
   }

   /** What {@code v} makes, for {@code p}: every thing of its trade, at {@code p}'s prices. */
   static CounterNet.Open catalogue(ServerPlayer p, Villager v) {
      Products.Trade trade = Products.of(v);
      List<CounterNet.Offer> offers = new ArrayList<>();
      net.minecraft.core.BlockPos site = trade == null ? null : Workshop.site((ServerLevel)v.level(), v);
      java.util.Set<Steps.Station> lacking = java.util.EnumSet.noneOf(Steps.Station.class);
      if (site != null && Workshop.steps()) {
         for (Products.Product product : trade.products()) {
            lacking.addAll(Steps.missingFor((ServerLevel)v.level(), v, site, Workshop.stepsOf(trade, product)));
         }
      }

      if (trade != null) {
         for (Products.Product product : trade.products()) {
            List<String> stages = new ArrayList<>();
            List<String> stations = new ArrayList<>();
            for (Steps.Step st : Workshop.stepsOf(trade, product)) {
               stages.add(Workshop.cap(st.doing()));
               // (where it is done; marked "!" when its workshop has none, so it makes do at its workstation)
               stations.add(st.at() == Steps.Station.BENCH ? "" : (lacking.contains(st.at()) ? "!" : "") + st.at().said);
            }

            String kindName = product.material().isEmpty() ? Workshop.cap(product.name()) : Workshop.cap(product.kind());
            offers.add(new CounterNet.Offer(product.key(), product.kind(), kindName, product.material(), product.make().get(),
               Products.materialIcon(product.material()), Orders.price(v, p, product, 1), Math.max(1, Workshop.ticks(v, product) / 20), product.each(),
               Products.madeFrom(product), product.brought() == null ? ItemStack.EMPTY : new ItemStack(product.brought()), product.level(), stages,
               stations, enchants((ServerLevel)v.level(), v, product.make().get()), Extras.dyeable(product.make().get()), needs(product)));
         }
      }

      Component title = Component.literal(Names.of(v) + ", ").append(Workshop.job(v));
      return new CounterNet.Open(v.getId(), title, v.getVillagerData().level(), offers);
   }

   /** How {@code s}'s villager's work is coming along, for {@code p}. */
   static CounterNet.Live live(ServerPlayer p, Session s) {
      Villager v = s.villager;
      Products.Trade trade = Products.of(v);
      Work w = Work.of(v);
      String making = "";
      int percent = 0;
      int stage = -1;
      int within = 0;
      Products.Product now = trade == null || w.making == null || w.source == Work.Source.HAUL || w.task != Work.Task.CRAFT ? null
         : Products.product(trade, w.making);
      if (now != null) {
         making = now.key();
         percent = Math.min(99, w.progress * 100 / Math.max(1, Workshop.ticks(v, now)));
         stage = Workshop.stage(v, trade, now);
         within = Workshop.within(v, trade, now);
      }

      List<CounterNet.Job> jobs = new ArrayList<>();
      Work.Order first = w.open();
      for (int i = 0; i < w.orders.size(); i++) {
         Work.Order o = w.orders.get(i);
         Products.Product q = Products.product(trade, o.product());
         if (q == null) {
            continue;
         }

         boolean working = o == first && now != null && w.source == Work.Source.ORDER && now.key().equals(o.product());
         jobs.add(new CounterNet.Job(i, o.product(), q.make().get(), Workshop.ordered(q, o.times()), o.times(), o.done(), working ? percent : 0,
            working ? stage : -1, o.ready(), o.player().equals(p.getUUID()), o.name(), o.extras().said(enchantName((ServerLevel)v.level(), o.extras()))));
      }

      String doing = com.wildminds.villager.Status.doing((ServerLevel)v.level(), v);
      String waiting = Workshop.waiting(v);
      return new CounterNet.Live(v.getId(), v.getVillagerData().level(), making, percent, stage, within, doing == null ? "" : doing, waiting == null ? "" : waiting,
         Orders.commissionLuck(p) > 0 ? Map.of() : new HashMap<>(w.stock), jobs, s.said);
   }

   /** The name of {@code x}'s enchantment ("Efficiency"), or "". */
   static String enchantName(ServerLevel level, Extras x) {
      if (x.enchant().isEmpty()) {
         return "";
      }

      var id = net.minecraft.resources.Identifier.tryParse(x.enchant());
      return id == null ? x.enchant() : level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
         .get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, id))
         .map(e -> e.value().description().getString()).orElse(x.enchant());
   }

   /** Twice a second: each open counter's news, to its player (its offers again if it has gone up a level); counters left behind, closed. */
   public static void tick(MinecraftServer server) {
      if (SESSIONS.isEmpty() || server.getTickCount() % 10 != 0) {
         return;
      }

      for (Iterator<Map.Entry<UUID, Session>> it = SESSIONS.entrySet().iterator(); it.hasNext(); ) {
         Map.Entry<UUID, Session> e = it.next();
         ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
         Session s = e.getValue();
         Villager v = s.villager;
         if (p == null || !p.isAlive() || !v.isAlive() || v.level() != p.level() || p.distanceTo(v) > REACH || Products.of(v) == null) {
            it.remove();
            continue;
         }

         if (v.getVillagerData().level() != s.level) {
            s.level = v.getVillagerData().level();
            ServerPlayNetworking.send(p, catalogue(p, v));
         }

         ServerPlayNetworking.send(p, live(p, s));
      }
   }

   /** The villager of {@code p}'s open counter, if it is {@code id}; else null. */
   static @Nullable Session at(ServerPlayer p, int id) {
      Session s = SESSIONS.get(p.getUUID());
      return s != null && s.villager.getId() == id && s.villager.isAlive() && s.villager.level() == p.level() && p.distanceTo(s.villager) <= REACH ? s : null;
   }

   /** It answers {@code p} (at its counter, and in a bubble over its head). */
   static void answer(ServerPlayer p, Session s, String line) {
      s.said = line;
      Speech.say(s.villager, Net.SPEECH, Component.literal(line), 70);
      ServerPlayNetworking.send(p, live(p, s));
   }

   public static void commission(ServerPlayer p, int id, String key, int times) {
      commission(p, id, key, times, Extras.NONE);
   }

   public static void commission(ServerPlayer p, int id, String key, int times, Extras extras) {
      Session s = at(p, id);
      if (s == null) {
         return;
      }

      Villager v = s.villager;
      Products.Product product = Products.product(Products.of(v), key);
      if (product == null) {
         return;
      }

      int n = Math.max(1, Math.min(Orders.MAX_TIMES, times));
      Extras x = allowed((ServerLevel)v.level(), v, product, extras.clean());
      Orders.Result r = Orders.place((ServerLevel)v.level(), v, p, product, n, Extras.cost(Orders.price(v, p, product, 1), x, n), true, x);
      answer(p, s, r.line());
   }

   /** {@code x}, as {@code v} can do it for {@code product}: an enchantment it knows (no higher than it can), a colour if it takes one. */
   static Extras allowed(ServerLevel level, Villager v, Products.Product product, Extras x) {
      ItemStack made = product.make().get();
      String enchant = "";
      int lvl = 0;
      if (!x.enchant().isEmpty()) {
         for (String e : enchants(level, v, made)) {
            String[] parts = e.split("\\|");
            if (parts[0].equals(x.enchant())) {
               enchant = parts[0];
               lvl = Math.max(1, Math.min(Integer.parseInt(parts[2]), x.level()));
            }
         }
      }

      return new Extras(x.own(), x.care(), enchant, lvl, Extras.dyeable(made) ? x.dye() : -1, x.engrave());
   }

   /**
    * The enchantments {@code v} can work into {@code made}, as an enchanting table would offer them ("id|name|most": the
    * highest level it can manage, a level under its own); none for a novice, or a thing that takes none.
    */
   static List<String> enchants(ServerLevel level, Villager v, ItemStack made) {
      int most = v.getVillagerData().level() - 1;
      List<String> out = new ArrayList<>();
      if (most < 1 || !made.isEnchantable()) {
         return out;
      }

      var registry = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
      registry.get(net.minecraft.tags.EnchantmentTags.IN_ENCHANTING_TABLE).ifPresent(set -> {
         for (var e : set) {
            if (e.value().isPrimaryItem(made) && e.unwrapKey().isPresent()) {
               out.add(e.unwrapKey().get().identifier() + "|" + e.value().description().getString() + "|" + Math.min(e.value().getMaxLevel(), most));
            }
         }
      });
      out.sort(java.util.Comparator.comparing(e -> e.split("\\|")[1]));
      return out;
   }

   /** What {@code product} is made of, for a player's game to count in their inventory ("item:minecraft:iron_ingot:3", "tag:minecraft:planks:8"). */
   static List<String> needs(Products.Product product) {
      List<String> out = new ArrayList<>();
      for (Products.Need n : product.needs()) {
         if (n.item() != null) {
            out.add("item:" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(n.item()) + ":" + n.count());
         } else if (n.tag() != null) {
            out.add("tag:" + n.tag().location() + ":" + n.count());
         }
      }

      return out;
   }

   public static void collect(ServerPlayer p, int id) {
      Session s = at(p, id);
      if (s == null) {
         return;
      }

      Villager v = s.villager;
      Work w = Work.of(v);
      Products.Trade trade = Products.of(v);
      List<String> got = new ArrayList<>();
      for (Iterator<Work.Order> it = w.orders.iterator(); it.hasNext(); ) {
         Work.Order o = it.next();
         Products.Product product = o.ready() && o.player().equals(p.getUUID()) ? Products.product(trade, o.product()) : null;
         if (product != null) {
            Orders.hand(v, p, product, o.times(), o.extras(), o.grades());
            got.add(product.some(o.times()));
            it.remove();
         }
      }

      if (got.isEmpty()) {
         answer(p, s, "Nothing of yours is ready yet.");
         return;
      }

      w.save();
      answer(p, s, Workshop.ChatLines.pick(v.getRandom(), "Here you are: " + Orders.join(got) + ". Made it myself!",
         "All yours. " + Workshop.cap(Orders.join(got)) + ". Enjoy!", "There you go! Thanks for the work."));
   }

   public static void cancel(ServerPlayer p, int id, int index) {
      Session s = at(p, id);
      if (s == null) {
         return;
      }

      Villager v = s.villager;
      Work w = Work.of(v);
      if (index < 0 || index >= w.orders.size()) {
         return;
      }

      Work.Order o = w.orders.get(index);
      if (!o.player().equals(p.getUUID()) || o.ready()) {
         return;
      }

      answer(p, s, Orders.cancel(v, p, Products.of(v), w, List.of(o)));
   }

   public static void classic(ServerPlayer p, int id) {
      Session s = at(p, id);
      if (s == null) {
         return;
      }

      SESSIONS.remove(p.getUUID());
      Villager v = s.villager;
      if (!v.isTrading() && !v.isBaby() && !v.getOffers().isEmpty()) {
         ((VillagerAccessor)v).wildminds$startTrading(p);
      } else {
         v.setUnhappyCounter(40);
         p.closeContainer();
      }
   }

   /** {@code p}'s counter closed (from the server's side). */
   public static void close(ServerPlayer p) {
      SESSIONS.remove(p.getUUID());
   }

   /** Tests: forgets every open counter. */
   public static void forget() {
      SESSIONS.clear();
   }
}
