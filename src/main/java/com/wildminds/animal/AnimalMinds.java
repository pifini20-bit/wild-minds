package com.wildminds.animal;

import com.wildminds.Config;
import com.wildminds.liveengine.Behavior;
import com.wildminds.liveengine.Drives;
import com.wildminds.liveengine.FaunaMind;
import com.wildminds.mixin.MobAccessor;
import com.wildminds.mixin.PanicGoalAccessor;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;

/**
 * Gives a vanilla animal its mind (Wild Minds): when one of the animals in the settings is loaded, its mind joins its
 * goals. One goal runs the mind every tick (sensing, feeling, choosing); the drives it acts on take the animal's legs
 * through goals placed among the game's own: fleeing and fighting before all else; stepping away, rejoining the herd,
 * playing and looking into strangers just before its strolling; and its strolling itself, which becomes a herd's. The
 * game's other goals (breeding, following food, following a parent, eating grass) keep their places. Its panic becomes
 * its mind's: only fire and freezing still panic it blindly.
 *
 * <p>Tamed animals, ridden ones, leashed ones and those asleep are left to the game (the mind still watches): there is
 * no taming here, and an owner's animal is the owner's.
 */
public final class AnimalMinds {
   static final Set<String> URGENT = Set.of(Drives.THREAT, Drives.ENMITY);
   static final Set<String> SOCIAL = Set.of(Drives.SPACE, Drives.PACK, Drives.PLAY, Drives.CURIOUS, Drives.GRAZE, Drives.DRINK);
   /** Each animal's strolling speed (the game's, from the goal its herd's strolling replaced). */
   private static final Map<Mob, Double> PACE = new java.util.WeakHashMap<>();

   private AnimalMinds() {
   }

   /** On load: if it is one of the animals in the settings, its mind joins its goals (once). */
   public static void install(PathfinderMob mob) {
      if (FaunaMind.of(mob) != null) {
         return;
      }

      String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
      if (!Config.get.animals.mobs.contains(id)) {
         return;
      }

      GoalSelector goals = ((MobAccessor)mob).wildminds$goals();
      double panicSpeed = 1.5;
      int strollPriority = -1;
      List<WrappedGoal> replace = new ArrayList<>();
      for (WrappedGoal g : goals.getAvailableGoals()) {
         Goal goal = g.getGoal();
         if (goal.getClass() == PanicGoal.class) {
            panicSpeed = ((PanicGoalAccessor)goal).wildminds$speed();
            replace.add(g);
         } else if (goal.getClass() == RandomStrollGoal.class || goal.getClass() == WaterAvoidingRandomStrollGoal.class) {
            strollPriority = strollPriority < 0 ? g.getPriority() : Math.min(strollPriority, g.getPriority());
            PACE.put(mob, ((com.wildminds.mixin.RandomStrollGoalAccessor)goal).wildminds$speed());
            replace.add(g);
         }
      }

      boolean delegates = goals.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof MeleeAttackGoal || g.getGoal() instanceof RangedAttackGoal);
      boolean canFight = delegates || mob.getAttribute(Attributes.ATTACK_DAMAGE) != null;
      Map<String, Behavior<PathfinderMob>> b = new HashMap<>();
      b.put(Drives.THREAT, new HerdBehaviors.Flee(panicSpeed));
      if (canFight && !delegates) {
         b.put(Drives.ENMITY, new HerdBehaviors.Engage());
      }

      b.put(Drives.SPACE, new HerdBehaviors.Shoo());
      b.put(Drives.PACK, new HerdBehaviors.Rejoin());
      b.put(Drives.PLAY, new HerdBehaviors.Play());
      b.put(Drives.CURIOUS, new HerdBehaviors.Investigate());
      b.put(Drives.GRAZE, new HerdBehaviors.Graze(HerdBehaviors.foodOf(id)));
      b.put(Drives.DRINK, new HerdBehaviors.Drink());
      HerdBehaviors.Stroll stroll = new HerdBehaviors.Stroll();
      if (strollPriority >= 0) {
         b.put(Drives.WANDER, stroll);
         b.put(Drives.EXPLORE, stroll);
         b.put(Drives.REST, stroll);
      }

      var species = AnimalSpecies.of(id);
      if (!canFight) {
         species.weight(Drives.ENMITY, 0.0F);
      }

      FaunaMind mind = new FaunaMind(mob, species, Drives.wild(), b, () -> 1.0).behavedByGoals()
         // someone holding its food is no stranger to shy from (the game's tempting has them come)
         .calmWith(e -> mob instanceof Animal a && e instanceof Player p && (a.isFood(p.getMainHandItem()) || a.isFood(p.getOffhandItem())))
         .senses(new Emotes(mob));
      mind.permits = AnimalMinds::allowed;
      com.wildminds.Memories.restore(mind, mob);
      for (WrappedGoal g : replace) {
         goals.removeGoal(g.getGoal());
         if (g.getGoal() instanceof PanicGoal) {
            goals.addGoal(g.getPriority(), new FirePanic(mob, panicSpeed));
         }
      }

      goals.addGoal(0, new Tick(mob, mind, delegates));
      goals.addGoal(0, new Control(mob, mind, URGENT));
      if (strollPriority >= 0) {
         goals.addGoal(Math.max(1, strollPriority - 1), new Control(mob, mind, SOCIAL));
         goals.addGoal(strollPriority, new StrollGoal(mob, mind));
      } else {
         goals.addGoal(5, new Control(mob, mind, SOCIAL));
      }
   }

   /** Its walking pace: its kind's strolling speed (1 if it had none). */
   static double pace(Mob mob) {
      return PACE.getOrDefault(mob, 1.0);
   }

   /** Whether its mind may have it: not tamed, ridden, leashed or asleep, and the settings on. */
   public static boolean active(Mob mob) {
      if (!Config.get.animals.enabled || mob.isNoAi() || mob.isLeashed() || mob.isPassenger() || mob.isVehicle() || mob.isSleeping()) {
         return false;
      }

      return !(mob instanceof TamableAnimal t && t.isTame()) && !(mob instanceof AbstractHorse h && h.isTamed());
   }

   /** Whether the settings let it act on {@code drive}. */
   static boolean allowed(String drive) {
      Config.Animals a = Config.get.animals;
      return switch (drive) {
         case Drives.THREAT -> true;
         case Drives.ENMITY -> a.fightBack;
         case Drives.SPACE -> a.personalSpace;
         case Drives.PACK -> a.herding;
         case Drives.PLAY -> a.play;
         case Drives.CURIOUS -> a.curiosity;
         case Drives.REST -> a.rest;
         case Drives.GRAZE -> a.grazing;
         case Drives.DRINK -> a.drinking;
         default -> true;
      };
   }

   /** Runs its mind every tick (more slowly with no player about); hands its anger to its own attack, if it has one. */
   static final class Tick extends Goal {
      private final PathfinderMob mob;
      private final FaunaMind mind;
      private final boolean delegates;

      Tick(PathfinderMob mob, FaunaMind mind, boolean delegates) {
         this.mob = mob;
         this.mind = mind;
         this.delegates = delegates;
      }

      @Override
      public boolean canUse() {
         return Config.get.animals.enabled;
      }

      @Override
      public boolean requiresUpdateEveryTick() {
         return true;
      }

      @Override
      public void tick() {
         this.mind.catchesFear = Config.get.animals.stampede;
         this.mind.fearsHunters = Config.get.animals.predators;
         this.mind.guardsYoung = Config.get.animals.protectYoung;
         if (this.mob.getNoActionTime() >= 100 && this.mind.fear() < 0.05F && this.mob.tickCount % 10 != 0) {
            return;
         }

         this.mind.tick();
         com.wildminds.Memories.keep(this.mind, this.mob);
         if (this.delegates && Config.get.animals.fightBack && this.mind.holds(Drives.ENMITY) && active(this.mob)) {
            LivingEntity foe = HerdBehaviors.entity(this.mob, Drives.worstEnemy(this.mind, null));
            if (foe != null && this.mob.getTarget() != foe) {
               this.mob.setTarget(foe);
            }
         }
      }
   }

   /** Its legs, while one of {@code drives} holds its mind. */
   static final class Control extends Goal {
      private final PathfinderMob mob;
      private final FaunaMind mind;
      private final Set<String> drives;

      Control(PathfinderMob mob, FaunaMind mind, Set<String> drives) {
         this.mob = mob;
         this.mind = mind;
         this.drives = drives;
         this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
      }

      @Override
      public boolean canUse() {
         String d = this.mind.holderId();
         return this.drives.contains(d) && allowed(d) && this.mind.hasBehavior() && active(this.mob);
      }

      @Override
      public boolean requiresUpdateEveryTick() {
         return true;
      }

      @Override
      public void tick() {
         this.mind.tickBehavior();
      }

      @Override
      public void stop() {
         this.mob.getNavigation().stop();
      }
   }

   /** Its strolling: as a herd (HerdBehaviors.Stroll), whatever else holds its mind that nothing above acts on. */
   static final class StrollGoal extends Goal {
      private final PathfinderMob mob;
      private final FaunaMind mind;
      private final HerdBehaviors.Stroll stroll = new HerdBehaviors.Stroll();

      StrollGoal(PathfinderMob mob, FaunaMind mind) {
         this.mob = mob;
         this.mind = mind;
         this.setFlags(EnumSet.of(Goal.Flag.MOVE));
      }

      @Override
      public boolean canUse() {
         return !this.mob.hasControllingPassenger();
      }

      @Override
      public boolean requiresUpdateEveryTick() {
         return true;
      }

      @Override
      public void tick() {
         this.stroll.tick(this.mob, this.mind);
      }

      @Override
      public void stop() {
         this.mob.getNavigation().stop();
      }
   }

   /**
    * A mark over its head as its mood changes (the settings' emotes): "!" startled or afraid, "!!" angry, "?" curious, a
    * note at play, "z" settling to rest; and lonely, it calls to its herd.
    */
   static final class Emotes implements FaunaMind.Senses {
      private final PathfinderMob mob;

      Emotes(PathfinderMob mob) {
         this.mob = mob;
      }

      private boolean on() {
         return Config.get.animals.emotes && active(this.mob);
      }

      @Override
      public void startled(FaunaMind mind, LivingEntity by) {
         if (this.on() && !mind.holds(Drives.THREAT) && !com.wildminds.net.Speech.spokeWithin(this.mob, 60)) {
            com.wildminds.net.Speech.emote(this.mob, "!", 0xFFFF6A4D);
         }
      }

      @Override
      public void changed(FaunaMind mind, String from, String to) {
         if (!this.on()) {
            return;
         }

         switch (to) {
            case Drives.THREAT -> com.wildminds.net.Speech.emote(this.mob, "!", 0xFFFF5050);
            case Drives.ENMITY -> com.wildminds.net.Speech.emote(this.mob, "!!", 0xFFE02020);
            case Drives.CURIOUS -> com.wildminds.net.Speech.emote(this.mob, "?", 0xFFFFE066);
            case Drives.PLAY -> com.wildminds.net.Speech.emote(this.mob, "\u266A", 0xFFFF8AD8);
            case Drives.REST -> com.wildminds.net.Speech.emote(this.mob, "z", 0xFF9AD0F5);
            case Drives.PACK -> {
               this.mob.playAmbientSound();
               com.wildminds.net.Speech.emote(this.mob, "\u2026", 0xFFDDDDDD);
            }
            default -> {
            }
         }
      }
   }

   /** Blind panic, only from fire and freezing (the mind decides about the rest); all of it if the settings say so. */
   static final class FirePanic extends PanicGoal {
      FirePanic(PathfinderMob mob, double speed) {
         super(mob, speed);
      }

      @Override
      protected boolean shouldPanic() {
         return Config.get.animals.replacePanic && Config.get.animals.enabled ? this.mob.isFreezing() || this.mob.isOnFire() : super.shouldPanic();
      }
   }
}
