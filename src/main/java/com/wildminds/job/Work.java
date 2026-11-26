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
   /** An order: who placed it, what (a thing of its trade) and how many makings, how many are done, what was paid. */
   public record Order(UUID player, String name, String product, int times, int done, int paid) {
      static final Codec<Order> CODEC = RecordCodecBuilder.create(i -> i.group(
         UUIDUtil.CODEC.fieldOf("player").forGetter(Order::player),
         Codec.STRING.fieldOf("name").forGetter(Order::name),
         Codec.STRING.fieldOf("product").forGetter(Order::product),
         Codec.INT.fieldOf("times").forGetter(Order::times),
         Codec.INT.fieldOf("done").forGetter(Order::done),
         Codec.INT.fieldOf("paid").forGetter(Order::paid)
      ).apply(i, Order::new));

      public boolean ready() {
         return this.done >= this.times;
      }

      Order made() {
         return new Order(this.player, this.name, this.product, this.times, this.done + 1, this.paid);
      }
   }

   /** As saved. */
   public record Saved(List<Order> orders, Map<String, Integer> stock, String making, int progress, String source) {
      public static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Order.CODEC.listOf().optionalFieldOf("orders", List.of()).forGetter(Saved::orders),
         Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("stock", Map.of()).forGetter(Saved::stock),
         Codec.STRING.optionalFieldOf("making", "").forGetter(Saved::making),
         Codec.INT.optionalFieldOf("progress", 0).forGetter(Saved::progress),
         Codec.STRING.optionalFieldOf("source", "").forGetter(Saved::source)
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
      STOCK
   }

   private final Villager v;
   final List<Order> orders = new ArrayList<>();
   final Map<String, Integer> stock = new HashMap<>();
   /** What it is making (a thing of its trade), or null; how far along (ticks of work); for what. */
   @Nullable String making;
   int progress;
   Source source = Source.STOCK;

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
      }
   }

   public static Work of(Villager v) {
      return WORKS.computeIfAbsent(v, Work::new);
   }

   /** Writes it down (on the villager, saved with it). */
   void save() {
      this.v.setAttached(WORK, new Saved(List.copyOf(this.orders), Map.copyOf(this.stock), this.making == null ? "" : this.making,
         this.progress, this.source.name()));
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

   /** How many things it has ready to sell, of all kinds. */
   public int stocked() {
      int n = 0;
      for (int c : this.stock.values()) {
         n += c;
      }

      return n;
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
      this.making = null;
      this.progress = 0;
      this.save();
   }
}
