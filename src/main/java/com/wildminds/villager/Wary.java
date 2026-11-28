package com.wildminds.villager;

import com.google.common.collect.ImmutableMap;
import com.wildminds.Config;
import com.wildminds.liveengine.FaunaMind;
import com.wildminds.liveengine.Representation;
import net.minecraft.server.level.ServerLevel;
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
 * Someone they are afraid of or cross with (who hurt them, or a neighbour before their eyes, or keeps pushing into them)
 * comes near: they walk off, keeping an eye on them, until they are a good way off. It fades as their feelings do.
 */
final class Wary extends Behavior<Villager> {
   private @Nullable LivingEntity who;

   Wary() {
      super(ImmutableMap.of(), 60, 100);
   }

   static @Nullable LivingEntity mistrusted(ServerLevel level, Villager v, double within) {
      FaunaMind mind = People.mind(v);
      LivingEntity worst = null;
      float most = 0.25F;
      for (Representation r : mind.knowledge().all()) {
         float feeling = Math.max(r.alarm(), r.anger());
         // (a wandering trader and its llamas are welcome: visitors, and customers at market)
         if (!r.kin() && feeling > most && level.getEntity(r.entityId()) instanceof LivingEntity e && e.isAlive() && e.distanceTo(v) < within
            && !(e instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader)
            && !(e instanceof net.minecraft.world.entity.animal.equine.TraderLlama)) {
            most = feeling;
            worst = e;
         }
      }

      return worst;
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
      if (!People.on() || !Config.get.villagers.rememberAttackers || v.isSleeping() || v.isTrading() || v.tickCount % 10 != 0
         || v.getBrain().isActive(Activity.PANIC)) {
         return false;
      }

      this.who = mistrusted(level, v, 6.0);
      return this.who != null;
   }

   @Override
   protected void start(ServerLevel level, Villager v, long time) {
      this.away(v);
      if (this.who != null) {
         Voice.say(v, "wary", com.wildminds.net.Net.SPEECH, "player", this.who.getName().getString());
      }
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      return this.who != null && this.who.isAlive() && this.who.distanceTo(v) < 10.0 && !v.getBrain().isActive(Activity.PANIC);
   }

   @Override
   protected void tick(ServerLevel level, Villager v, long time) {
      if (this.who == null) {
         return;
      }

      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(this.who, true));
      if (!v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
         this.away(v);
      }
   }

   private void away(Villager v) {
      if (this.who == null) {
         return;
      }

      Vec3 to = LandRandomPos.getPosAway(v, 9, 4, this.who.position());
      if (to != null) {
         v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(to, 0.6F, 1));
      }
   }

   @Override
   protected void stop(ServerLevel level, Villager v, long time) {
      this.who = null;
   }
}
