package com.wildminds.village;

import com.wildminds.Config;
import com.wildminds.job.Products;
import com.wildminds.job.Work;
import com.wildminds.job.Workshop;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Market day. Every seventh day, from morning to mid-afternoon, those of a village who have things ready on their shelves
 * set up stalls in a ring about its bell: each stands at its stall holding up its wares, calls them out, and sells what
 * is ready a quarter cheaper (at its counter, or asked in chat). A wandering trader may come to the market, going from
 * stall to stall and buying, and goes on its way after. With all sold, a villager goes back to its work.
 */
public final class Market {
   /** Market hours (the time of day). */
   static final long OPEN = 2000L;
   static final long CLOSE = 9000L;
   static final double RING = 5.0;
   /** Who sells at which village's market, and where its stall is. */
   private static final Map<Villager, Stall> SELLING = new WeakHashMap<>();
   /** Each villager's bell (and when it was looked for). */
   private static final Map<Villager, Bell> BELLS = new WeakHashMap<>();
   /** Traders come to market: whose market, what they have bought, whom they go to. */
   private static final Map<WanderingTrader, Visit> VISITS = new WeakHashMap<>();
   /** The markets a trader has been asked to (bell and day), so it is asked once. */
   private static final Set<String> ASKED = new HashSet<>();
   /** Bells that keep market by decree, and the day. */
   public static final Map<BlockPos, Long> DECREED = new java.util.concurrent.ConcurrentHashMap<>();
   /** Tests: bells that keep market whatever the day. */
   public static final Set<BlockPos> FORCED = new HashSet<>();

   record Stall(BlockPos bell, BlockPos spot) {
   }

   record Bell(@Nullable BlockPos at, long when) {
   }

   static final class Visit {
      final BlockPos bell;
      int bought;
      @Nullable Villager to;
      boolean leaving;

      Visit(BlockPos bell) {
         this.bell = bell;
      }
   }

   private Market() {
   }

   public static boolean on() {
      return Config.get.villages.market;
   }

   /** Whether the village of {@code bell} keeps market just now. */
   public static boolean open(ServerLevel level, BlockPos bell) {
      if (FORCED.contains(bell)) {
         return true;
      }

      // a market day by the Sovereign's decree
      Long decreed = DECREED.get(bell);
      long clockNow = level.getOverworldClockTime();
      if (on() && decreed != null && decreed == clockNow / 24000L && clockNow % 24000L >= OPEN && clockNow % 24000L < CLOSE) {
         return true;
      }

      if (!on()) {
         return false;
      }

      long clock = level.getOverworldClockTime();
      long day = clock / 24000L;
      long t = clock % 24000L;
      int every = Math.max(1, Config.get.villages.marketEvery);
      return day % every == every - 1 && t >= OPEN && t < CLOSE;
   }

   /** Whether {@code v} sells at a market just now (at its stall, or going to it). */
   public static boolean selling(Villager v) {
      return SELLING.containsKey(v);
   }

   /** Twice a second: the market's sellers to their stalls, and traders from stall to stall. */
   public static void tick(MinecraftServer server) {
      if (server.getTickCount() % 10 != 0 || (!on() && FORCED.isEmpty() && SELLING.isEmpty())) {
         return;
      }

      for (ServerLevel level : server.getAllLevels()) {
         Map<BlockPos, List<Villager>> markets = new HashMap<>();
         for (Villager v : level.getEntities(com.wildminds.folk.Folk.WILD_FOLK, o -> o.isAlive() && !o.isBaby())) {
            BlockPos bell = Products.of(v) == null || Work.of(v).stocked() == 0 || v.isSleeping() ? null : bell(level, v);
            if (bell == null || !open(level, bell)) {
               release(v);
               continue;
            }

            markets.computeIfAbsent(bell, b -> new ArrayList<>()).add(v);
         }

         for (Map.Entry<BlockPos, List<Villager>> e : markets.entrySet()) {
            stalls(level, e.getKey(), e.getValue());
            trader(level, e.getKey());
         }

         visits(level);
      }
   }

   /** {@code v}'s village's bell (its meeting place, or the nearest bell): looked for now and then. */
   public static @Nullable BlockPos bell(ServerLevel level, Villager v) {
      long now = level.getGameTime();
      Bell b = BELLS.get(v);
      if (b != null && now - b.when() < 200L) {
         return b.at();
      }

      BlockPos at = v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos)
         .filter(p -> p.closerToCenterThan(v.position(), 64.0)).orElse(null);
      if (at == null) {
         // (with no meeting place of its own: the nearest bell at its own level, not one up a cliff, or another village's)
         at = level.getPoiManager().findClosest(h -> h.is(PoiTypes.MEETING), p -> Math.abs(p.getY() - v.getBlockY()) <= 3, v.blockPosition(), 48,
            PoiManager.Occupancy.ANY).orElse(null);
      }

      BELLS.put(v, new Bell(at, now));
      return at;
   }

   /** The sellers of {@code bell}'s market, each to its stall in a ring about it; at it, they sell. */
   static void stalls(ServerLevel level, BlockPos bell, List<Villager> sellers) {
      sellers.sort(Comparator.comparing(Villager::getUUID));
      int n = Math.max(6, sellers.size());
      for (int i = 0; i < sellers.size(); i++) {
         Villager v = sellers.get(i);
         Stall s = SELLING.get(v);
         if (s == null || !s.bell().equals(bell)) {
            BlockPos spot = spot(level, bell, i * Math.PI * 2.0 / n);
            if (spot == null) {
               continue;
            }

            s = new Stall(bell, spot);
            SELLING.put(v, s);
            if (v.getRandom().nextInt(2) == 0) {
               Speech.say(v, Net.SPEECH, Component.literal(Workshop.cap(pick(v.getRandom(), "Market day! I'll get my stall set up.", "Off to market!",
                  "It's market day. Time to sell what's on my shelf."))), 60);
            }
         }

         serve(level, v, s);
      }
   }

   /** A stall's spot, about the bell at {@code angle}: standing room on firm ground, near the bell's height. */
   public static @Nullable BlockPos spot(ServerLevel level, BlockPos bell, double angle) {
      for (double r : new double[] {RING, RING - 1.0, RING + 1.0, RING - 2.0}) {
         int x = bell.getX() + (int)Math.round(Math.cos(angle) * r);
         int z = bell.getZ() + (int)Math.round(Math.sin(angle) * r);
         for (int dy = 2; dy >= -3; dy--) {
            BlockPos p = new BlockPos(x, bell.getY() + dy, z);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
               && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && level.getBlockState(p).getFluidState().isEmpty()) {
               return p;
            }
         }
      }

      return null;
   }

   /** {@code v} at (or going to) its stall: there, it holds up its wares and calls them out to whoever is about. */
   static void serve(ServerLevel level, Villager v, Stall s) {
      var brain = v.getBrain();
      double d = v.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(s.spot()));
      if (d > 1.5) {
         brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(s.spot(), 0.55F, 0));
         return;
      }

      brain.eraseMemory(MemoryModuleType.WALK_TARGET);
      v.getNavigation().stop();
      Player near = level.getNearestPlayer(v, 8.0);
      if (near != null && !near.isSpectator()) {
         brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(near, true));
      } else {
         brain.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(s.bell()));
      }

      Products.Product ware = ware(v);
      if (ware != null) {
         Workshop.show(v, ware.make().get());
      }

      RandomSource r = v.getRandom();
      if (ware != null && r.nextInt(30) == 0 && !Speech.spokeWithin(v, 300)) {
         String what = ware.plural();
         Speech.say(v, Net.SHOUT, Component.literal(pick(r, "Fresh " + what + "! Ready now, a quarter off!", Workshop.cap(what) + "! Market prices today!",
            "Get your " + what + " here!", "Finest " + what + " in the village! Cheap today!")), 70);
      }
   }

   /** What {@code v} has most of on its shelf, to hold up; null if nothing. */
   static Products.@Nullable Product ware(Villager v) {
      Work w = Work.of(v);
      Products.Trade trade = Products.of(v);
      return w.stock().entrySet().stream().filter(e -> e.getValue() > 0).max(Map.Entry.comparingByValue())
         .map(e -> Products.product(trade, e.getKey())).orElse(null);
   }

   static void release(Villager v) {
      if (SELLING.remove(v) != null) {
         Workshop.unshow(v);
      }
   }

   // ---- traders

   /** Once a market day a trader may come to {@code bell}'s market (one already about comes; else, now and then, one arrives). */
   static void trader(ServerLevel level, BlockPos bell) {
      long day = level.getOverworldClockTime() / 24000L;
      if (!Config.get.villages.marketTraders || !ASKED.add(bell.asLong() + "/" + day + "/" + level.dimension().identifier())) {
         return;
      }

      List<WanderingTrader> about = level.getEntitiesOfClass(WanderingTrader.class, new net.minecraft.world.phys.AABB(bell).inflate(64.0), WanderingTrader::isAlive);
      WanderingTrader t = about.isEmpty() ? null : about.getFirst();
      if (t == null && (FORCED.contains(bell) || level.getRandom().nextInt(2) == 0)) {
         t = summon(level, bell);
      }

      if (t != null) {
         VISITS.put(t, new Visit(bell));
      }
   }

   /** A wandering trader, arriving at the edge of {@code bell}'s village for its market. */
   public static @Nullable WanderingTrader summon(ServerLevel level, BlockPos bell) {
      RandomSource r = level.getRandom();
      for (int tries = 0; tries < 10; tries++) {
         double a = r.nextDouble() * Math.PI * 2.0;
         int x = bell.getX() + (int)(Math.cos(a) * 20.0);
         int z = bell.getZ() + (int)(Math.sin(a) * 20.0);
         int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
         if (Math.abs(y - bell.getY()) > 8) {
            continue;
         }

         WanderingTrader t = EntityTypes.WANDERING_TRADER.create(level, EntitySpawnReason.EVENT);
         if (t == null) {
            return null;
         }

         t.snapTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360.0F, 0.0F);
         t.setDespawnDelay(12000);
         t.setWanderTarget(bell);
         level.addFreshEntity(t);
         return t;
      }

      return null;
   }

   /** Traders at market: to a stall, buy, on to the next; four bought (or none left to buy from), on their way. */
   static void visits(ServerLevel level) {
      for (Iterator<Map.Entry<WanderingTrader, Visit>> it = VISITS.entrySet().iterator(); it.hasNext(); ) {
         Map.Entry<WanderingTrader, Visit> e = it.next();
         WanderingTrader t = e.getKey();
         Visit visit = e.getValue();
         if (!t.isAlive()) {
            it.remove();
            continue;
         }

         if (t.level() != level) {
            // (another world's market: seen to when that world is)
            continue;
         }

         if (visit.leaving) {
            if (!open(level, visit.bell)) {
               it.remove();
            }

            continue;
         }

         Villager to = visit.to;
         if (to == null || !to.isAlive() || !SELLING.containsKey(to) || Work.of(to).stocked() == 0) {
            to = null;
            double best = Double.MAX_VALUE;
            for (Map.Entry<Villager, Stall> s : SELLING.entrySet()) {
               if (s.getValue().bell().equals(visit.bell) && Work.of(s.getKey()).stocked() > 0 && s.getKey().level() == level) {
                  double d = s.getKey().distanceToSqr(t);
                  if (d < best) {
                     best = d;
                     to = s.getKey();
                  }
               }
            }

            visit.to = to;
         }

         if (to == null) {
            if (!open(level, visit.bell)) {
               leave(t, visit);
            }

            continue;
         }

         if (t.distanceTo(to) > 2.5) {
            t.getNavigation().moveTo(to, 0.55);
            continue;
         }

         t.getNavigation().stop();
         t.getLookControl().setLookAt(to);
         buy(level, t, to);
         visit.to = null;
         if (++visit.bought >= 4) {
            leave(t, visit);
         }
      }
   }

   /** {@code t} buys one thing from {@code v}'s stall. */
   static void buy(ServerLevel level, WanderingTrader t, Villager v) {
      Work w = Work.of(v);
      Products.Product ware = ware(v);
      if (ware == null) {
         return;
      }

      Workshop.sold(v, ware.key());
      // (a sale is a trade: it counts towards its next level)
      com.wildminds.job.Practice.learn(level, v, 2);
      v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
      t.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
      level.playSound(null, v.blockPosition(), net.minecraft.sounds.SoundEvents.VILLAGER_TRADE, net.minecraft.sounds.SoundSource.NEUTRAL, 0.8F, 1.0F);
      level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + v.getBbHeight() + 0.2, v.getZ(), 4, 0.3, 0.2, 0.3,
         0.0);
      Speech.force(v, Net.SPEECH, Component.literal(pick(v.getRandom(), "Sold! Safe travels, stranger.", "A pleasure! Come again next market.",
         "Sold, to the traveller!")), 60, 0);
      if (w.stocked() == 0) {
         release(v);
      }
   }

   static void leave(WanderingTrader t, Visit visit) {
      visit.leaving = true;
      t.setDespawnDelay(Math.min(t.getDespawnDelay(), 1200));
      Speech.say(t, Net.SPEECH, Component.literal(pick(t.getRandom(), "Good trading here. Until next market!", "Fine wares. I'm off.")), 60);
   }

   /** What {@code v} is about at market ("Selling bread at the market", "Going to market"); null if it is not. */
   public static @Nullable String doing(Villager v) {
      Stall s = SELLING.get(v);
      if (s == null) {
         return null;
      }

      Products.Product ware = ware(v);
      boolean there = v.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(s.spot())) <= 1.5;
      return there ? "Selling " + (ware == null ? "its wares" : ware.plural()) + " at the market" : "Going to market";
   }

   /** What a trader at market is about; null if it is not at one. */
   public static @Nullable String doing(WanderingTrader t) {
      Visit v = VISITS.get(t);
      return v == null ? null : v.leaving ? "Leaving the market" : v.to != null ? "Buying from " + Names.of(v.to) : "Looking round the market";
   }

   /** How many things {@code t} has bought at market. */
   public static int bought(WanderingTrader t) {
      Visit v = VISITS.get(t);
      return v == null ? 0 : v.bought;
   }

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }
}
