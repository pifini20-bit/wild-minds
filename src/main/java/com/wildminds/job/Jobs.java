package com.wildminds.job;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.wildminds.Config;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.jspecify.annotations.Nullable;

/**
 * Villagers' work, in their brains: making things (Craft) at work and, for orders, in their free hours; and the limit
 * on how many may share a trade: a villager looking for work passes over a workstation whose trade already has as many
 * villagers near as the limit allows (two, as set), those already in it and those on their way to take it up.
 */
public final class Jobs {
   /** The villager whose brain is being made just now (its packages are made for it). */
   private static final ThreadLocal<Villager> BUILDING = new ThreadLocal<>();
   private static final Map<ResourceKey<PoiType>, Optional<Holder<VillagerProfession>>> TRADE_OF = new HashMap<>();
   private static final Map<Villager, Map<ResourceKey<PoiType>, long[]>> COUNTED = new WeakHashMap<>();

   private Jobs() {
   }

   public static void init() {
      Workstations.init();
      // (what each villager is making and has been asked for, saved with it)
      Objects.requireNonNull(Work.WORK);
      // a player who crouches and uses the block a villager is working at lends it a hand
      net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
         if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && player.isShiftKeyDown() && player.getMainHandItem().isEmpty()
            && world instanceof ServerLevel level && player instanceof net.minecraft.server.level.ServerPlayer sp
            && Workshop.help(level, sp, hit.getBlockPos())) {
            return net.minecraft.world.InteractionResult.SUCCESS;
         }

         return net.minecraft.world.InteractionResult.PASS;
      });
   }

   public static void building(@Nullable Villager v) {
      if (v == null) {
         BUILDING.remove();
      } else {
         BUILDING.set(v);
      }
   }

   /** The villager whose brain is being made, if any. */
   public static @Nullable Villager buildingFor() {
      return BUILDING.get();
   }

   /** The job sites the villager whose brain is being made may take up: as before, less trades already full near it. */
   public static Predicate<Holder<PoiType>> limited(Predicate<Holder<PoiType>> sites) {
      Villager v = BUILDING.get();
      if (v == null) {
         return sites;
      }

      return h -> sites.test(h) && mayTake(v, h);
   }

   /** Whether {@code v} may take up a job site of kind {@code site}: its own trade's, or one not yet full near it. */
   public static boolean mayTake(Villager v, Holder<PoiType> site) {
      int limit = Config.get.jobs.limit;
      if (limit <= 0 || !(v.level() instanceof ServerLevel level)) {
         return true;
      }

      if (v.getVillagerData().profession().value().heldJobSite().test(site)) {
         return true;
      }

      ResourceKey<PoiType> key = site.unwrapKey().orElse(null);
      Holder<VillagerProfession> trade = key == null ? null : tradeOf(site, key);
      if (trade == null) {
         return true;
      }

      long now = level.getGameTime();
      long[] counted = COUNTED.computeIfAbsent(v, k -> new HashMap<>()).computeIfAbsent(key, k -> new long[]{Long.MIN_VALUE, 0L});
      // (counted afresh each tick it looks: one that took up a workstation a moment ago is counted at once)
      if (now != counted[0]) {
         counted[0] = now;
         counted[1] = count(level, v, trade, key);
      }

      return counted[1] < limit;
   }

   /** How many villagers near {@code v} (not it) are of {@code trade}, or on their way to a workstation of kind {@code site}. */
   public static int count(ServerLevel level, Villager v, Holder<VillagerProfession> trade, ResourceKey<PoiType> site) {
      double r = Math.max(8, Config.get.jobs.limitRadius);
      ResourceKey<VillagerProfession> job = trade.unwrapKey().orElse(null);
      int n = 0;
      for (Villager o : com.wildminds.folk.Folk.near(level, v.getBoundingBox().inflate(r), o -> o != v && o.isAlive() && !o.isBaby())) {
         if (job != null && o.getVillagerData().profession().is(job)) {
            n++;
            continue;
         }

         GlobalPos going = o.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE).orElse(null);
         if (going != null && going.dimension() == level.dimension()
            && level.getPoiManager().getType(going.pos()).flatMap(Holder::unwrapKey).filter(site::equals).isPresent()) {
            n++;
         }
      }

      return n;
   }

   /** The trade whose workstation is of kind {@code site}. */
   static @Nullable Holder<VillagerProfession> tradeOf(Holder<PoiType> site, ResourceKey<PoiType> key) {
      return TRADE_OF.computeIfAbsent(key, k -> BuiltInRegistries.VILLAGER_PROFESSION.listElements()
         .filter(p -> !p.is(VillagerProfession.NONE) && p.value().heldJobSite().test(site))
         .findFirst().map(p -> (Holder<VillagerProfession>)p)).orElse(null);
   }

   // ---- their brains

   /** A villager's work package, with making things. */
   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> work(
      ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> made) {
      return ImmutableList.<Pair<Integer, ? extends BehaviorControl<? super Villager>>>builder().addAll(made).add(Pair.of(4, new Craft(false))).build();
   }

   /** A villager's idle package, with working on orders. */
   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> idle(
      ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> made) {
      return ImmutableList.<Pair<Integer, ? extends BehaviorControl<? super Villager>>>builder().addAll(made).add(Pair.of(4, new Craft(true))).build();
   }
}
