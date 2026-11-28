package com.wildminds.worldengine;

import com.wildminds.liveengine.Seeds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * A world's mind (the Live Engine's FaunaMind, for a world): each second its knowledge fades (hardship eases), its
 * pressures build (Reservoirs) and it thinks: its drives bid and the arbiter (Arbiter) gives it to the strongest, and
 * the event Wild Minds has for that drive begins (spending the drive's store), ending the quiet before; that event
 * then ticks every tick, until it has run its course. Every five seconds it looks about (Knowledge): at the players in
 * it, and, through its lookout (Wild Minds'), at where they are and the places near them. Its temper (Temper) is drawn
 * from the world's seed, so it is the same world every time it loads. It remembers what has happened (its history),
 * and those it is about are known to have had something happen to them.
 */
public final class WorldMind {
   /** How often it thinks (ticks). */
   public static final int THINK_EVERY = 20;
   static final int HISTORY = 16;
   private final ServerLevel level;
   private final Temper temper;
   private final Knowledge knowledge = new Knowledge();
   private final Reservoirs reservoirs = new Reservoirs();
   private final Arbiter arbiter;
   private final Map<String, Behavior> behaviors;
   private final DoubleSupplier rate;
   private final Deque<Happening> history = new ArrayDeque<>();
   private long age;
   private @Nullable Drive running;
   private @Nullable Behavior behavior;
   private Lookout lookout = (mind, p, r) -> {
   };
   private Senses senses = new Senses() {
   };
   /** Which drives may bid at all (the settings may turn some off). */
   public Predicate<String> permits = d -> true;
   /** What its lookout saw of the world as a whole, at its last look: the weather is its to change, night, a peaceful world. */
   public boolean weatherFree = true;
   public boolean night;
   public boolean peaceful;
   /** Whether a road lies near anyone (trade builds). */
   public boolean roadNear;

   /** Something that happened: what, about whom (their name; "" for no one), where, when, how it was told, and its name ("" if none). */
   public record Happening(String what, String who, BlockPos at, long when, String said, String name) {
   }

   /**
    * What Wild Minds sees for it: told each time it looks at {@code p}, it says where they are and what is near them
    * ({@link Representation#where}, {@link Representation#site}), and the state of the world ({@link #weatherFree}...).
    */
   public interface Lookout {
      void look(WorldMind mind, ServerPlayer p, Representation r);
   }

   /** What Wild Minds does on its changes: told when what holds it changes, and when something has happened. */
   public interface Senses {
      default void changed(WorldMind mind, String from, String to) {
      }

      default void happened(WorldMind mind, Happening h) {
      }
   }

   public WorldMind(ServerLevel level, float[] temper, List<Drive> drives, Map<String, ? extends Behavior> behaviors, DoubleSupplier rate) {
      this.level = level;
      this.temper = Temper.of(level.getSeed(), temper);
      this.arbiter = new Arbiter(drives);
      this.behaviors = Map.copyOf(behaviors);
      this.rate = rate;
   }

   public WorldMind lookout(Lookout lookout) {
      this.lookout = lookout;
      return this;
   }

   Lookout lookout() {
      return this.lookout;
   }

   public WorldMind senses(Senses senses) {
      this.senses = senses;
      return this;
   }

   public void tick() {
      this.age++;
      if (this.age % Knowledge.SENSE_EVERY == 1) {
         this.knowledge.sense(this);
      }

      if (this.age % THINK_EVERY == 1) {
         float seconds = THINK_EVERY / 20.0F;
         this.knowledge.decay(seconds);
         boolean quiet = this.running == null || this.running.yields();
         this.reservoirs.tick(new Reservoirs.Inputs(!this.knowledge.present().isEmpty(), this.level.isRaining(), quiet, this.roadNear,
            this.knowledge.hardship()), this.rate(), this.temper, seconds);
         this.think();
      }

      if (this.behavior != null && this.running != null) {
         this.behavior.tick(this, this.running);
      }
   }

   /** How fast its pressures build: the settings' rate, by its restlessness. */
   public float rate() {
      return (float)Math.max(0.0, this.rate.getAsDouble()) * (0.6F + 0.8F * this.trait(Trait.RESTLESSNESS));
   }

   private void think() {
      this.arbiter.score(this);
      boolean over = this.running != null && this.behavior != null && this.behavior.over(this, this.running);
      Drive next = this.arbiter.pick(this, over || this.running != null && this.behavior == null && !this.running.yields());
      if (next != this.running) {
         this.begin(next);
      }
   }

   /** What holds it ends, and {@code next} begins (its store spent, and its subject marked); if it cannot, it lets go. */
   private void begin(@Nullable Drive next) {
      if (this.behavior != null && this.running != null) {
         this.behavior.stop(this, this.running);
      }

      String from = this.running == null ? "" : this.running.id();
      this.running = next;
      this.behavior = next == null ? null : this.behaviors.get(next.id());
      if (next != null && !next.yields()) {
         if (this.behavior == null || !this.behavior.start(this, next)) {
            this.arbiter.balked(this);
            this.running = null;
            this.behavior = null;
         } else {
            if (next.store() != null) {
               this.reservoirs.spend(next.store(), next.spends());
            }

            this.reservoirs.spend(Reservoirs.STILLNESS, 0.5F);
         }
      }

      String to = this.running == null ? "" : this.running.id();
      if (!from.equals(to)) {
         this.senses.changed(this, from, to);
      }
   }

   /**
    * {@code id} begins now, about {@code who} (null: whom it would choose), whatever held it (by command, or a test);
    * whether it could.
    */
   public boolean force(String id, @Nullable Representation who) {
      Drive d = this.drive(id);
      if (d == null) {
         return false;
      }

      if (d.needsASubject()) {
         if (who == null) {
            d.score(this);
         } else {
            d.choose(who);
         }

         if (d.subject() == null) {
            return false;
         }
      }

      if (this.behavior != null && this.running != null) {
         this.behavior.stop(this, this.running);
      }

      this.behavior = null;
      this.running = null;
      this.arbiter.force(d);
      this.begin(d);
      return this.running == d;
   }

   /** {@code p} looked at now (as it does every five seconds): what it knows of them. */
   public Representation look(ServerPlayer p) {
      return this.knowledge.look(this, p, this.now());
   }

   /** Something happened (an event says so as it happens): remembered, and those near it marked as having had it. */
   public void happened(String what, @Nullable Representation about, BlockPos at, String said) {
      this.happened(what, about, at, said, "");
   }

   /** The same, with the name it was given ("the Ember of Haybury"). */
   public void happened(String what, @Nullable Representation about, BlockPos at, String said, String name) {
      long now = this.now();
      Happening h = new Happening(what, about == null ? "" : about.name, at.immutable(), now, said, name);
      this.history.addFirst(h);
      while (this.history.size() > HISTORY) {
         this.history.removeLast();
      }

      for (Representation r : this.knowledge.all()) {
         if (r == about || r.present && r.pos.closerThan(at, 128.0)) {
            r.lastHappened = now;
         }
      }

      this.senses.happened(this, h);
   }

   /** One remembered from before (loaded with the world). */
   public void remember(Happening h) {
      this.history.addLast(h);
      while (this.history.size() > HISTORY) {
         this.history.removeLast();
      }
   }

   /** Ends what it is doing (the world unloading, a test). */
   public void reset() {
      if (this.behavior != null && this.running != null) {
         this.behavior.stop(this, this.running);
      }

      this.behavior = null;
      this.running = null;
   }

   // ---- what drives and events ask

   public ServerLevel level() {
      return this.level;
   }

   public long age() {
      return this.age;
   }

   /** The world's time (game ticks): what it remembers is by this. */
   public long now() {
      return this.level.getGameTime();
   }

   public Temper temper() {
      return this.temper;
   }

   public float trait(Trait t) {
      return this.temper.get(t);
   }

   public Knowledge knowledge() {
      return this.knowledge;
   }

   public Reservoirs reservoirs() {
      return this.reservoirs;
   }

   public Arbiter arbiter() {
      return this.arbiter;
   }

   public List<Happening> history() {
      return List.copyOf(this.history);
   }

   /** A draw in [0, 1) for this world and {@code salt}. */
   public float draw(long salt) {
      return Seeds.unit(new UUID(this.level.getSeed(), 0x9E3779B97F4A7C15L), Seeds.mix(salt));
   }

   public @Nullable Drive drive(String id) {
      for (Drive d : this.arbiter.drives()) {
         if (d.id().equals(id)) {
            return d;
         }
      }

      return null;
   }

   public boolean holds(String drive) {
      return this.running != null && this.running.id().equals(drive);
   }

   /** The drive holding it now ("" for none). */
   public String holderId() {
      return this.running == null ? "" : this.running.id();
   }

   /** The event under way, if any (for its own drive's subject). */
   public @Nullable Drive running() {
      return this.running;
   }

   /** Its temper, what holds it, its drives' bids, its pressures, whom it knows and what has happened: for /wildminds world and tests. */
   public List<String> describe() {
      List<String> out = new ArrayList<>();
      out.add("temper: " + this.temper + String.format(Locale.ROOT, " (rate %.2f)", this.rate()));
      long now = this.now();
      StringBuilder bids = new StringBuilder("doing: " + (this.running == null ? "nothing" : this.running.id()
         + (this.running.subject() == null ? "" : " about " + this.running.subject().name)) + " | bids:");
      List<Drive> drives = this.arbiter.drives();
      for (int i = 0; i < drives.size(); i++) {
         bids.append(String.format(Locale.ROOT, " %s=%.2f%s", drives.get(i).id(), this.arbiter.scoreOf(i), this.arbiter.resting(i, now) ? "(resting)" : ""));
      }

      out.add(bids.toString());
      out.add("pressures: " + this.reservoirs);
      out.add("sees: " + (this.night ? "night" : "day") + (this.weatherFree ? "" : ", the weather not its own") + (this.peaceful ? ", a peaceful world" : ""));
      for (Representation r : this.knowledge.all()) {
         out.add("  " + r);
      }

      for (Happening h : this.history) {
         out.add(String.format(Locale.ROOT, "  %s ago: %s%s%s at %d %d %d", ago(now - h.when()), h.what(), h.name().isEmpty() ? "" : " \"" + h.name() + "\"",
            h.who().isEmpty() ? "" : " (" + h.who() + ")",
            h.at().getX(), h.at().getY(), h.at().getZ()));
      }

      return out;
   }

   static String ago(long ticks) {
      long s = Math.max(0L, ticks / 20L);
      return s < 120L ? s + "s" : s < 7200L ? s / 60L + "m" : s / 3600L + "h";
   }

   /** The event most wanted now, of those not resting, if its bid is at least {@code least} (what the world foresees). */
   public @Nullable Drive leading(float least) {
      long now = this.now();
      Drive best = null;
      float most = least;
      List<Drive> drives = this.arbiter.drives();
      for (int i = 0; i < drives.size(); i++) {
         Drive d = drives.get(i);
         if (!d.yields() && d != this.running && !this.arbiter.resting(i, now) && this.arbiter.scoreOf(i) >= most) {
            most = this.arbiter.scoreOf(i);
            best = d;
         }
      }

      return best;
   }

   /** The bid of {@code drive} now (smoothed), for tests. */
   public float bid(String drive) {
      List<Drive> drives = this.arbiter.drives();
      for (int i = 0; i < drives.size(); i++) {
         if (drives.get(i).id().equals(drive)) {
            return this.arbiter.scoreOf(i);
         }
      }

      return 0.0F;
   }
}
