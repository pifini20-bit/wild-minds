package com.wildminds.net;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * A villager's workshop counter, between the server and a player's screen: what it makes (each kind of thing in each
 * material, its price, time, materials and how it is made), and, while the screen is open, how its work is coming
 * along; and back, what the player orders, collects or calls off.
 */
public final class CounterNet {
   private CounterNet() {
   }

   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(Live.TYPE, Live.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Commission.TYPE, Commission.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Collect.TYPE, Collect.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Cancel.TYPE, Cancel.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Classic.TYPE, Classic.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Close.TYPE, Close.CODEC);
   }

   private static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("wildminds", path);
   }

   /**
    * One thing it can make: its key; its kind ("sword") as named, and material ("iron"); its icon and its material's;
    * what one order costs (in emeralds, for this player) and takes (seconds); how many one making gives; what it is made
    * of, said; what the player must bring (a netherite ingot; empty if nothing); the level it takes; how it is made, step
    * by step, and where each step is done ("an anvil"; "" at its workstation; "!" first when its workshop has none).
    */
   public record Offer(String key, String kind, String kindName, String material, ItemStack icon, ItemStack materialIcon, int price, int seconds,
      int each, String needs, ItemStack brought, int level, List<String> stages, List<String> stations, List<String> enchants, boolean dyeable,
      List<String> needItems) {
      static void write(RegistryFriendlyByteBuf buf, Offer o) {
         buf.writeUtf(o.key, 64);
         buf.writeUtf(o.kind, 64);
         buf.writeUtf(o.kindName, 64);
         buf.writeUtf(o.material, 32);
         ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, o.icon);
         ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, o.materialIcon);
         buf.writeVarInt(o.price);
         buf.writeVarInt(o.seconds);
         buf.writeVarInt(o.each);
         buf.writeUtf(o.needs, 256);
         ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, o.brought);
         buf.writeVarInt(o.level);
         buf.writeVarInt(o.stages.size());
         for (int i = 0; i < o.stages.size(); i++) {
            buf.writeUtf(o.stages.get(i), 64);
            buf.writeUtf(i < o.stations.size() ? o.stations.get(i) : "", 64);
         }

         strings(buf, o.enchants);
         buf.writeBoolean(o.dyeable);
         strings(buf, o.needItems);
      }

      static void strings(RegistryFriendlyByteBuf buf, List<String> list) {
         buf.writeVarInt(list.size());
         for (String s : list) {
            buf.writeUtf(s, 128);
         }
      }

      static List<String> strings(RegistryFriendlyByteBuf buf) {
         int n = Math.min(buf.readVarInt(), 64);
         List<String> out = new ArrayList<>(n);
         for (int i = 0; i < n; i++) {
            out.add(buf.readUtf(128));
         }

         return out;
      }

      static Offer read(RegistryFriendlyByteBuf buf) {
         String key = buf.readUtf(64);
         String kind = buf.readUtf(64);
         String kindName = buf.readUtf(64);
         String material = buf.readUtf(32);
         ItemStack icon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
         ItemStack materialIcon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
         int price = buf.readVarInt();
         int seconds = buf.readVarInt();
         int each = buf.readVarInt();
         String needs = buf.readUtf(256);
         ItemStack brought = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
         int level = buf.readVarInt();
         int n = Math.min(buf.readVarInt(), 16);
         List<String> stages = new ArrayList<>(n);
         List<String> stations = new ArrayList<>(n);
         for (int i = 0; i < n; i++) {
            stages.add(buf.readUtf(64));
            stations.add(buf.readUtf(64));
         }

         List<String> enchants = strings(buf);
         boolean dyeable = buf.readBoolean();
         return new Offer(key, kind, kindName, material, icon, materialIcon, price, seconds, each, needs, brought, level, stages, stations, enchants, dyeable,
            strings(buf));
      }
   }

   /** Open its counter: villager {@code villager}, so called ({@code title}), at {@code level}, making {@code offers}. */
   public record Open(int villager, Component title, int level, List<Offer> offers) implements CustomPacketPayload {
      public static final Type<Open> TYPE = new Type<>(id("counter_open"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of((buf, o) -> {
         buf.writeVarInt(o.villager);
         ComponentSerialization.STREAM_CODEC.encode(buf, o.title);
         buf.writeVarInt(o.level);
         buf.writeVarInt(o.offers.size());
         for (Offer offer : o.offers) {
            Offer.write(buf, offer);
         }
      }, buf -> {
         int villager = buf.readVarInt();
         Component title = ComponentSerialization.STREAM_CODEC.decode(buf);
         int level = buf.readVarInt();
         int n = Math.min(buf.readVarInt(), 256);
         List<Offer> offers = new ArrayList<>(n);
         for (int i = 0; i < n; i++) {
            offers.add(Offer.read(buf));
         }

         return new Open(villager, title, level, offers);
      });

      @Override
      public Type<Open> type() {
         return TYPE;
      }
   }

   /**
    * One order on its list: its place, what ({@code key}, as {@code name}, its icon), how many makings and how many are
    * done; the one being made now: how far ({@code percent}) and at which step ({@code stage}, -1 if it is not being made);
    * done; the viewer's own; whose.
    */
   public record Job(int index, String key, ItemStack icon, String name, int times, int done, int percent, int stage, boolean ready, boolean mine,
      String who, String extras) {
   }

   /**
    * How its work is coming along (sent while the counter is open): its level; what it is making now ({@code making},
    * "" if nothing), how far, at which step and how far through it; what it is doing, said; what it waits for ("" if nothing); what it has
    * ready on its shelf; its orders; and its last word to the viewer ("" if none).
    */
   public record Live(int villager, int level, String making, int percent, int stage, int within, String doing, String waiting, Map<String, Integer> stock,
      List<Job> jobs, String said) implements CustomPacketPayload {
      public static final Type<Live> TYPE = new Type<>(id("counter_live"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Live> CODEC = StreamCodec.of((buf, l) -> {
         buf.writeVarInt(l.villager);
         buf.writeVarInt(l.level);
         buf.writeUtf(l.making, 64);
         buf.writeVarInt(l.percent);
         buf.writeVarInt(l.stage + 1);
         buf.writeVarInt(l.within);
         buf.writeUtf(l.doing, 256);
         buf.writeUtf(l.waiting, 128);
         buf.writeVarInt(l.stock.size());
         l.stock.forEach((k, v) -> {
            buf.writeUtf(k, 64);
            buf.writeVarInt(v);
         });
         buf.writeVarInt(l.jobs.size());
         for (Job j : l.jobs) {
            buf.writeVarInt(j.index);
            buf.writeUtf(j.key, 64);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, j.icon);
            buf.writeUtf(j.name, 96);
            buf.writeVarInt(j.times);
            buf.writeVarInt(j.done);
            buf.writeVarInt(j.percent);
            buf.writeVarInt(j.stage + 1);
            buf.writeBoolean(j.ready);
            buf.writeBoolean(j.mine);
            buf.writeUtf(j.who, 64);
            buf.writeUtf(j.extras, 160);
         }

         buf.writeUtf(l.said, 256);
      }, buf -> {
         int villager = buf.readVarInt();
         int level = buf.readVarInt();
         String making = buf.readUtf(64);
         int percent = buf.readVarInt();
         int stage = buf.readVarInt() - 1;
         int within = buf.readVarInt();
         String doing = buf.readUtf(256);
         String waiting = buf.readUtf(128);
         int n = Math.min(buf.readVarInt(), 256);
         Map<String, Integer> stock = new HashMap<>();
         for (int i = 0; i < n; i++) {
            stock.put(buf.readUtf(64), buf.readVarInt());
         }

         int jobsN = Math.min(buf.readVarInt(), 64);
         List<Job> jobs = new ArrayList<>(jobsN);
         for (int i = 0; i < jobsN; i++) {
            jobs.add(new Job(buf.readVarInt(), buf.readUtf(64), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readUtf(96), buf.readVarInt(),
               buf.readVarInt(), buf.readVarInt(), buf.readVarInt() - 1, buf.readBoolean(), buf.readBoolean(), buf.readUtf(64), buf.readUtf(160)));
         }

         return new Live(villager, level, making, percent, stage, within, doing, waiting, stock, jobs, buf.readUtf(256));
      });

      @Override
      public Type<Live> type() {
         return TYPE;
      }
   }

   /** Order {@code times} makings of {@code key} from villager {@code villager}, with {@code extras}. */
   public record Commission(int villager, String key, int times, com.wildminds.job.Extras extras) implements CustomPacketPayload {
      public static final Type<Commission> TYPE = new Type<>(id("counter_commission"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Commission> CODEC = StreamCodec.of((buf, c) -> {
         buf.writeVarInt(c.villager);
         buf.writeUtf(c.key, 64);
         buf.writeVarInt(c.times);
         com.wildminds.job.Extras.STREAM.encode(buf, c.extras);
      }, buf -> new Commission(buf.readVarInt(), buf.readUtf(64), buf.readVarInt(), com.wildminds.job.Extras.STREAM.decode(buf)));

      @Override
      public Type<Commission> type() {
         return TYPE;
      }
   }

   /** Take what is ready of one's orders from villager {@code villager}. */
   public record Collect(int villager) implements CustomPacketPayload {
      public static final Type<Collect> TYPE = new Type<>(id("counter_collect"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Collect> CODEC = StreamCodec.of((buf, c) -> buf.writeVarInt(c.villager),
         buf -> new Collect(buf.readVarInt()));

      @Override
      public Type<Collect> type() {
         return TYPE;
      }
   }

   /** Call off one's order at place {@code index} on villager {@code villager}'s list. */
   public record Cancel(int villager, int index) implements CustomPacketPayload {
      public static final Type<Cancel> TYPE = new Type<>(id("counter_cancel"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Cancel> CODEC = StreamCodec.of((buf, c) -> {
         buf.writeVarInt(c.villager);
         buf.writeVarInt(c.index);
      }, buf -> new Cancel(buf.readVarInt(), buf.readVarInt()));

      @Override
      public Type<Cancel> type() {
         return TYPE;
      }
   }

   /** Trade with villager {@code villager} the game's own way (its trades window). */
   public record Classic(int villager) implements CustomPacketPayload {
      public static final Type<Classic> TYPE = new Type<>(id("counter_classic"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Classic> CODEC = StreamCodec.of((buf, c) -> buf.writeVarInt(c.villager),
         buf -> new Classic(buf.readVarInt()));

      @Override
      public Type<Classic> type() {
         return TYPE;
      }
   }

   /** The counter's screen was closed. */
   public record Close() implements CustomPacketPayload {
      public static final Type<Close> TYPE = new Type<>(id("counter_close"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Close> CODEC = StreamCodec.of((buf, c) -> {
      }, buf -> new Close());

      @Override
      public Type<Close> type() {
         return TYPE;
      }
   }
}
