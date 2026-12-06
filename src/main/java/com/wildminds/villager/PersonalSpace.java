package com.wildminds.villager;

import com.google.common.collect.ImmutableMap;
import com.wildminds.Config;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Someone standing in them (a player, or another villager) for a moment and a half: they step aside. A player who keeps
 * doing it (three times in a minute) annoys them: they shake their head, and grow a little cross with them.
 */
public final class PersonalSpace extends Behavior<Villager> {
   private static final Map<Villager, int[]> CLOSE = new WeakHashMap<>();
   private static final Map<Villager, Map<UUID, Deque<Long>>> BUMPS = new WeakHashMap<>();
   private @Nullable LivingEntity crowder;

   PersonalSpace() {
      super(ImmutableMap.of(), 30, 50);
   }

   static @Nullable LivingEntity crowder(ServerLevel level, Villager v) {
      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, v.getBoundingBox().inflate(0.6, 0.5, 0.6),
         e -> e != v && e.isAlive() && !e.isSpectator() && (e instanceof Player || e instanceof com.wildminds.folk.WildFolk) && e != v.getTradingPlayer())) {
         double dx = e.getX() - v.getX();
         double dz = e.getZ() - v.getZ();
         if (dx * dx + dz * dz < 0.8 * 0.8) {
            return e;
         }
      }

      return null;
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
      if (!People.on() || !Config.get.villagers.personalSpace || v.isSleeping() || v.isTrading() || v.isPassenger()) {
         return false;
      }

      int[] close = CLOSE.computeIfAbsent(v, k -> new int[1]);
      LivingEntity c = crowder(level, v);
      if (c == null) {
         close[0] = 0;
         return false;
      }

      this.crowder = c;
      return ++close[0] > 30;
   }

   @Override
   protected void start(ServerLevel level, Villager v, long time) {
      CLOSE.computeIfAbsent(v, k -> new int[1])[0] = 0;
      LivingEntity c = this.crowder;
      if (c == null) {
         return;
      }

      Vec3 away = v.position().subtract(c.position()).multiply(1.0, 0.0, 1.0);
      away = away.lengthSqr() < 1.0E-3 ? Vec3.directionFromRotation(0.0F, v.getRandom().nextFloat() * 360.0F) : away.normalize();
      // aside, as much as back
      Vec3 side = new Vec3(-away.z, 0.0, away.x).scale(v.getRandom().nextBoolean() ? 1.0 : -1.0);
      Vec3 to = v.position().add(away.add(side).normalize().scale(2.5));
      v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(to, 0.55F, 0));
      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(c, true));
      Voice.say(v, "crowd", com.wildminds.net.Net.SPEECH);
      if (c instanceof Player p) {
         Deque<Long> bumps = BUMPS.computeIfAbsent(v, k -> new java.util.HashMap<>()).computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
         bumps.addLast(time);
         while (!bumps.isEmpty() && time - bumps.peekFirst() > 1200L) {
            bumps.removeFirst();
         }

         if (bumps.size() >= 3) {
            // again: a shake of the head, and a little cross with them
            v.setUnhappyCounter(40);
            v.playSound(com.wildminds.folk.Voices.no(v), 1.0F, v.getVoicePitch());
            People.mind(v).knowledge().feel(People.mind(v), p, 0.0F, 0.12F);
            Life.of(v).note(Life.CROWDED, p.getName().getString(), time);
            Voice.force(v, "crowd.cross", com.wildminds.net.Net.SHOUT);
            bumps.clear();
         }
      }
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      // while it steps aside
      return v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET);
   }

   @Override
   protected void stop(ServerLevel level, Villager v, long time) {
      this.crowder = null;
   }
}
