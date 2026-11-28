package com.wildminds.villager;

import com.google.common.collect.ImmutableMap;
import com.wildminds.Config;
import com.wildminds.liveengine.FaunaMind;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * In danger (hurt, or a monster near), a person makes for safety rather than scatter: home, if it is not the way the
 * danger is; else to the others, if they are not; else well away from it. They call out as they go, and the neighbours
 * who hear are warned of what is coming. Once safe they stop and watch it, until they calm down (the game's own calming).
 */
public final class SeekSafety extends Behavior<Villager> {
   private final float speed;
   private long nextPlan;
   private long warned = Long.MIN_VALUE / 2;
   /** Where it is making for: "home", "others", "away", "watching". */
   public String plan = "";

   SeekSafety(float speed) {
      super(ImmutableMap.of(), Integer.MAX_VALUE - 1);
      this.speed = speed;
   }

   static @Nullable LivingEntity danger(Villager v) {
      var brain = v.getBrain();
      Optional<LivingEntity> hostile = brain.getMemory(MemoryModuleType.NEAREST_HOSTILE);
      if (hostile.isPresent()) {
         return hostile.get();
      }

      return brain.getMemory(MemoryModuleType.HURT_BY_ENTITY).orElse(null);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
      return Config.get.villagers.seekSafety;
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      return v.getBrain().isActive(Activity.PANIC);
   }

   @Override
   protected void start(ServerLevel level, Villager v, long time) {
      this.nextPlan = 0L;
      LivingEntity d = danger(v);
      if (d != null && time - this.warned > 200L) {
         // a cry, and the neighbours are warned
         this.warned = time;
         v.playSound(SoundEvents.VILLAGER_NO, 1.6F, v.getVoicePitch() * 1.15F);
         String what = Names.call(d);
         Life.of(v).note(Life.DANGER, what, time);
         if (d instanceof net.minecraft.world.entity.player.Player) {
            Voice.force(v, "danger.player", com.wildminds.net.Net.SHOUT, "player", what);
         } else {
            Voice.force(v, "danger.mob", com.wildminds.net.Net.SHOUT, "mob", what);
         }

         boolean warning = false;
         for (Villager o : level.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(16.0), o -> o != v)) {
            FaunaMind m = People.mind(o);
            m.knowledge().feel(m, d, 0.4F, 0.0F);
            if (!warning && !o.isSleeping()) {
               // one of them passes the word on
               warning = Voice.force(o, "warn", com.wildminds.net.Net.SHOUT) != null;
            }
         }
      }
   }

   @Override
   protected void tick(ServerLevel level, Villager v, long time) {
      LivingEntity d = danger(v);
      if (d == null) {
         return;
      }

      var brain = v.getBrain();
      if (time < this.nextPlan && brain.hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
         return;
      }

      this.nextPlan = time + 20L;
      Vec3 me = v.position();
      Vec3 toDanger = d.position().subtract(me).multiply(1.0, 0.0, 1.0);
      double dangerGap = toDanger.length();
      Vec3 dangerWay = dangerGap < 1.0E-3 ? Vec3.ZERO : toDanger.scale(1.0 / dangerGap);

      // home, if it is not the way the danger is
      Optional<GlobalPos> home = brain.getMemory(MemoryModuleType.HOME);
      if (home.isPresent() && home.get().dimension() == level.dimension()) {
         BlockPos h = home.get().pos();
         Vec3 toHome = Vec3.atBottomCenterOf(h).subtract(me).multiply(1.0, 0.0, 1.0);
         double homeGap = toHome.length();
         if (homeGap < 48.0 && (homeGap < 1.0E-3 || toHome.scale(1.0 / homeGap).dot(dangerWay) < 0.3 || dangerGap > homeGap + 4.0)) {
            if (homeGap < 2.0) {
               this.watch(v, d);
               return;
            }

            this.plan = "home";
            brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(h, this.speed, 1));
            return;
         }
      }

      // the others, if they are not the way the danger is
      Vec3 sum = Vec3.ZERO;
      int n = 0;
      for (Villager o : level.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(24.0, 6.0, 24.0), o -> o != v && o.isAlive())) {
         Vec3 to = o.position().subtract(me).multiply(1.0, 0.0, 1.0);
         if (to.lengthSqr() > 1.0E-3 && to.normalize().dot(dangerWay) < 0.0 && o.distanceTo(d) > dangerGap) {
            sum = sum.add(o.position());
            n++;
         }
      }

      if (n > 0) {
         Vec3 others = sum.scale(1.0 / n);
         if (others.distanceTo(me) < 3.0) {
            this.watch(v, d);
            return;
         }

         this.plan = "others";
         brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(others, this.speed, 2));
         return;
      }

      // well away; far enough, it stops and watches
      if (dangerGap > 18.0) {
         this.watch(v, d);
         return;
      }

      Vec3 to = LandRandomPos.getPosAway(v, 16, 7, d.position());
      if (to != null) {
         this.plan = "away";
         brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(to, this.speed, 1));
      }
   }

   private void watch(Villager v, LivingEntity d) {
      if (!"watching".equals(this.plan)) {
         Voice.say(v, "safe", com.wildminds.net.Net.THOUGHT);
      }

      this.plan = "watching";
      v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      v.getNavigation().stop();
      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(d, true));
   }
}
