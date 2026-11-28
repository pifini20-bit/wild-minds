package com.wildminds.liveengine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleSupplier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/**
 * A wild creature's mind (the Live Engine's FaunaMind, its loop without the tamed creature's parts): each
 * tick its feelings fade and its needs move; four times a second it senses (Knowledge); every fourth tick its drives bid
 * and the arbiter (Arbiter) gives it to the strongest, and the behaviour its kind has for that drive runs, ending the one
 * before; that behaviour then ticks every tick. Its temper (Temper) is drawn from its id, so it is the same creature
 * each time it loads. What it does with its body (how it moves, how it attacks) is its kind's: the behaviours.
 *
 * <p>Wild Minds: each mind is known by its body (so a herd's members can feel one another's fear: a stampede), and its
 * behaviour can be ticked by the body's own goals (so the game's goals, breeding, following food, keep their place).
 */
public final class FaunaMind {
   private final Mob body;
   private final Species species;
   private final Temper temper;
   private final Knowledge knowledge = new Knowledge();
   private final Reservoirs reservoirs = new Reservoirs();
   private final Arbiter arbiter;
   private final Map<String, Behavior<Mob>> behaviors;
   private final DoubleSupplier scale;
   private long age;
   private @Nullable Drive running;
   private @Nullable Behavior<Mob> behavior;
   private float exertion;
   private java.util.function.Predicate<LivingEntity> calmWith = e -> false;
   private boolean autoBehave = true;
   private Senses senses = new Senses() {
   };
   private java.util.function.Function<LivingEntity, String> namer = e -> e.getName().getString();
   /** Until when it knows of no water near (it looked, and found none). */
   public long dryUntil;
   /** Eating, drinking (its behaviour says so each tick it does). */
   private boolean eating;
   private boolean drinking;
   /** Which drives may bid at all (the settings may turn some off). */
   public java.util.function.Predicate<String> permits = d -> true;
   /** Whether it fears its hunters on sight, and guards its young (its kind's settings). */
   public boolean fearsHunters = true;
   public boolean guardsYoung = true;
   /** Whether it catches its kin's fear (a stampede). */
   public boolean catchesFear = true;
   /** Fear caught from its kin (a stampede), and the way they are running. */
   float contagion;
   net.minecraft.world.phys.Vec3 kinFlight = net.minecraft.world.phys.Vec3.ZERO;
   /** Its fear at its last think, its own and caught. */
   private float fear;
   /** Where its herd is bound, if it is on the move (a migration the World Engine sends): its strolling heads there. */
   private net.minecraft.world.phys.@Nullable Vec3 bound;
   private static final java.util.Map<net.minecraft.world.entity.Entity, FaunaMind> MINDS = new java.util.WeakHashMap<>();

   @SuppressWarnings("unchecked")
   public <B extends Mob> FaunaMind(B body, Species species, List<Drive> drives, Map<String, ? extends Behavior<? super B>> behaviors, DoubleSupplier scale) {
      this.body = body;
      this.species = species;
      this.temper = Temper.of(body.getUUID(), species);
      this.arbiter = new Arbiter(drives.stream().filter(d -> species.weight(d.id()) > 0.0F).toList());
      this.behaviors = (Map<String, Behavior<Mob>>)(Map<String, ?>)behaviors;
      this.scale = scale;
      MINDS.put(body, this);
   }

   /** The mind of {@code e}, if it has one. */
   public static @Nullable FaunaMind of(net.minecraft.world.entity.Entity e) {
      return MINDS.get(e);
   }

   /**
    * What its kind does on noticing things (a villager speaks up; an animal shows it): told when it is startled, when it
    * sees one of its kin hurt, when it is hurt, and when what it is doing changes.
    */
   public interface Senses {
      default void startled(FaunaMind mind, LivingEntity by) {
      }

      default void witnessed(FaunaMind mind, LivingEntity victim, LivingEntity attacker) {
      }

      default void hurt(FaunaMind mind, @Nullable LivingEntity by) {
      }

      default void changed(FaunaMind mind, String from, String to) {
      }
   }

   public FaunaMind senses(Senses senses) {
      this.senses = senses;
      return this;
   }

   public Senses senses() {
      return this.senses;
   }

   /** How it names those it knows (for what it says of them). */
   public FaunaMind namer(java.util.function.Function<LivingEntity, String> namer) {
      this.namer = namer;
      return this;
   }

   String nameOf(LivingEntity e) {
      return this.namer.apply(e);
   }

   /** Its behaviour: it eats this tick (grazing). */
   public void eat() {
      this.eating = true;
   }

   /** Its behaviour: it drinks this tick. */
   public void drink() {
      this.drinking = true;
   }

   /** Where it is bound (null: nowhere; it goes where it likes). */
   public net.minecraft.world.phys.@Nullable Vec3 bound() {
      return this.bound;
   }

   /** Its herd is on the move, bound for {@code to} (null: it stays). */
   public void bound(net.minecraft.world.phys.@Nullable Vec3 to) {
      this.bound = to;
   }

   /** Its behaviour is ticked by its body's goals (tickBehavior), not by its mind's tick. */
   public FaunaMind behavedByGoals() {
      this.autoBehave = false;
      return this;
   }

   /** Ticks what it is doing (for a body whose goals tick it). */
   public void tickBehavior() {
      if (this.behavior != null) {
         this.behavior.tick(this.body, this);
      }
   }

   /** Whether its kind has a behaviour for what holds it now. */
   public boolean hasBehavior() {
      return this.behavior != null;
   }

   public void tick() {
      this.age++;
      this.knowledge.decay(this);
      if (this.age % Knowledge.SENSE_EVERY == 1) {
         this.knowledge.sense(this);
      }

      this.reservoirs.tick(this.resting(), this.exertion, this.inCompany(), this.holds(Drives.PLAY), this.holds(Drives.CURIOUS) || this.holds(Drives.EXPLORE));
      this.reservoirs.tickBody(this.species.weight(Drives.GRAZE) > 0.0F, this.species.weight(Drives.DRINK) > 0.0F, this.eating, this.drinking, this.exertion);
      this.eating = false;
      this.drinking = false;
      this.exertion *= 0.95F;
      if (this.age % 4 == 1) {
         this.think();
      }

      if (this.autoBehave && this.behavior != null) {
         this.behavior.tick(this.body, this);
      }
   }

   private void think() {
      this.fear = Drives.threatStore(this);
      this.arbiter.score(this);
      Drive next = this.arbiter.pick(this);
      if (next != this.running) {
         if (this.behavior != null) {
            this.behavior.stop(this.body, this);
         }

         String from = this.running == null ? "" : this.running.id();
         this.running = next;
         this.behavior = next == null ? null : this.behaviors.get(next.id());
         this.senses.changed(this, from, next == null ? "" : next.id());
         if (this.behavior != null) {
            this.behavior.start(this.body, this);
         }
      }
   }

   /** Hurt by {@code attacker}: it feels it at once, and thinks again at once. */
   public void hurtBy(@Nullable LivingEntity attacker, float amount) {
      this.knowledge.hurtBy(this, attacker, amount);
      this.senses.hurt(this, attacker);
      this.exertion = 1.0F;
      this.think();
   }

   /** Those it is at ease with however near (one standing on its back, say): they never crowd or startle it. */
   public FaunaMind calmWith(java.util.function.Predicate<LivingEntity> which) {
      this.calmWith = which;
      return this;
   }

   boolean calm(LivingEntity e) {
      return this.calmWith.test(e);
   }

   /** Its behaviour tells it how hard it is working (0 to 1): fatigue builds faster. */
   public void exert(float how) {
      this.exertion = Math.max(this.exertion, how);
   }

   /** Ends what it is doing, and forgets its feelings: when it is tamed, or a test resets it. */
   public void reset() {
      if (this.behavior != null) {
         this.behavior.stop(this.body, this);
      }

      this.behavior = null;
      this.running = null;
   }

   // ---- what drives and behaviours ask

   public Mob body() {
      return this.body;
   }

   public long age() {
      return this.age;
   }

   public Species species() {
      return this.species;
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

   public float health() {
      return this.body.getHealth() / Math.max(1.0F, this.body.getMaxHealth());
   }

   /** A draw in [0, 1) for this creature and {@code salt}. */
   public float draw(long salt) {
      return Seeds.unit(this.body.getUUID(), Seeds.mix(salt));
   }

   public double scale() {
      return Math.max(0.3, this.scale.getAsDouble());
   }

   public double sight() {
      return Math.min(128.0, this.species.sight * Math.sqrt(Math.max(1.0, this.scale())));
   }

   public double personalSpace() {
      return this.species.space * Math.pow(this.scale(), 0.7);
   }

   public double flockRadius() {
      return this.species.flock * Math.pow(Math.max(1.0, this.scale()), 0.7);
   }

   public double safeDistance() {
      return this.species.safe * Math.pow(Math.max(1.0, this.scale()), 0.3);
   }

   /** How much it fears one of {@code e}'s size, against its own: 1 for its own size or bigger, less for smaller. */
   public float fearShare(LivingEntity e) {
      double theirs = Math.cbrt(e.getBbWidth() * e.getBbWidth() * e.getBbHeight());
      double mine = Math.cbrt(this.body.getBbWidth() * this.body.getBbWidth() * this.body.getBbHeight());
      return (float)Mth.clamp(Math.pow(theirs / Math.max(0.1, mine), 0.7) * 1.3, 0.1, 1.0);
   }

   /** Its bravery, lifted by its kin about it (more so the more sociable it is). */
   public float courage() {
      int kin = 0;
      for (Representation r : this.knowledge.all()) {
         if (r.kin && r.visible && r.pos.distanceTo(this.body.position()) < 16.0 * Math.sqrt(this.scale())) {
            kin++;
         }
      }

      float bravery = this.trait(Trait.BRAVERY);
      return bravery + (1.0F - bravery) * 0.5F * this.trait(Trait.SYMPATHY) * kin / (kin + 2.0F);
   }

   public boolean inCompany() {
      for (Representation r : this.knowledge.all()) {
         if (r.kin && r.visible && r.pos.distanceTo(this.body.position()) < this.flockRadius()) {
            return true;
         }
      }

      return false;
   }

   /** 1 by night, 0 by day. */
   public float nightness() {
      return this.body.level().isDarkOutside() ? 1.0F : 0.0F;
   }

   /** Its fear at its last think (its own and what it caught from its kin). */
   public float fear() {
      return this.fear;
   }

   /** Fear caught from its kin, and the way they are running (zero if none). */
   public float contagion() {
      return this.contagion;
   }

   public net.minecraft.world.phys.Vec3 kinFlight() {
      return this.kinFlight;
   }

   /** 1 for the young of its kind, 0 grown. */
   public float youth() {
      return this.body instanceof net.minecraft.world.entity.AgeableMob a && a.isBaby() ? 1.0F : 0.0F;
   }

   public boolean resting() {
      return this.holds(Drives.REST);
   }

   public boolean holds(String drive) {
      return this.running != null && this.running.id().equals(drive);
   }

   /** The drive holding it now ("" for none). */
   public String holderId() {
      return this.running == null ? "" : this.running.id();
   }

   /** Its temper, what holds it, its drives' bids, its needs and what it knows: for /wildminds mind and tests. */
   public List<String> describe() {
      List<String> out = new ArrayList<>();
      out.add(this.species + " " + this.temper + String.format(Locale.ROOT, " courage=%.2f", this.courage()));
      StringBuilder bids = new StringBuilder("doing: " + (this.running == null ? "nothing" : this.running.id()) + " | bids:");
      List<Drive> drives = this.arbiter.drives();
      for (int i = 0; i < drives.size(); i++) {
         bids.append(String.format(Locale.ROOT, " %s=%.2f", drives.get(i).id(), this.arbiter.scoreOf(i)));
      }

      out.add(bids.toString());
      long kin = this.knowledge.all().stream().filter(r -> r.kin).count();
      out.add(String.format(Locale.ROOT, "knows %d (%d kin), in sight %d", this.knowledge.all().size(), kin, this.knowledge.all().stream().filter(r -> r.visible).count()));
      out.add(String.format(Locale.ROOT, "fear=%.2f (caught %.2f)", this.fear, this.contagion));
      out.add(String.format(Locale.ROOT, "needs: fatigue=%.2f company=%.2f play=%.2f curiosity=%.2f hunger=%.2f thirst=%.2f", this.reservoirs.fatigue,
         this.reservoirs.company, this.reservoirs.play, this.reservoirs.curiosity, this.reservoirs.hunger, this.reservoirs.thirst));
      for (Representation r : this.knowledge.all()) {
         if (r.alarm > 0.01F || r.anger > 0.01F || r.familiarity > 0.05F || r.visible && !r.kin) {
            out.add("  " + r);
         }
      }

      return out;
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
