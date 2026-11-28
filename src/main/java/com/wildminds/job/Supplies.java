package com.wildminds.job;

import com.wildminds.Config;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a village's iron, wood, grain and wool come from. The miner washes gravel at its ore sluice for what the village is short
 * of (iron, coal, stone; gold, redstone and lapis as it gains skill; at last diamonds), and the lumberjack fells trees
 * (Lumber) for wood; each carries what it has to those who need it (the smiths, the mason, the carpenter, the fletcher
 * and the rest), walks it over and hands it to them. A smith makes things with the iron it has been brought, and waits
 * for the miner when it has none. The farmer hands over the wheat and the vegetables it has harvested (from its own
 * stores; with none, it works its fields at its composter for more), to the baker above all; the shepherd shears the
 * sheep about its loom and brings the wool (as yarn too) to the leatherworker, the fletcher, and whoever makes beds,
 * carpets or paintings. A village with no miner (or none skilled enough), or no lumberjack, does without:
 * its villagers fetch their own, which takes them half as long again.
 */
public final class Supplies {
   /** A material a village's own supplier brings: how much a villager who uses it likes to keep, a haul, and its time. */
   public enum Supply {
      IRON("iron", Items.IRON_INGOT, Items.RAW_IRON, 8, 3, 400, 1),
      COPPER("copper", Items.COPPER_INGOT, Items.RAW_COPPER, 6, 3, 400, 1),
      COAL("coal", Items.COAL, Items.COAL, 6, 4, 300, 1),
      STONE("stone", Items.COBBLESTONE, Items.COBBLESTONE, 16, 8, 300, 1),
      GOLD("gold", Items.GOLD_INGOT, Items.RAW_GOLD, 4, 2, 500, 2),
      REDSTONE("redstone", Items.REDSTONE, Items.REDSTONE, 6, 4, 500, 3),
      LAPIS("lapis", Items.LAPIS_LAZULI, Items.LAPIS_LAZULI, 6, 4, 500, 3),
      DIAMOND("diamonds", Items.DIAMOND, Items.DIAMOND, 2, 1, 1200, 4),
      WOOD("wood", Items.OAK_LOG, Items.OAK_LOG, 24, 16, 300, 1),
      GRAIN("wheat", Items.WHEAT, Items.WHEAT, 18, 9, 300, 1),
      PRODUCE("produce", Items.POTATO, Items.CARROT, 8, 6, 300, 1),
      WOOL("wool", Items.WOOL.white(), Items.WOOL.white(), 8, 3, 300, 1);

      public final String said;
      /** What it is handed over as, and what its supplier holds while getting it. */
      final Item item;
      final Item raw;
      final int target;
      final int haul;
      final int ticks;
      /** The supplier's level it takes to get it. */
      final int level;

      Supply(String said, Item item, Item raw, int target, int haul, int ticks, int level) {
         this.said = said;
         this.item = item;
         this.raw = raw;
         this.target = target;
         this.haul = haul;
         this.ticks = ticks;
         this.level = level;
      }

      /** The trade that brings it. */
      public String supplier() {
         return switch (this) {
            case WOOD -> "wildminds:lumberjack";
            case GRAIN, PRODUCE -> "minecraft:farmer";
            case WOOL -> "minecraft:shepherd";
            default -> "wildminds:miner";
         };
      }

      /** Whether it is dug as ore (a miner can go out to it where it lies open). */
      public boolean ore() {
         return this == IRON || this == COPPER || this == COAL || this == GOLD || this == REDSTONE || this == LAPIS || this == DIAMOND;
      }

      /** What its supplier is doing, getting it at its workstation. */
      public String getting() {
         return switch (this) {
            case WOOD -> "Splitting logs for the village";
            case GRAIN -> "Threshing wheat for the village";
            case PRODUCE -> "Gathering produce for the village";
            case WOOL -> "Carding wool for the village";
            default -> "Washing gravel for " + this.said;
         };
      }

      public String key() {
         return this.name().toLowerCase(Locale.ROOT);
      }

      static @Nullable Supply of(String key) {
         for (Supply s : values()) {
            if (s.key().equals(key)) {
               return s;
            }
         }

         return null;
      }
   }

   /** What it is waiting for: a material, and who brings it. */
   public record Wait(Supply supply, Villager from) {
   }

   /** Things handed over, shown in the air a moment, then gone (they are in the other's stores). */
   private static final List<Object[]> SHOWN = new ArrayList<>();
   /** Thanks to be said a moment after a delivery. */
   private static final List<Object[]> THANKS = new ArrayList<>();

   private Supplies() {
   }

   public static boolean on() {
      return Config.get.jobs.supplyChain;
   }

   // ---- materials

   /** How much of which supplied materials one making of {@code p} takes (other materials: its maker's own). */
   public static Map<Supply, Integer> needs(Products.Product p) {
      Map<Supply, Integer> out = new EnumMap<>(Supply.class);
      for (Products.Need n : p.needs()) {
         Supply s = null;
         int count = n.count();
         if (n.item() != null) {
            Item i = n.item();
            if (i == Items.IRON_INGOT) {
               s = Supply.IRON;
            } else if (i == Items.IRON_NUGGET) {
               s = Supply.IRON;
               count = (count + 8) / 9;
            } else if (i == Items.COPPER_INGOT) {
               s = Supply.COPPER;
            } else if (i == Items.GOLD_INGOT) {
               s = Supply.GOLD;
            } else if (i == Items.GOLD_NUGGET) {
               s = Supply.GOLD;
               count = (count + 8) / 9;
            } else if (i == Items.DIAMOND) {
               s = Supply.DIAMOND;
            } else if (i == Items.REDSTONE) {
               s = Supply.REDSTONE;
            } else if (i == Items.LAPIS_LAZULI) {
               s = Supply.LAPIS;
            } else if (i == Items.COBBLESTONE || i == Items.STONE || i == Items.ANDESITE) {
               s = Supply.STONE;
            } else if (i == Items.STICK) {
               s = Supply.WOOD;
               count = (count + 1) / 2;
            } else if (i == Items.WHEAT) {
               s = Supply.GRAIN;
            } else if (i == Items.POTATO || i == Items.CARROT || i == Items.BEETROOT || i == Items.PUMPKIN || i == Items.SUGAR
               || i == Items.COCOA_BEANS || i == Items.EGG) {
               s = Supply.PRODUCE;
            } else if (i == Items.STRING) {
               // (yarn: four to a block of wool)
               s = Supply.WOOL;
               count = (count + 3) / 4;
            }
         } else if (n.tag() == ItemTags.PLANKS) {
            s = Supply.WOOD;
         } else if (n.tag() == ItemTags.LOGS) {
            s = Supply.WOOD;
            count *= 4;
         } else if (n.tag() == ItemTags.COALS) {
            s = Supply.COAL;
         } else if (n.tag() == ItemTags.WOOL) {
            s = Supply.WOOL;
         }

         if (s != null) {
            out.merge(s, count, Integer::sum);
         }
      }

      return out;
   }

   /** The supplied materials {@code v}'s trade uses, at its level. */
   static Set<Supply> uses(Villager v) {
      Set<Supply> out = EnumSet.noneOf(Supply.class);
      Products.Trade trade = Products.of(v);
      if (trade != null) {
         int skill = v.getVillagerData().level();
         for (Products.Product p : trade.products()) {
            if (p.level() <= skill) {
               out.addAll(needs(p).keySet());
            }
         }
      }

      return out;
   }

   /** Whether {@code v} brings {@code s} to the village (its trade, and skilled enough). */
   public static boolean brings(Villager v, Supply s) {
      return on() && v.getVillagerData().profession().unwrapKey().map(k -> k.identifier().toString().equals(s.supplier())).orElse(false)
         && v.getVillagerData().level() >= s.level;
   }

   static boolean supplier(Villager v) {
      for (Supply s : Supply.values()) {
         if (brings(v, s)) {
            return true;
         }
      }

      return false;
   }

   /** The villagers of {@code v}'s village (near it), not it. */
   static List<Villager> village(ServerLevel level, Villager v) {
      double r = Math.max(8, Config.get.jobs.limitRadius);
      return level.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(r, 24.0, r), o -> o != v && o.isAlive() && !o.isBaby());
   }

   /** Who brings {@code s} to {@code v}'s village ({@code v} itself, if it does), or null. */
   public static @Nullable Villager bringer(ServerLevel level, Villager v, Supply s) {
      if (brings(v, s)) {
         return v;
      }

      for (Villager o : village(level, v)) {
         if (brings(o, s)) {
            return o;
         }
      }

      return null;
   }

   /** How much of {@code s} {@code v} has to work with (what it was brought; a supplier, what it carries too). */
   public static int have(Villager v, Supply s) {
      Work w = Work.of(v);
      return w.supplies.getOrDefault(s.key(), 0) + (brings(v, s) ? w.carry.getOrDefault(s.key(), 0) : 0);
   }

   /** {@code v}, building a house, would have {@code n} of {@code s} brought for it (0: nothing more). */
   public static void forHouse(Villager v, Supply s, int n) {
      Work w = Work.of(v);
      if (n <= 0) {
         w.house.remove(s.key());
      } else {
         w.house.put(s.key(), n);
      }
   }

   /** {@code v} got {@code n} of {@code s} (fetched itself, or handed it by a player). */
   public static void add(Villager v, Supply s, int n) {
      Work w = Work.of(v);
      w.supplies.merge(s.key(), n, Integer::sum);
      w.save();
   }

   /** Takes {@code n} of {@code s} from what {@code v} has (as far as it has it). */
   public static void take(Villager v, Supply s, int n) {
      use(v, s, n);
   }

   /** Takes {@code n} of {@code s} from what {@code v} has (as far as it has it). */
   static void use(Villager v, Supply s, int n) {
      Work w = Work.of(v);
      int from = Math.min(n, w.supplies.getOrDefault(s.key(), 0));
      if (from > 0) {
         w.supplies.merge(s.key(), -from, Integer::sum);
      }

      int rest = n - from;
      if (rest > 0 && brings(v, s)) {
         w.carry.merge(s.key(), -Math.min(rest, w.carry.getOrDefault(s.key(), 0)), Integer::sum);
      }

      w.supplies.values().removeIf(c -> c <= 0);
      w.carry.values().removeIf(c -> c <= 0);
   }

   /**
    * Whether {@code v} can make {@code p} now: null if it has what it needs or fetches its own (no one brings it here;
    * {@code own} then says so); else what it waits for, and from whom.
    */
   static @Nullable Wait check(ServerLevel level, Villager v, Products.Product p, boolean[] own) {
      own[0] = false;
      if (!on()) {
         return null;
      }

      for (Map.Entry<Supply, Integer> e : needs(p).entrySet()) {
         if (have(v, e.getKey()) >= e.getValue()) {
            continue;
         }

         Villager from = bringer(level, v, e.getKey());
         if (from != null) {
            return new Wait(e.getKey(), from);
         }

         own[0] = true;
      }

      return null;
   }

   /** {@code p} made: what it took of what {@code v} had is used up. */
   static void used(Villager v, Products.Product p) {
      for (Map.Entry<Supply, Integer> e : needs(p).entrySet()) {
         use(v, e.getKey(), Math.min(e.getValue(), have(v, e.getKey())));
      }
   }

   // ---- what the village is short of

   /** How much of {@code s} {@code v} would like to have: a store to work from, and what its orders take. */
   static int want(Villager v, Supply s) {
      Work w = Work.of(v);
      // (what it asked for, for a station it would build, or a house)
      int wish = w.wish.getOrDefault(s.key(), 0) + w.house.getOrDefault(s.key(), 0);
      if (!uses(v).contains(s)) {
         return wish;
      }

      int want = s.target + wish;
      Products.Trade trade = Products.of(v);
      for (Work.Order o : w.orders) {
         Products.Product p = Products.product(trade, o.product());
         if (p != null && !o.ready()) {
            want += needs(p).getOrDefault(s, 0) * (o.times() - o.done());
         }
      }

      return want;
   }

   /** How short {@code v} is of {@code s} (not counting what it carries for others). */
   static int short_(Villager v, Supply s) {
      return Math.max(0, want(v, s) - Work.of(v).supplies.getOrDefault(s.key(), 0));
   }

   /** Whether one in {@code v}'s village waits on an order for something {@code v} brings. */
   static boolean urgent(ServerLevel level, Villager v) {
      List<Villager> all = village(level, v);
      all.add(v);
      for (Villager o : all) {
         Work w = Work.of(o);
         if (w.waiting != null && brings(v, w.waiting.supply())) {
            return true;
         }
      }

      return false;
   }

   /** Crops a farmer, {@code v}, has harvested (in its own stores), taken up to carry round; keeps a little for itself. */
   static void gather(Villager v) {
      if (!brings(v, Supply.GRAIN)) {
         return;
      }

      var inv = v.getInventory();
      Work w = Work.of(v);
      boolean took = false;
      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack st = inv.getItem(i);
         Supply s = st.is(Items.WHEAT) ? Supply.GRAIN : st.is(Items.POTATO) || st.is(Items.CARROT) || st.is(Items.BEETROOT) ? Supply.PRODUCE : null;
         if (s == null) {
            continue;
         }

         // (six of each kept: its bread, and food to share)
         int spare = st.getCount() - 6;
         if (spare > 0) {
            st.shrink(spare);
            w.carry.merge(s.key(), spare, Integer::sum);
            took = true;
         }
      }

      if (took) {
         w.save();
      }
   }

   /** What a supplier, {@code v}, should get next: the material its village (itself too) is shortest of; null if none. */
   static @Nullable Supply next(ServerLevel level, Villager v) {
      List<Villager> all = village(level, v);
      // what an order waits on comes first (orders come first)
      for (Villager o : all) {
         Wait wait = Work.of(o).waiting;
         if (wait != null && brings(v, wait.supply()) && short_(o, wait.supply()) > Work.of(v).carry.getOrDefault(wait.supply().key(), 0)) {
            return wait.supply();
         }
      }

      Supply best = null;
      int most = 0;
      for (Supply s : Supply.values()) {
         if (!brings(v, s)) {
            continue;
         }

         int needed = short_(v, s);
         for (Villager o : all) {
            needed += short_(o, s);
         }

         needed -= Work.of(v).carry.getOrDefault(s.key(), 0);
         if (needed > most) {
            most = needed;
            best = s;
         }
      }

      return best;
   }

   /** Those each supplier could not get to, and till when it leaves them be. */
   private static final Map<Villager, Map<java.util.UUID, Long>> UNREACHABLE = new java.util.WeakHashMap<>();

   /** {@code v} could not get to {@code to}: it takes its things to others for a couple of minutes. */
   static void unreachable(Villager v, Villager to, long now) {
      UNREACHABLE.computeIfAbsent(v, k -> new java.util.HashMap<>()).put(to.getUUID(), now + 2400L);
   }

   static boolean reachable(Villager v, Villager to, long now) {
      Map<java.util.UUID, Long> m = UNREACHABLE.get(v);
      Long until = m == null ? null : m.get(to.getUUID());
      return until == null || now >= until;
   }

   /** Whom a supplier, {@code v}, should take what it carries to: the one most short of it (the nearer, of equals). */
   static @Nullable Villager customer(ServerLevel level, Villager v) {
      Work w = Work.of(v);
      if (w.carry.isEmpty()) {
         return null;
      }

      Villager best = null;
      double score = 0.0;
      long now = level.getGameTime();
      for (Villager o : village(level, v)) {
         if (!reachable(v, o, now)) {
            continue;
         }

         int lack = 0;
         for (Map.Entry<String, Integer> e : w.carry.entrySet()) {
            Supply s = Supply.of(e.getKey());
            if (s != null && e.getValue() > 0) {
               lack += Math.min(e.getValue(), short_(o, s));
            }
         }

         if (lack > 0) {
            double sc = lack + (Work.of(o).waiting != null ? 100.0 : 0.0) - o.distanceTo(v) * 0.05;
            if (best == null || sc > score) {
               best = o;
               score = sc;
            }
         }
      }

      return best;
   }

   // ---- handing over

   /** {@code from} hands {@code to} what it carries that {@code to} is short of: thrown across, thanked for. */
   static void handOver(ServerLevel level, Villager from, Villager to) {
      Work fw = Work.of(from);
      Work tw = Work.of(to);
      List<String> gave = new ArrayList<>();
      Item shown = null;
      for (Iterator<Map.Entry<String, Integer>> it = fw.carry.entrySet().iterator(); it.hasNext(); ) {
         Map.Entry<String, Integer> e = it.next();
         Supply s = Supply.of(e.getKey());
         if (s == null) {
            continue;
         }

         int n = Math.min(e.getValue(), short_(to, s));
         if (n <= 0) {
            continue;
         }

         tw.supplies.merge(s.key(), n, Integer::sum);
         e.setValue(e.getValue() - n);
         if (e.getValue() <= 0) {
            it.remove();
         }

         gave.add(s == Supply.WOOD ? "wood" : s.said);
         shown = shown == null ? s.item : shown;
      }

      fw.save();
      tw.save();
      if (gave.isEmpty()) {
         return;
      }

      // thrown across (seen; it is in their stores already)
      from.swing(InteractionHand.MAIN_HAND);
      Vec3 a = from.getEyePosition().add(0.0, -0.4, 0.0);
      Vec3 b = to.position().add(0.0, 1.0, 0.0);
      Vec3 throwV = b.subtract(a).scale(0.12).add(0.0, 0.15, 0.0);
      ItemEntity item = new ItemEntity(level, a.x, a.y, a.z, new ItemStack(shown, 1), throwV.x, throwV.y, throwV.z);
      item.setPickUpDelay(Short.MAX_VALUE);
      item.setThrower(from);
      level.addFreshEntity(item);
      SHOWN.add(new Object[]{item, level.getGameTime() + 14L});
      level.playSound(null, from.getX(), from.getY(), from.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.5F, 0.9F);
      from.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(to, true));
      to.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(from, true));
      String what = Orders.join(gave);
      String name = Names.of(to);
      String line = Workshop.ChatLines.pick(from.getRandom(), cap(what) + " for you, " + name + "!", "Here's your " + what + ", " + name + ".",
         "Fresh " + what + ", " + name + ". Use it well!");
      Speech.force(from, Net.SPEECH, Component.literal(line), 70, 0);
      THANKS.add(new Object[]{to, from, level.getGameTime() + 30L});
   }

   /** Each tick: things handed over vanish once caught; thanks are said. */
   static void tick() {
      for (Iterator<Object[]> it = SHOWN.iterator(); it.hasNext(); ) {
         Object[] o = it.next();
         ItemEntity item = (ItemEntity)o[0];
         if (item.isRemoved() || item.level().getGameTime() >= (Long)o[1]) {
            item.discard();
            it.remove();
         }
      }

      for (Iterator<Object[]> it = THANKS.iterator(); it.hasNext(); ) {
         Object[] o = it.next();
         Villager to = (Villager)o[0];
         if (to.isRemoved() || to.level().getGameTime() >= (Long)o[2]) {
            it.remove();
            if (to.isAlive()) {
               Villager from = (Villager)o[1];
               Speech.force(to, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(to.getRandom(), "Thanks, " + Names.of(from) + "!",
                  "Just what I needed. Thank you!", "Perfect, thanks " + Names.of(from) + ".")), 60, 0);
            }
         }
      }
   }

   static String cap(String s) {
      return Workshop.cap(s);
   }
}
