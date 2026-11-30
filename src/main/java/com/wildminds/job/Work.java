package com.wildminds.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.Villager;
import org.jspecify.annotations.Nullable;

/**
 * A villager's work (saved with them): the orders players have placed with it, what it keeps ready to sell, and what it
 * is making now and how far along.
 */
public final class Work {
   /**
    * An order: who placed it, what (a thing of its trade) and how many makings, how many are done, what was paid (in
    * emeralds), how many of what they had to bring for it (a netherite ingot for each netherite thing) they handed over;
    * what else they asked for (Extras: their own materials, care, an enchantment, a colour, an engraving) and the materials
    * of their own they handed over (given back if it is called off).
    */
   public record Order(UUID player, String name, String product, int times, int done, int paid, int brought, Extras extras,
      List<net.minecraft.world.item.ItemStack> given, List<Integer> grades, int luckLevel) {
      public Order(UUID player, String name, String product, int times, int done, int paid, int brought) {
         this(player, name, product, times, done, paid, brought, Extras.NONE, List.of(), List.of(), 0);
      }

      static final Codec<Order> CODEC = RecordCodecBuilder.create(i -> i.group(
         UUIDUtil.CODEC.fieldOf("player").forGetter(Order::player),
         Codec.STRING.fieldOf("name").forGetter(Order::name),
         Codec.STRING.fieldOf("product").forGetter(Order::product),
         Codec.INT.fieldOf("times").forGetter(Order::times),
         Codec.INT.fieldOf("done").forGetter(Order::done),
         Codec.INT.fieldOf("paid").forGetter(Order::paid),
         Codec.INT.optionalFieldOf("brought", 0).forGetter(Order::brought),
         Extras.CODEC.optionalFieldOf("extras", Extras.NONE).forGetter(Order::extras),
         net.minecraft.world.item.ItemStack.CODEC.listOf().optionalFieldOf("given", List.of()).forGetter(Order::given),
         Codec.INT.listOf().optionalFieldOf("grades", List.of()).forGetter(Order::grades),
         Codec.intRange(0, 256).optionalFieldOf("luck_level", 0).forGetter(Order::luckLevel)
      ).apply(i, Order::new));

      public boolean ready() {
         return this.done >= this.times;
      }

      Order made(Quality grade) {
         var updated = new ArrayList<>(grades);
         updated.add(grade.ordinal());
         return new Order(this.player, this.name, this.product, this.times, this.done + 1, this.paid, this.brought, this.extras, this.given, List.copyOf(updated), luckLevel);
      }
   }

   /** As saved. */
   public record Saved(List<Order> orders, Map<String, Integer> stock, String making, int progress, String source, Map<String, Integer> supplies,
      Map<String, Integer> carry, Map<String, List<Integer>> made) {
      public static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Order.CODEC.listOf().optionalFieldOf("orders", List.of()).forGetter(Saved::orders),
         Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("stock", Map.of()).forGetter(Saved::stock),
         Codec.STRING.optionalFieldOf("making", "").forGetter(Saved::making),
         Codec.INT.optionalFieldOf("progress", 0).forGetter(Saved::progress),
         Codec.STRING.optionalFieldOf("source", "").forGetter(Saved::source),
         Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("supplies", Map.of()).forGetter(Saved::supplies),
         Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("carry", Map.of()).forGetter(Saved::carry),
         Codec.unboundedMap(Codec.STRING, Codec.INT.listOf()).optionalFieldOf("made", Map.of()).forGetter(Saved::made)
      ).apply(i, Saved::new));
   }

   public static final AttachmentType<Saved> WORK = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "work"),
      b -> b.persistent(Saved.CODEC));
   private static final Map<Villager, Work> WORKS = new WeakHashMap<>();

   /** Where what it is making comes from, and goes. */
   public enum Source {
      /** An order: its own supplies, handed to whoever ordered it. */
      ORDER,
      /** From the chest by its workstation, back into it. */
      CHEST,
      /** Its own supplies, kept to sell. */
      STOCK,
      /** A haul of what its village is short of (a miner's ore, a lumberjack's wood), to carry to them. */
      HAUL,
      /** A practice piece between jobs, from offcuts: for the learning of it, not to keep (Practice). */
      PRACTICE
   }

   /** What it is about: at its workstation, taking a haul to someone, or felling a tree. */
   public enum Task {
      CRAFT,
      /** Putting in a station its workshop lacks (Smithy). */
      BUILD,
      DELIVER,
      FELL,
      SHEAR,
      MINE
   }

   private final Villager v;
   final List<Order> orders = new ArrayList<>();
   final Map<String, Integer> stock = new HashMap<>();
   /** What it is making (a thing of its trade), or null; how far along (ticks of work); for what. */
   @Nullable String making;
   int progress;
   Source source = Source.STOCK;
   /** Since when it has had nothing to do at work (not saved), for a practice piece between jobs. */
   long idleSince = Long.MIN_VALUE;
   /** Materials it has been brought (iron, wood...), to make things with; a supplier's hauls, to hand on. */
   final Map<String, Integer> supplies = new HashMap<>();
   final Map<String, Integer> carry = new HashMap<>();
   /** How well each thing made and not yet handed over was made (Quality, by product, oldest first). */
   final Map<String, List<Integer>> made = new HashMap<>();
   // this making, step by step (for now only): the step it is at, the steps it has had its chance of a mishap at, the
   // ticks of work done at the right station and in all, the hands lent and the mishaps
   int step = -1;
   int rolled;
   int rightTicks;
   int allTicks;
   int helped;
   int mishaps;
   /** The station it works at for this step (its workstation, if it makes do). */
   net.minecraft.core.@Nullable BlockPos spot;
   // (for now only: not saved)
   Task task = Task.CRAFT;
   @Nullable Villager deliverTo;
   Lumber.@Nullable Tree tree;
   int chop;
   long since;
   /** Making it from its own supplies (no one brings them here): it takes longer. */
   boolean own;
   /** What it waits for, to get on with its orders (and from whom), or null. */
   Supplies.@Nullable Wait waiting;
   long treeLooked = Long.MIN_VALUE;
   Lumber.@Nullable Tree treeFound;
   /** A shepherd's sheep; a miner's vein, how far through it, the ore it gave up on, and when it last looked. */
   net.minecraft.world.entity.animal.sheep.@Nullable Sheep sheep;
   Trips.@Nullable Vein vein;
   int oreAt;
   final java.util.Set<net.minecraft.core.BlockPos> given = new java.util.HashSet<>();
   long veinLooked = Long.MIN_VALUE;
   /** A station it is putting in, where, how far along; when it last looked; what it has asked its suppliers for, for one. */
   Steps.@Nullable Station building;
   net.minecraft.core.@Nullable BlockPos buildAt;
   int built;
   long buildLooked = Long.MIN_VALUE / 2;
   final Map<String, Integer> wish = new HashMap<>();
   /** What it wants brought for a house it is building for its village (not saved: asked again as it builds). */
   final Map<String, Integer> house = new HashMap<>();

   private Work(Villager v) {
      this.v = v;
      Saved saved = v.getAttached(WORK);
      if (saved != null) {
         this.orders.addAll(saved.orders());
         this.stock.putAll(saved.stock());
         this.making = saved.making().isEmpty() ? null : saved.making();
         this.progress = saved.progress();
         try {
            this.source = saved.source().isEmpty() ? Source.STOCK : Source.valueOf(saved.source());
         } catch (IllegalArgumentException e) {
            this.source = Source.STOCK;
         }

         this.supplies.putAll(saved.supplies());
         this.carry.putAll(saved.carry());
         saved.made().forEach((k, l) -> this.made.put(k, new ArrayList<>(l)));
      }
   }

   public static Work of(Villager v) {
      return WORKS.computeIfAbsent(v, Work::new);
   }

   /** Writes it down (on the villager, saved with it). */
   void save() {
      this.v.setAttached(WORK, new Saved(List.copyOf(this.orders), Map.copyOf(this.stock), this.making == null ? "" : this.making,
         this.progress, this.source.name(), Map.copyOf(this.supplies), Map.copyOf(this.carry), madeCopy()));
   }

   private Map<String, List<Integer>> madeCopy() {
      Map<String, List<Integer>> out = new HashMap<>();
      this.made.forEach((k, l) -> {
         if (!l.isEmpty()) {
            out.put(k, List.copyOf(l));
         }
      });
      return out;
   }

   /** A new making begins: its steps afresh. */
   void fresh() {
      this.step = -1;
      this.rolled = 0;
      this.rightTicks = 0;
      this.allTicks = 0;
      this.helped = 0;
      this.mishaps = 0;
      this.spot = null;
   }

   /** One more of {@code product} made, at {@code q}. */
   void made(String product, Quality q) {
      List<Integer> l = this.made.computeIfAbsent(product, k -> new ArrayList<>());
      l.add(q.ordinal());
      while (l.size() > 64) {
         l.remove(0);
      }
   }

   /** How well the next {@code product} to be handed over was made (and it is handed over); common if not known. */
   Quality takeMade(String product) {
      List<Integer> l = this.made.get(product);
      if (l == null || l.isEmpty()) {
         return Quality.COMMON;
      }

      // (the best first: a customer gets the best of what is ready)
      int best = 0;
      for (int i = 1; i < l.size(); i++) {
         if (l.get(i) > l.get(best)) {
            best = i;
         }
      }

      return Quality.of(l.remove(best));
   }

   // Older saves pooled grades by product. Newly finished batches belong to their order.
   Quality deliveryGrade(String key, int batch, int times, List<Integer> grades) {
      int index = batch - (times - grades.size());
      return index < 0 ? takeMade(key) : Quality.of(grades.get(index));
   }

   public List<Order> orders() {
      return this.orders;
   }

   public Map<String, Integer> stock() {
      return this.stock;
   }

   public @Nullable String making() {
      return this.making;
   }

   public int progress() {
      return this.progress;
   }

   public Source source() {
      return this.source;
   }

   /** Materials it has been brought (by key: "iron", "wood"...). */
   public Map<String, Integer> supplies() {
      return this.supplies;
   }

   /** What a supplier carries for its village. */
   public Map<String, Integer> carry() {
      return this.carry;
   }

   public Task task() {
      return this.task;
   }

   /** How many things it has ready to sell, of all kinds. */
   public int stocked() {
      int n = 0;
      for (int c : this.stock.values()) {
         n += c;
      }

      return n;
   }

   /** The order it is making its thing for just now (the first not done of what it is making), or null. */
   public @Nullable Order current() {
      if (this.source != Source.ORDER || this.making == null) {
         return null;
      }

      for (Order o : this.orders) {
         if (!o.ready() && o.product().equals(this.making)) {
            return o;
         }
      }

      return null;
   }

   /** The first order not yet done (what it works on first), or null. */
   public @Nullable Order open() {
      for (Order o : this.orders) {
         if (!o.ready()) {
            return o;
         }
      }

      return null;
   }

   /** Forgets everything (a villager that has lost its trade). */
   void clear() {
      this.orders.clear();
      this.stock.clear();
      this.made.clear();
      this.making = null;
      this.progress = 0;
      this.save();
   }
}
