package com.wildminds.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.jspecify.annotations.Nullable;

/**
 * Trade routes: each settlement is joined by a road to the next greater one of its kingdom (a hamlet or a village to the
 * nearest town, a town to the nearest city, a city to the capital), as the pyramid of the realm has it. The road is laid a
 * leg at a time (forty blocks) where the land between is loaded, so it grows as the land is explored; it is a road of the
 * settlement's own style (Roads), over the ground, bridged over water.
 *
 * <p>Caravans travel the routes: a merchant and his pack donkeys, met on the road, walking it from one end to the other; at
 * its end, the settlement hears it come in.
 */
public final class Routes {
   /** A route: from a settlement to its greater one; laid as far as {@code at}; the trail laid (every few blocks, for caravans and the map). */
   public record Route(UUID from, UUID to, BlockPos at, boolean done, List<BlockPos> trail) {
      static final Codec<Route> CODEC = RecordCodecBuilder.create(i -> i.group(
         UUIDUtil.CODEC.fieldOf("from").forGetter(Route::from),
         UUIDUtil.CODEC.fieldOf("to").forGetter(Route::to),
         BlockPos.CODEC.fieldOf("at").forGetter(Route::at),
         Codec.BOOL.fieldOf("done").forGetter(Route::done),
         BlockPos.CODEC.listOf().optionalFieldOf("trail", List.of()).forGetter(Route::trail)
      ).apply(i, Route::new));
   }

   public record Saved(List<Route> routes) {
      static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Route.CODEC.listOf().optionalFieldOf("routes", List.of()).forGetter(Saved::routes)
      ).apply(i, Saved::new));
   }

   public static final AttachmentType<Saved> ROUTES = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "routes"),
      b -> b.persistent(Saved.CODEC));
   /** A leg of road laid at a time. */
   static final int LEG = 40;
   /** No greater settlement further than this is gone to. */
   static final int MAX = 2400;
   /** Caravans on the roads: by route (its from), the merchant and where on the trail it is going. */
   static final Map<UUID, Caravan> CARAVANS = new HashMap<>();
   /** When the next caravan may set out on each route (game time). */
   static final Map<UUID, Long> NEXT = new HashMap<>();
   /** Tests only: when set, only these settlements' routes are planned. */
   public static java.util.@Nullable Set<UUID> ONLY = null;
   /** Caravans come in (tests): by the settlement they came to, from where. */
   public static final Map<UUID, String> CAME = new HashMap<>();

   static final class Caravan {
      final UUID merchant;
      final List<UUID> pack;
      /** The settlement the road it walks goes to (a settlement may have had more than one road, as ranks changed). */
      final UUID to;
      int next;
      final int dir;
      long lost = -1;

      Caravan(UUID merchant, List<UUID> pack, UUID to, int next, int dir) {
         this.merchant = merchant;
         this.pack = pack;
         this.to = to;
         this.next = next;
         this.dir = dir;
      }
   }

   private Routes() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(ROUTES);
   }

   public static boolean on() {
      return Config.get.villages.tradeRoutes && Realm.on();
   }

   public static Saved saved(ServerLevel level) {
      return level.getAttachedOrElse(ROUTES, new Saved(List.of()));
   }

   static void save(ServerLevel level, List<Route> routes) {
      level.setAttached(ROUTES, new Saved(List.copyOf(routes)));
   }

   public static List<Route> routes(ServerLevel level) {
      return saved(level).routes();
   }

   /** The village style a kingdom's roads are laid in. */
   static String style(Realm.Kingdom k) {
      return switch (k) {
         case THORNWALD -> "taiga";
         case WHITECREST -> "snowy";
         case SUNREACH -> "desert";
         case AMBERVALE -> "savanna";
         default -> "plains";
      };
   }

   static int rank(ServerLevel level, Realm.Settlement s) {
      int r = java.util.Arrays.asList(Realm.RANKS).indexOf(s.rank());
      return Crown.on() && Crown.isCapital(level, s) ? 9 : Math.max(0, r);
   }

   /** The settlement {@code s} trades with: the nearest greater one of its kingdom (null for the capital, or one with none near). */
   public static Realm.@Nullable Settlement liege(ServerLevel level, Realm.Settlement s, List<Realm.Settlement> all) {
      int mine = rank(level, s);
      Realm.Settlement best = null;
      double bd = (double)MAX * MAX;
      for (Realm.Settlement o : all) {
         if (o.id().equals(s.id()) || !o.kingdom().equals(s.kingdom()) || rank(level, o) <= mine) {
            continue;
         }

         double d = o.bell().distSqr(s.bell());
         if (d < bd) {
            bd = d;
            best = o;
         }
      }

      return best;
   }

   /** Each settlement's route to its greater one, planned (once; a route laid stays laid). */
   public static void plan(ServerLevel level) {
      List<Realm.Settlement> all = Realm.settlements(level);
      List<Route> routes = new ArrayList<>(routes(level));
      boolean changed = false;
      for (Realm.Settlement s : all) {
         if (ONLY != null && !ONLY.contains(s.id())) {
            continue;
         }

         Realm.Settlement to = liege(level, s, all);
         if (to == null) {
            continue;
         }

         boolean have = routes.stream().anyMatch(r -> r.from().equals(s.id()) && r.to().equals(to.id()));
         if (!have) {
            routes.add(new Route(s.id(), to.id(), s.bell(), false, List.of(s.bell())));
            changed = true;
         }
      }

      if (changed) {
         save(level, routes);
      }
   }

   /** A leg of each unfinished route laid, where the land it crosses is loaded; how many legs were laid. */
   public static int lay(ServerLevel level) {
      List<Route> routes = new ArrayList<>(routes(level));
      int laid = 0;
      for (int i = 0; i < routes.size(); i++) {
         Route r = routes.get(i);
         if (r.done()) {
            continue;
         }

         Realm.Settlement to = Realm.byId(level, r.to());
         Realm.Settlement from = Realm.byId(level, r.from());
         if (to == null || from == null) {
            continue;
         }

         BlockPos start = r.at();
         BlockPos end = to.bell();
         double dx = end.getX() - start.getX();
         double dz = end.getZ() - start.getZ();
         double d = Math.sqrt(dx * dx + dz * dz);
         BlockPos leg = d <= LEG ? end : new BlockPos(start.getX() + (int)Math.round(dx / d * LEG), start.getY(), start.getZ() + (int)Math.round(dz / d * LEG));
         if (!loaded(level, start, leg, 26)) {
            continue;
         }

         List<BlockPos> way = Roads.find(level, start, leg, start, 0, p -> true);
         if (way.isEmpty()) {
            continue;
         }

         Roads.lay(level, way, style(from.realm()), p -> true);
         List<BlockPos> trail = new ArrayList<>(r.trail());
         for (int k = 4; k < way.size(); k += 4) {
            trail.add(way.get(k).immutable());
         }

         BlockPos at = way.getLast().immutable();
         trail.add(at);
         boolean done = at.distSqr(end) <= 36.0 || d <= LEG;
         routes.set(i, new Route(r.from(), r.to(), at, done, List.copyOf(trail)));
         laid++;
      }

      if (laid > 0) {
         save(level, routes);
      }

      return laid;
   }

   static boolean loaded(ServerLevel level, BlockPos a, BlockPos b, int margin) {
      int x0 = (Math.min(a.getX(), b.getX()) - margin) >> 4;
      int x1 = (Math.max(a.getX(), b.getX()) + margin) >> 4;
      int z0 = (Math.min(a.getZ(), b.getZ()) - margin) >> 4;
      int z1 = (Math.max(a.getZ(), b.getZ()) + margin) >> 4;
      for (int x = x0; x <= x1; x++) {
         for (int z = z0; z <= z1; z++) {
            if (!level.hasChunk(x, z)) {
               return false;
            }
         }
      }

      return true;
   }

   public static void tick(MinecraftServer server) {
      if (!on()) {
         return;
      }

      int t = server.getTickCount();
      ServerLevel level = server.overworld();
      if (t % 1200 == 600) {
         plan(level);
      }

      if (t % 100 == 50) {
         lay(level);
      }

      if (t % 20 == 10) {
         caravans(level);
      }
   }

   // ---- caravans

   /** Caravans set out on the roads near players, walk them, and come in at their ends. */
   static void caravans(ServerLevel level) {
      long now = level.getGameTime();
      List<Route> routes = routes(level);
      for (Route r : routes) {
         Caravan c = CARAVANS.get(r.from());
         if (c != null) {
            // (its own road only: another of the same settlement's is left be)
            if (c.to.equals(r.to())) {
               walk(level, r, c, now);
            }

            continue;
         }

         // (with the World Engine in charge of the world's events, it sets the caravans out: they only walk here)
         if (r.trail().size() < 6 || now < NEXT.getOrDefault(r.from(), 0L) || com.wildminds.world.WorldMinds.caravansInCharge()) {
            continue;
         }

         for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) {
               continue;
            }

            int near = nearest(r.trail(), p.blockPosition());
            if (near < 0 || r.trail().get(near).distSqr(p.blockPosition()) > 96.0 * 96.0) {
               continue;
            }

            setOutNear(level, r, p.blockPosition());
            break;
         }
      }
   }

   /**
    * A caravan set out on {@code r} near {@code p}: out of sight, some way along the road, walking toward their end or
    * away; null if it couldn't be (one is out already, or the road there isn't loaded).
    */
   public static @Nullable WanderingTrader setOutNear(ServerLevel level, Route r, BlockPos p) {
      if (CARAVANS.containsKey(r.from()) || r.trail().size() < 6) {
         return null;
      }

      int near = nearest(r.trail(), p);
      int start = Math.max(0, Math.min(r.trail().size() - 2, near + (level.getRandom().nextBoolean() ? 10 : -10)));
      int dir = start < near ? 1 : -1;
      if (start == near) {
         dir = 1;
      }

      WanderingTrader m = setOut(level, r, start, dir);
      NEXT.put(r.from(), level.getGameTime() + 6000L + level.getRandom().nextInt(6000));
      return m;
   }

   /** The finished road nearest {@code p} within {@code within} blocks with no caravan out on it, and the point of it nearest them; null if none. */
   public static @Nullable Near nearRoad(ServerLevel level, BlockPos p, double within) {
      Near best = null;
      double bd = within * within;
      for (Route r : routes(level)) {
         if (!r.done() || r.trail().size() < 6 || CARAVANS.containsKey(r.from())) {
            continue;
         }

         int i = nearest(r.trail(), p);
         if (i >= 0 && r.trail().get(i).distSqr(p) <= bd) {
            bd = r.trail().get(i).distSqr(p);
            best = new Near(r, r.trail().get(i));
         }
      }

      return best;
   }

   /** A road near someone, and the point of it nearest them. */
   public record Near(Route route, BlockPos at) {
   }

   /** Where on its trail {@code r} comes nearest {@code p} (the index of the waypoint). */
   public static int nearestOnTrail(Route r, BlockPos p) {
      return Math.max(0, nearest(r.trail(), p));
   }

   static int nearest(List<BlockPos> trail, BlockPos p) {
      int best = -1;
      double bd = Double.MAX_VALUE;
      for (int i = 0; i < trail.size(); i++) {
         double d = trail.get(i).distSqr(p);
         if (d < bd) {
            bd = d;
            best = i;
         }
      }

      return best;
   }

   /** A caravan set out at the trail's {@code start}-th point, walking {@code dir} along it; null if it couldn't be. */
   public static @Nullable WanderingTrader setOut(ServerLevel level, Route r, int start, int dir) {
      if (start < 0 || start >= r.trail().size()) {
         return null;
      }

      BlockPos at = r.trail().get(start);
      if (!level.isPositionEntityTicking(at)) {
         return null;
      }

      WanderingTrader m = EntityTypes.WANDERING_TRADER.create(level, EntitySpawnReason.EVENT);
      if (m == null) {
         return null;
      }

      Realm.Settlement from = Realm.byId(level, r.from());
      Realm.Settlement to = Realm.byId(level, r.to());
      Realm.Settlement bound = dir > 0 ? to : from;
      m.snapTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0.0F, 0.0F);
      m.setCustomName(Component.literal("Caravan for " + (bound == null ? "the road" : bound.name())));
      m.setDespawnDelay(48000);
      level.addFreshEntity(m);
      List<UUID> pack = new ArrayList<>();
      for (int i = 0; i < 2; i++) {
         Donkey l = EntityTypes.DONKEY.create(level, EntitySpawnReason.EVENT);
         if (l == null) {
            continue;
         }

         // (laden: a chest on its back)
         l.setChest(true);
         l.setTamed(true);

         l.snapTo(at.getX() + 0.5 - (i + 1), at.getY() + 1, at.getZ() + 0.5, 0.0F, 0.0F);
         level.addFreshEntity(l);
         l.setLeashedTo(m, true);
         pack.add(l.getUUID());
      }

      Caravan c = new Caravan(m.getUUID(), pack, r.to(), Math.max(0, Math.min(r.trail().size() - 1, start + dir)), dir);
      CARAVANS.put(r.from(), c);
      m.setWanderTarget(r.trail().get(c.next));
      return m;
   }

   static void walk(ServerLevel level, Route r, Caravan c, long now) {
      Entity e = level.getEntity(c.merchant);
      if (!(e instanceof WanderingTrader m) || !m.isAlive()) {
         // (out of the loaded world, or set upon on the road: forgotten in a while)
         if (c.lost < 0) {
            c.lost = now;
         } else if (now - c.lost > 400L) {
            disband(level, r, c);
         }

         return;
      }

      c.lost = -1;
      if (c.next < 0 || c.next >= r.trail().size()) {
         disband(level, r, c);
         return;
      }

      BlockPos target = r.trail().get(c.next);
      if (m.blockPosition().distSqr(target) <= 9.0) {
         int n = c.next + c.dir;
         if (n < 0 || n >= r.trail().size()) {
            comeIn(level, r, c, m);
            return;
         }

         c.next = n;
         target = r.trail().get(n);
      }

      m.setWanderTarget(target);
      m.getNavigation().moveTo(target.getX() + 0.5, target.getY() + 1, target.getZ() + 0.5, 0.6);
   }

   /** The caravan at its road's end: the settlement hears it come in, and it goes on its way (out of the world). */
   static void comeIn(ServerLevel level, Route r, Caravan c, WanderingTrader m) {
      Realm.Settlement at = Realm.byId(level, c.dir > 0 ? r.to() : r.from());
      Realm.Settlement from = Realm.byId(level, c.dir > 0 ? r.from() : r.to());
      if (at != null && from != null) {
         CAME.put(at.id(), from.name());
         Component news = Component.literal("A caravan from " + from.name() + " has come in to " + at.name() + ".").withStyle(ChatFormatting.GOLD);
         for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(m.blockPosition(), 64.0)) {
               p.sendSystemMessage(news);
            }
         }

         Villager v = level.getNearestEntity(Villager.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat(), null, m.getX(), m.getY(),
            m.getZ(), m.getBoundingBox().inflate(24.0));
         if (v != null) {
            Speech.force(v, Net.SHOUT, Component.literal(v.getRandom().nextBoolean() ? "The caravan's in from " + from.name() + "!"
               : "Goods from " + from.name() + "! Come and see!"), 80, 0);
         }
      }

      disband(level, r, c);
   }

   static void disband(ServerLevel level, Route r, Caravan c) {
      CARAVANS.remove(r.from());
      Entity m = level.getEntity(c.merchant);
      if (m != null) {
         m.discard();
      }

      for (UUID id : c.pack) {
         Entity l = level.getEntity(id);
         if (l != null) {
            l.discard();
         }
      }
   }

   /** Tests: every route of the world forgotten, and the caravans on them. */
   public static void forgetAll(ServerLevel level) {
      save(level, List.of());
      for (Caravan c : new ArrayList<>(CARAVANS.values())) {
         for (UUID id : c.pack) {
            Entity l = level.getEntity(id);
            if (l != null) {
               l.discard();
            }
         }

         Entity m = level.getEntity(c.merchant);
         if (m != null) {
            m.discard();
         }
      }

      CARAVANS.clear();
      NEXT.clear();
      CAME.clear();
   }

   /** Tests: the caravan on {@code from}'s route, if one is out. */
   public static @Nullable UUID caravan(UUID from) {
      Caravan c = CARAVANS.get(from);
      return c == null ? null : c.merchant;
   }
}
