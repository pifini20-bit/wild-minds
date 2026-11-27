package com.wildminds.job;

import com.wildminds.Config;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Gifts;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Villagers' real work. At work (and, for an order, any time of the day they are free), a villager with a trade stands
 * at its workstation and makes things: first what players have ordered from it, then, if a chest or barrel stands by
 * its workstation, things from what is in it (put back in it), then things to keep ready to sell. It holds what it is
 * making, works at it (the trade's sound, its sparks or smoke or splashes), and when it is done the thing is really
 * there: in the chest, in its stock, or handed over (thrown to whoever ordered it, when they come by; it calls out to
 * them, and comes to them, when they are near).
 */
public final class Workshop {
   /** How near its workstation it must be to work at it. */
   static final double AT = 2.2;
   /** How near a player must be to be handed what they ordered. */
   static final double HAND = 5.0;
   /** Villagers with orders done, waiting to hand them over. */
   private static final Map<Villager, Long> READY = new WeakHashMap<>();
   /** What a villager was given to hold while working (cleared when it stops, if it still holds it). */
   private static final Map<Villager, ItemStack> HELD = new WeakHashMap<>();
   /** When each villager last worked at its workstation (game time). */
   private static final Map<Villager, Long> AT_BENCH = new WeakHashMap<>();

   private Workshop() {
   }

   public static boolean on() {
      return Config.get.jobs.crafting;
   }

   /** Its workstation, if it has one in this world. */
   static @Nullable BlockPos site(ServerLevel level, Villager v) {
      GlobalPos at = v.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
      return at != null && at.dimension() == level.dimension() ? at.pos() : null;
   }

   static boolean working(Villager v) {
      return v.getBrain().isActive(Activity.WORK);
   }

   // ---- what to make

   /**
    * Decides what {@code v} does next, if it is not about something already; true if it has something to do. First the
    * orders it has what it needs for (any time); a miner or lumberjack then takes what it carries to whoever is short of
    * it, and gets more of what the village is short of (at work, or any time an order waits on it); then, at work, things
    * from the chest by its workstation, and things to sell.
    */
   static boolean choose(ServerLevel level, Villager v, BlockPos site) {
      Products.Trade trade = Products.of(v);
      Work w = Work.of(v);
      long now = level.getGameTime();
      w.waiting = null;
      if (trade == null) {
         if (w.making != null) {
            w.making = null;
            w.progress = 0;
            w.save();
         }

         return false;
      }

      // a delivery or a tree under way: kept on with
      if (w.task == Work.Task.DELIVER && w.deliverTo != null && w.deliverTo.isAlive() && now - w.since < 600L) {
         return true;
      }

      if (w.task == Work.Task.FELL && w.tree != null && (w.chop > 0 || Lumber.standing(level, w.tree)) && now - w.since < 1200L) {
         return true;
      }

      if ((w.task == Work.Task.SHEAR && w.sheep != null) || (w.task == Work.Task.MINE && w.vein != null)) {
         return true;
      }

      w.task = Work.Task.CRAFT;
      w.deliverTo = null;
      w.tree = null;
      boolean[] own = new boolean[1];
      // orders it can get on with
      for (Work.Order o : w.orders) {
         Products.Product p = o.ready() ? null : Products.product(trade, o.product());
         if (p == null) {
            continue;
         }

         Supplies.Wait wait = Supplies.check(level, v, p, own);
         if (wait == null) {
            if (w.source != Work.Source.ORDER || !o.product().equals(w.making)) {
               // (what it was making for itself becomes the order, if it is the same thing)
               if (!o.product().equals(w.making)) {
                  w.progress = 0;
               }

               w.making = o.product();
               w.source = Work.Source.ORDER;
               w.save();
            }

            w.own = own[0];
            return true;
         }

         if (w.waiting == null) {
            w.waiting = wait;
         }
      }

      if (w.source == Work.Source.ORDER) {
         w.making = null;
         w.progress = 0;
      }

      boolean supplier = Supplies.supplier(v);
      if (supplier) {
         // (a farmer's harvest, in its stores, is what it carries)
         Supplies.gather(v);
         // what it carries, to whoever is short of it
         Villager to = Supplies.customer(level, v);
         if (to != null) {
            w.task = Work.Task.DELIVER;
            w.deliverTo = to;
            w.since = now;
            return true;
         }
      }

      if (w.making != null) {
         if (w.source == Work.Source.HAUL) {
            if (Supplies.Supply.of(w.making.substring(w.making.indexOf(':') + 1)) != null) {
               return true;
            }
         } else {
            Products.Product p = Products.product(trade, w.making);
            if (p != null) {
               if (w.source == Work.Source.CHEST) {
                  Container chest = chest(level, site);
                  if (chest != null && has(chest, p.needs())) {
                     return true;
                  }

                  // (its materials gone from the chest: it finishes this one from its own, to sell)
                  w.source = Work.Source.STOCK;
               }

               if (Supplies.check(level, v, p, own) == null) {
                  w.own = own[0];
                  return true;
               }
            }
         }

         w.making = null;
         w.progress = 0;
      }

      boolean work = working(v);
      if (supplier && (work || Supplies.urgent(level, v))) {
         // what its village is short of: got
         Supplies.Supply s = Supplies.next(level, v);
         if (s != null) {
            Lumber.Tree t = s == Supplies.Supply.WOOD && Lumber.on() ? tree(level, site, w) : null;
            if (t != null) {
               w.task = Work.Task.FELL;
               w.tree = t;
               w.chop = 0;
               w.since = now;
               w.treeFound = null;
               return true;
            }

            if (s == Supplies.Supply.WOOL) {
               // the sheep about its loom, shorn
               net.minecraft.world.entity.animal.sheep.Sheep sheep = Trips.sheep(level, site);
               if (sheep != null) {
                  w.task = Work.Task.SHEAR;
                  w.sheep = sheep;
                  w.since = now;
                  return true;
               }
            }

            if (s.ore()) {
               // ore lying open near the village, dug out
               Trips.Vein vein = vein(level, site, s, w);
               if (vein != null) {
                  w.task = Work.Task.MINE;
                  w.vein = vein;
                  w.oreAt = 0;
                  w.chop = 0;
                  w.since = now;
                  w.veinLooked = Long.MIN_VALUE;
                  return true;
               }
            }

            w.making = "haul:" + s.key();
            w.source = Work.Source.HAUL;
            w.progress = 0;
            w.save();
            return true;
         }
      }

      if (!work) {
         return false;
      }

      int skill = v.getVillagerData().level();
      RandomSource r = v.getRandom();
      if (Config.get.jobs.useChests) {
         Container chest = chest(level, site);
         if (chest != null) {
            List<Products.Product> can = new ArrayList<>();
            for (Products.Product p : trade.products()) {
               if (p.level() <= skill && !p.needs().isEmpty() && has(chest, p.needs()) && room(chest, p.make().get())) {
                  can.add(p);
               }
            }

            if (!can.isEmpty()) {
               begin(w, can.get(r.nextInt(can.size())), Work.Source.CHEST);
               w.own = false;
               return true;
            }
         }
      }

      if (w.stocked() < Config.get.jobs.stock) {
         List<Products.Product> can = new ArrayList<>();
         for (Products.Product p : trade.products()) {
            if (p.level() <= skill && w.stock.getOrDefault(p.key(), 0) < 2 && Supplies.check(level, v, p, own) == null) {
               can.add(p);
            }
         }

         if (!can.isEmpty()) {
            Products.Product p = can.get(r.nextInt(can.size()));
            Supplies.check(level, v, p, own);
            begin(w, p, Work.Source.STOCK);
            w.own = own[0];
            return true;
         }
      }

      return false;
   }

   /** A vein of {@code s} for a miner at {@code site} to dig (looked for now and then, not every time). */
   static Trips.@Nullable Vein vein(ServerLevel level, BlockPos site, Supplies.Supply s, Work w) {
      long now = level.getGameTime();
      if (w.veinLooked != Long.MIN_VALUE && now - w.veinLooked < 400L) {
         return null;
      }

      w.veinLooked = now;
      return Trips.find(level, site, s, w.given);
   }

   /** A tree for a lumberjack at {@code site} to fell (looked for now and then, not every time). */
   static Lumber.@Nullable Tree tree(ServerLevel level, BlockPos site, Work w) {
      long now = level.getGameTime();
      if (w.treeFound != null && !Lumber.standing(level, w.treeFound)) {
         w.treeFound = null;
         w.treeLooked = Long.MIN_VALUE;
      }

      if (w.treeFound == null && (w.treeLooked == Long.MIN_VALUE || now - w.treeLooked > 200L)) {
         w.treeLooked = now;
         w.treeFound = Lumber.find(level, site);
      }

      return w.treeFound;
   }

   private static void begin(Work w, Products.Product p, Work.Source source) {
      w.making = p.key();
      w.source = source;
      w.progress = 0;
      w.save();
   }

   /** How long (ticks of work) {@code v} takes to make {@code p}: the more skilled, the quicker. */
   public static int ticks(Villager v, Products.Product p) {
      Work w = Work.of(v);
      // (fetching its own iron or wood, as no one brings it here, takes half as long again)
      return ticks(v, p.ticks()) * (w.own && p.key().equals(w.making) ? 3 : 2) / 2;
   }

   static int ticks(Villager v, int base) {
      int skill = Math.max(1, v.getVillagerData().level());
      double speed = Math.max(0.05, Config.get.jobs.speed);
      return Math.max(20, (int)Math.ceil(base * (1.0 - 0.08 * (skill - 1)) / speed));
   }

   // ---- working

   /** {@code v} works a tick at its workstation, {@code site}: on with what it is making; done, it is there. */
   static void work(ServerLevel level, Villager v, BlockPos site) {
      Products.Trade trade = Products.of(v);
      Work w = Work.of(v);
      if (trade != null && w.source == Work.Source.HAUL && w.making != null) {
         haul(level, v, site, trade, w);
         return;
      }

      Products.Product p = trade == null || w.making == null ? null : Products.product(trade, w.making);
      if (p == null) {
         return;
      }

      hold(v, p.make().get());
      AT_BENCH.put(v, level.getGameTime());
      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(site));
      w.progress++;
      RandomSource r = v.getRandom();
      if (w.progress % 16 == 0) {
         v.swing(InteractionHand.MAIN_HAND);
         level.playSound(null, site, trade.sound(), SoundSource.NEUTRAL, 0.5F, 0.9F + r.nextFloat() * 0.2F);
         level.sendParticles(trade.particle(), site.getX() + 0.5, site.getY() + 1.05, site.getZ() + 0.5, 4, 0.2, 0.05, 0.2, 0.01);
      }

      if (w.progress % 100 == 0) {
         w.save();
      }

      if (w.progress >= ticks(v, p)) {
         finish(level, v, site, trade, p, w);
      }
   }

   /** Done: the thing is made, and goes where it should. */
   static void finish(ServerLevel level, Villager v, BlockPos site, Products.Trade trade, Products.Product p, Work w) {
      ItemStack made = p.make().get();
      String said = null;
      RandomSource r = v.getRandom();
      switch (w.source) {
         case CHEST -> {
            Container chest = chest(level, site);
            if (chest != null && has(chest, p.needs())) {
               take(chest, p.needs());
               ItemStack left = put(chest, made);
               if (!left.isEmpty()) {
                  drop(level, site, left);
               }

               if (r.nextInt(3) == 0) {
                  said = ChatLines.pick(r, "Another " + p.name() + " done.", "That's " + p.some() + " in the chest.", "There. Good as any.");
               }
            } else {
               // (its materials taken meanwhile: kept to sell, made from its own)
               w.stock.merge(p.key(), 1, Integer::sum);
            }
         }
         case STOCK -> {
            Supplies.used(v, p);
            w.stock.merge(p.key(), 1, Integer::sum);
            if (r.nextInt(4) == 0) {
               said = ChatLines.pick(r, "Another " + p.name() + " done.", "Fine work, if I say so myself.", "One more for the shelf.");
            }
         }
         case HAUL -> {
         }
         case ORDER -> {
            Supplies.used(v, p);
            for (int i = 0; i < w.orders.size(); i++) {
               Work.Order o = w.orders.get(i);
               if (!o.ready() && o.product().equals(p.key())) {
                  Work.Order now = o.made();
                  w.orders.set(i, now);
                  if (now.ready()) {
                     READY.put(v, level.getGameTime());
                     announce(level, v, now, p);
                  }

                  break;
               }
            }
         }
      }

      level.playSound(null, site, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.6F, v.getVoicePitch());
      level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + v.getBbHeight() + 0.2, v.getZ(), 3, 0.3, 0.2,
         0.3, 0.0);
      w.making = null;
      w.progress = 0;
      w.save();
      letGo(v);
      if (said != null) {
         Speech.say(v, Net.SPEECH, Component.literal(said), 70);
      }
   }

   /** A miner or lumberjack at its workstation, getting a haul of what its village is short of. */
   static void haul(ServerLevel level, Villager v, BlockPos site, Products.Trade trade, Work w) {
      Supplies.Supply s = Supplies.Supply.of(w.making.substring(w.making.indexOf(':') + 1));
      if (s == null) {
         w.making = null;
         return;
      }

      hold(v, new ItemStack(s.raw));
      AT_BENCH.put(v, level.getGameTime());
      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(site));
      w.progress++;
      RandomSource r = v.getRandom();
      if (w.progress % 16 == 0) {
         v.swing(InteractionHand.MAIN_HAND);
         level.playSound(null, site, trade.sound(), SoundSource.NEUTRAL, 0.5F, 0.9F + r.nextFloat() * 0.2F);
         level.sendParticles(trade.particle(), site.getX() + 0.5, site.getY() + 1.05, site.getZ() + 0.5, 4, 0.2, 0.05, 0.2, 0.01);
      }

      if (w.progress >= ticks(v, s.ticks)) {
         w.carry.merge(s.key(), s.haul, Integer::sum);
         w.making = null;
         w.progress = 0;
         w.save();
         letGo(v);
         level.playSound(null, site, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.6F, v.getVoicePitch());
         if (r.nextInt(3) == 0) {
            Speech.say(v, Net.SPEECH, Component.literal(ChatLines.pick(r, "A good haul of " + s.said + ".", "That's " + s.said + " for the village.",
               "There's the " + s.said + ". Now to hand it round.")), 70);
         }
      }
   }

   /** A miner or lumberjack takes what it carries to {@code w.deliverTo}: walks over, and hands it to them. */
   static void deliver(ServerLevel level, Villager v, Work w) {
      Villager to = w.deliverTo;
      if (to == null || !to.isAlive() || to.level() != level) {
         w.task = Work.Task.CRAFT;
         w.deliverTo = null;
         return;
      }

      for (String k : w.carry.keySet()) {
         Supplies.Supply s = Supplies.Supply.of(k);
         if (s != null) {
            hold(v, new ItemStack(s.item));
            break;
         }
      }

      if (v.distanceTo(to) > 2.5) {
         if (level.getGameTime() % 20L == 0L || !v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(to, false), 0.55F, 1));
         }

         return;
      }

      v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      Supplies.handOver(level, v, to);
      letGo(v);
      w.task = Work.Task.CRAFT;
      w.deliverTo = null;
   }

   /** Ticks a lumberjack chops at a trunk before the tree comes down. */
   static final int CHOP = 80;

   /** A lumberjack fells {@code w.tree}: goes to it, chops at its trunk, and it comes down, a log at a time; it plants a sapling. */
   static void fell(ServerLevel level, Villager v, Work w) {
      Lumber.Tree t = w.tree;
      if (t == null) {
         w.task = Work.Task.CRAFT;
         return;
      }

      hold(v, new ItemStack(net.minecraft.world.item.Items.IRON_AXE));
      if (w.chop < CHOP) {
         if (!Lumber.standing(level, t)) {
            level.destroyBlockProgress(v.getId(), t.base(), -1);
            w.task = Work.Task.CRAFT;
            w.tree = null;
            letGo(v);
            return;
         }

         double dx = t.base().getX() + 0.5 - v.getX();
         double dz = t.base().getZ() + 0.5 - v.getZ();
         if (dx * dx + dz * dz > 2.4 * 2.4 || Math.abs(t.base().getY() - v.getY()) > 2.0) {
            if (level.getGameTime() % 20L == 0L || !v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
               v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(t.base(), 0.55F, 1));
            }

            return;
         }

         v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
         v.getNavigation().stop();
         v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(t.base().above()));
         w.chop++;
         if (w.chop % 10 == 0) {
            v.swing(InteractionHand.MAIN_HAND);
            level.playSound(null, t.base(), SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.9F, 0.8F + v.getRandom().nextFloat() * 0.3F);
            level.destroyBlockProgress(v.getId(), t.base(), Math.min(9, w.chop * 10 / CHOP));
         }

         if (w.chop == CHOP) {
            level.destroyBlockProgress(v.getId(), t.base(), -1);
            Speech.force(v, Net.SHOUT, Component.literal(ChatLines.pick(v.getRandom(), "Timber!", "Timberrr!", "Stand clear!")), 50, 0);
         }

         return;
      }

      // it comes down, lowest log first
      int i = w.chop - CHOP;
      w.chop++;
      if (i % 2 != 0) {
         return;
      }

      int at = i / 2;
      if (at < t.logs().size()) {
         if (Lumber.fell(level, t.logs().get(at), t.log())) {
            w.carry.merge(Supplies.Supply.WOOD.key(), 4, (a, b) -> Math.min(128, a + b));
         }

         return;
      }

      Lumber.replant(level, t);
      w.save();
      w.task = Work.Task.CRAFT;
      w.tree = null;
      letGo(v);
   }

   /**
    * Whether {@code v} is at work at its workstation just now: it shows what it is making, not its wares (the game's
    * own showing of its trades to a player near waits until it has finished).
    */
   public static boolean atBench(Villager v) {
      Long t = AT_BENCH.get(v);
      return t != null && v.level().getGameTime() - t <= 2L;
   }

   /** It holds {@code sample} (unless it holds a gift). */
   static void hold(Villager v, ItemStack sample) {
      if (!Gifts.holding(v).isEmpty()) {
         return;
      }

      ItemStack held = HELD.get(v);
      ItemStack hand = v.getMainHandItem();
      if (held != null && hand == held && held.is(sample.getItem())) {
         return;
      }

      if (hand.isEmpty() || held != null) {
         ItemStack show = sample.copyWithCount(1);
         v.setItemSlot(EquipmentSlot.MAINHAND, show);
         HELD.put(v, show);
      }
   }

   /** It puts down what it was holding while working. */
   static void letGo(Villager v) {
      ItemStack held = HELD.remove(v);
      if (held != null && v.getMainHandItem() == held) {
         v.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
      }
   }

   // ---- the chest by the workstation

   /** A chest or barrel next to {@code site} (beside, above or below it, or on its corners), or null. */
   public static @Nullable Container chest(ServerLevel level, BlockPos site) {
      if (!Config.get.jobs.useChests) {
         return null;
      }

      for (BlockPos at : BlockPos.betweenClosed(site.offset(-1, -1, -1), site.offset(1, 1, 1))) {
         if (at.equals(site)) {
            continue;
         }

         BlockEntity be = level.getBlockEntity(at);
         if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) {
            return (Container)be;
         }
      }

      return null;
   }

   static boolean has(Container c, List<Products.Need> needs) {
      for (Products.Need n : needs) {
         if (ContainerHelper.clearOrCountMatchingItems(c, n::test, 0, true) < n.count()) {
            return false;
         }
      }

      return true;
   }

   static void take(Container c, List<Products.Need> needs) {
      for (Products.Need n : needs) {
         ContainerHelper.clearOrCountMatchingItems(c, n::test, n.count(), false);
      }

      c.setChanged();
   }

   /** Room in {@code c} for all of {@code s}. */
   static boolean room(Container c, ItemStack s) {
      int room = 0;
      for (int i = 0; i < c.getContainerSize(); i++) {
         ItemStack in = c.getItem(i);
         if (in.isEmpty()) {
            room += s.getMaxStackSize();
         } else if (ItemStack.isSameItemSameComponents(in, s)) {
            room += in.getMaxStackSize() - in.getCount();
         }

         if (room >= s.getCount()) {
            return true;
         }
      }

      return false;
   }

   /** Puts {@code s} in {@code c}; what did not fit is returned. */
   static ItemStack put(Container c, ItemStack s) {
      ItemStack left = s.copy();
      for (int i = 0; i < c.getContainerSize() && !left.isEmpty(); i++) {
         ItemStack in = c.getItem(i);
         if (!in.isEmpty() && ItemStack.isSameItemSameComponents(in, left) && in.getCount() < in.getMaxStackSize()) {
            int move = Math.min(left.getCount(), in.getMaxStackSize() - in.getCount());
            in.grow(move);
            left.shrink(move);
         }
      }

      for (int i = 0; i < c.getContainerSize() && !left.isEmpty(); i++) {
         if (c.getItem(i).isEmpty()) {
            int move = Math.min(left.getCount(), left.getMaxStackSize());
            c.setItem(i, left.split(move));
         }
      }

      c.setChanged();
      return left;
   }

   static void drop(ServerLevel level, BlockPos site, ItemStack s) {
      ItemEntity item = new ItemEntity(level, site.getX() + 0.5, site.getY() + 1.1, site.getZ() + 0.5, s);
      item.setDefaultPickUpDelay();
      level.addFreshEntity(item);
   }

   // ---- orders done: handed over

   /** An order is done: whoever placed it is told (if they are about). */
   static void announce(ServerLevel level, Villager v, Work.Order o, Products.Product p) {
      ServerPlayer player = level.getServer().getPlayerList().getPlayer(o.player());
      String line = ChatLines.pick(v.getRandom(), "Your " + ordered(p, o.times()) + " " + (o.times() * p.each() == 1 ? "is" : "are") + " ready, " + o.name() + "!",
         o.name() + "! Your order's done. Come and get it!", "Finished! " + cap(p.some(o.times())) + ", just as you asked, " + o.name() + ".");
      ChatLines.say(v, line);
      // (and to them in chat, if they are further off than its voice carries)
      if (player != null && player.level() == level && player.distanceTo(v) >= 16.0 && player.distanceTo(v) < 96.0) {
         tell(v, player, line);
      }
   }

   /** A villager comes into the world: if it has orders done (from before the world was saved), it hands them over. */
   public static void loaded(Villager v) {
      if (v.hasAttached(Work.WORK)) {
         for (Work.Order o : Work.of(v).orders) {
            if (o.ready()) {
               READY.put(v, v.level().getGameTime());
               break;
            }
         }
      }
   }

   /** Once a second or so: those with orders done hand them over to whoever placed them, when they are near (and go to them). */
   public static void tick(MinecraftServer server) {
      Supplies.tick();
      if (server.getTickCount() % 10 != 0 || READY.isEmpty()) {
         return;
      }

      for (Iterator<Map.Entry<Villager, Long>> it = READY.entrySet().iterator(); it.hasNext(); ) {
         Villager v = it.next().getKey();
         if (!v.isAlive() || !(v.level() instanceof ServerLevel level)) {
            it.remove();
            continue;
         }

         Work w = Work.of(v);
         boolean waiting = false;
         for (Iterator<Work.Order> orders = w.orders.iterator(); orders.hasNext(); ) {
            Work.Order o = orders.next();
            if (!o.ready()) {
               continue;
            }

            waiting = true;
            ServerPlayer p = server.getPlayerList().getPlayer(o.player());
            if (p == null || p.level() != level || p.isSpectator() || v.isSleeping()) {
               continue;
            }

            double d = p.distanceTo(v);
            if (d < HAND && v.hasLineOfSight(p)) {
               Products.Product product = Products.product(Products.of(v), o.product());
               if (product != null) {
                  give(v, p, product, o.times());
                  ChatLines.say(v, ChatLines.pick(v.getRandom(), "Here you are, " + o.name() + ": " + product.some(o.times()) + ". Made it myself!",
                     "There you go! " + cap(product.some(o.times())) + ". Enjoy!", "All yours, " + o.name() + ". Thanks for the work!"));
               }

               orders.remove();
               w.save();
            } else if (d < 14.0 && !v.getBrain().isActive(Activity.PANIC)) {
               // it comes to them with it
               v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(p, false), 0.55F, 2));
               v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(p, true));
            }
         }

         if (!waiting) {
            it.remove();
         }
      }
   }

   /** Whether {@code v} has something made to hand over to someone near (it sees to that before more work). */
   static boolean delivering(Villager v) {
      if (!READY.containsKey(v) || !(v.level() instanceof ServerLevel level)) {
         return false;
      }

      for (Work.Order o : Work.of(v).orders) {
         ServerPlayer p = o.ready() ? level.getServer().getPlayerList().getPlayer(o.player()) : null;
         if (p != null && p.level() == level && p.distanceTo(v) < 14.0) {
            return true;
         }
      }

      return false;
   }

   /** {@code v} hands {@code times} makings of {@code p} to {@code to}: thrown to them, theirs alone to pick up. */
   public static void give(Villager v, ServerPlayer to, Products.Product p, int times) {
      ServerLevel level = (ServerLevel)v.level();
      Vec3 from = v.getEyePosition().add(0.0, -0.3, 0.0);
      Vec3 at = to.position().add(0.0, 0.6, 0.0);
      for (int i = 0; i < times; i++) {
         ItemStack s = p.make().get();
         Vec3 throwV = at.subtract(from).scale(0.1).add(0.0, 0.15, 0.0);
         ItemEntity item = new ItemEntity(level, from.x, from.y, from.z, s, throwV.x, throwV.y, throwV.z);
         item.setThrower(v);
         item.setTarget(to.getUUID());
         item.setPickUpDelay(8);
         level.addFreshEntity(item);
      }

      v.swing(InteractionHand.MAIN_HAND);
      level.playSound(null, v.getX(), v.getY(), v.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.5F, 1.2F);
      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(to, true));
   }

   /** A line said by {@code v} straight to {@code p}, wherever they are near (and over its head). */
   static void tell(Villager v, ServerPlayer p, String text) {
      if (!Config.get.villagers.chatLines) {
         return;
      }

      p.sendSystemMessage(Component.literal(Names.of(v)).withStyle(ChatFormatting.GOLD)
         .append(Component.literal(" (").withStyle(ChatFormatting.DARK_GRAY)).append(job(v).copy().withStyle(ChatFormatting.GRAY))
         .append(Component.literal("): ").withStyle(ChatFormatting.DARK_GRAY)).append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
   }

   /** {@code v}'s trade, as the game names it. */
   public static Component job(Villager v) {
      if (v.isBaby()) {
         return Component.literal("Child");
      }

      var profession = v.getVillagerData().profession();
      return profession.unwrapKey().filter(k -> !k.identifier().getPath().equals("none")).isPresent() ? profession.value().name()
         : Component.translatable("entity.minecraft.villager");
   }

   static String ordered(Products.Product p, int times) {
      int n = p.each() * times;
      return n == 1 ? p.name() : p.plural();
   }

   static String cap(String s) {
      return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
   }

   // ---- telling about it

   /** What {@code v} is doing at work, for its status ("Forging an iron sword for Steve (45%)"); null if not crafting. */
   public static @Nullable String doing(Villager v) {
      Products.Trade trade = Products.of(v);
      Work w = Work.of(v);
      if (w.task == Work.Task.DELIVER && w.deliverTo != null) {
         List<String> what = new ArrayList<>();
         for (String k : w.carry.keySet()) {
            Supplies.Supply s = Supplies.Supply.of(k);
            if (s != null && Supplies.short_(w.deliverTo, s) > 0) {
               what.add(s.said);
            }
         }

         return "Taking " + (what.isEmpty() ? "supplies" : Orders.join(what)) + " to " + Names.of(w.deliverTo);
      }

      if (w.task == Work.Task.FELL && w.tree != null) {
         return w.chop < CHOP ? "Felling a tree" : "Timber!";
      }

      if (w.task == Work.Task.SHEAR && w.sheep != null) {
         return "Shearing a sheep";
      }

      if (w.task == Work.Task.MINE && w.vein != null) {
         return "Mining " + w.vein.supply().said;
      }

      if (trade != null && w.source == Work.Source.HAUL && w.making != null) {
         Supplies.Supply s = Supplies.Supply.of(w.making.substring(w.making.indexOf(':') + 1));
         if (s != null) {
            int percent = Math.min(99, w.progress * 100 / Math.max(1, ticks(v, s.ticks)));
            return s.getting() + " (" + percent + "%)";
         }
      }

      Products.Product p = trade == null || w.making == null ? null : Products.product(trade, w.making);
      if (p == null) {
         return null;
      }

      int percent = Math.min(99, w.progress * 100 / Math.max(1, ticks(v, p)));
      String what = trade.verb() + (trade.verb().contains(" ") ? ": " : " ") + Products.article(p.name()) + " " + p.name();
      if (w.source == Work.Source.ORDER) {
         Work.Order o = w.open();
         if (o != null) {
            what += " for " + o.name();
         }
      }

      return what + " (" + percent + "%)";
   }

   /** What {@code v} is waiting for to get on with its orders ("Waiting for iron from Hester"); null if nothing. */
   public static @Nullable String waiting(Villager v) {
      Supplies.Wait wait = Work.of(v).waiting;
      if (wait == null || !wait.from().isAlive()) {
         return null;
      }

      return "Waiting for " + wait.supply().said + (wait.from() == v ? "" : " from " + Names.of(wait.from()));
   }

   /** What {@code v} makes, has and is working on, for its persona (the language model's notes). */
   public static String persona(Villager v) {
      Products.Trade trade = Products.of(v);
      if (trade == null) {
         return "";
      }

      int skill = v.getVillagerData().level();
      StringBuilder s = new StringBuilder("At your workstation you make: ");
      List<String> can = new ArrayList<>();
      List<String> later = new ArrayList<>();
      for (Products.Product p : trade.products()) {
         (p.level() <= skill ? can : later).add(p.plural() + " (" + p.price() + " emerald" + (p.price() == 1 ? "" : "s") + ")");
      }

      s.append(String.join(", ", can)).append(".");
      if (!later.isEmpty()) {
         s.append(" Not skilled enough yet for: ").append(String.join(", ", later)).append(".");
      }

      Work w = Work.of(v);
      if (w.stocked() > 0) {
         List<String> have = new ArrayList<>();
         for (Map.Entry<String, Integer> e : w.stock.entrySet()) {
            Products.Product p = Products.product(trade, e.getKey());
            if (p != null && e.getValue() > 0) {
               have.add(p.some(e.getValue()));
            }
         }

         s.append(" Ready to sell now: ").append(String.join(", ", have)).append(".");
      }

      if (!w.orders.isEmpty()) {
         List<String> doing = new ArrayList<>();
         for (Work.Order o : w.orders) {
            Products.Product p = Products.product(trade, o.product());
            if (p != null) {
               doing.add(o.name() + "'s " + ordered(p, o.times()) + (o.ready() ? " (done, waiting to hand over)" : " (" + o.done() + " of " + o.times() + " made)"));
            }
         }

         s.append(" Orders: ").append(String.join("; ", doing)).append(".");
      }

      List<String> mats = new ArrayList<>();
      for (Map.Entry<String, Integer> e : w.supplies.entrySet()) {
         Supplies.Supply sup = Supplies.Supply.of(e.getKey());
         if (sup != null && e.getValue() > 0) {
            mats.add(e.getValue() + " " + sup.said);
         }
      }

      if (!mats.isEmpty()) {
         s.append(" Materials you have: ").append(String.join(", ", mats)).append(".");
      }

      if (!w.carry.isEmpty()) {
         List<String> carried = new ArrayList<>();
         w.carry.forEach((k, n) -> carried.add(n + " " + (Supplies.Supply.of(k) == null ? k : Supplies.Supply.of(k).said)));
         s.append(" You are carrying for the village: ").append(String.join(", ", carried)).append(".");
      }

      if (w.waiting != null) {
         s.append(" You are waiting for ").append(w.waiting.supply().said).append(" from ").append(Names.of(w.waiting.from())).append(".");
      }

      s.append(" Players order things by asking you to make them; you tell them the price and they say yes.\n");
      return s.toString();
   }

   /** Its ways of saying things (here so the workshop does not reach into the villager's conversation for them). */
   static final class ChatLines {
      private ChatLines() {
      }

      static String pick(RandomSource r, String... lines) {
         return lines[r.nextInt(lines.length)];
      }

      static void say(Villager v, String text) {
         com.wildminds.villager.ChatTalk.speak(v, text);
      }
   }
}
