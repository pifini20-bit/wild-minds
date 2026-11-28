package com.wildminds.job;

import com.google.common.collect.ImmutableMap;
import com.wildminds.villager.ChatTalk;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;

/**
 * Making things (Workshop), in a villager's brain: it goes to its workstation and works there until what it is making
 * is done, then picks the next thing. In its work package it does all its work; in its idle package (the free hours of
 * the day) only orders players have placed.
 */
public final class Craft extends Behavior<Villager> {
   private final boolean ordersOnly;
   private long nextLook;
   private int stuck;

   public Craft(boolean ordersOnly) {
      super(ImmutableMap.of(MemoryModuleType.JOB_SITE, MemoryStatus.VALUE_PRESENT, MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED,
         MemoryModuleType.LOOK_TARGET, MemoryStatus.REGISTERED), 200, 2400);
      this.ordersOnly = ordersOnly;
   }

   private boolean able(ServerLevel level, Villager v) {
      if (!Workshop.on() || v.isBaby() || v.isSleeping() || v.isTrading() || v.isPassenger() || ChatTalk.following(v) || Products.of(v) == null
         || Workshop.delivering(v) || com.wildminds.village.Market.selling(v) || com.wildminds.villager.Families.wedding(v)
         || com.wildminds.village.Crown.busy(v)) {
         return false;
      }

      BlockPos site = Workshop.site(level, v);
      if (site == null || !site.closerToCenterThan(v.position(), 48.0)) {
         return false;
      }

      // (in its free hours: only orders, and a miner's or lumberjack's rounds)
      return !this.ordersOnly || Work.of(v).open() != null || Supplies.supplier(v);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
      // (looked at now and then, not every tick: whether there is anything to make)
      if (level.getGameTime() < this.nextLook) {
         return false;
      }

      this.nextLook = level.getGameTime() + 40L + v.getRandom().nextInt(20);
      return this.able(level, v) && Workshop.choose(level, v, Workshop.site(level, v));
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      if (!this.able(level, v)) {
         return false;
      }

      Work w = Work.of(v);
      return w.task != Work.Task.CRAFT || w.making != null || Workshop.choose(level, v, Workshop.site(level, v));
   }

   @Override
   protected void tick(ServerLevel level, Villager v, long time) {
      BlockPos site = Workshop.site(level, v);
      if (site == null) {
         return;
      }

      Work w = Work.of(v);
      if (w.task == Work.Task.CRAFT && w.making == null && !Workshop.choose(level, v, site)) {
         return;
      }

      if (w.task == Work.Task.DELIVER) {
         Workshop.deliver(level, v, w);
         return;
      }

      if (w.task == Work.Task.FELL) {
         Workshop.fell(level, v, w);
         return;
      }

      if (w.task == Work.Task.BUILD) {
         Smithy.build(level, v, w);
         return;
      }

      if (w.task == Work.Task.SHEAR) {
         Trips.shear(level, v, w);
         return;
      }

      if (w.task == Work.Task.MINE) {
         Trips.dig(level, v, w);
         return;
      }

      // (to the station of the step it is at: the anvil, the water, the fire; or its workstation)
      BlockPos spot = Workshop.spot(level, v, site);
      Vec3 at = Vec3.atBottomCenterOf(spot);
      double dx = at.x - v.getX();
      double dz = at.z - v.getZ();
      double dy = at.y - v.getY();
      if (dx * dx + dz * dz > Workshop.AT * Workshop.AT || Math.abs(dy) > 2.0) {
         if (time % 20L == 0L || !v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(spot, 0.5F, 1));
         }

         // (a station it cannot get to, after a while: it does the step at its workstation)
         if (!spot.equals(site) && ++this.stuck > 200) {
            Workshop.unreachable(v, spot);
            this.stuck = 0;
         }

         return;
      }

      this.stuck = 0;

      // at its bench: it stays, and works
      v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      v.getNavigation().stop();
      Workshop.work(level, v, site);
   }

   @Override
   protected void stop(ServerLevel level, Villager v, long time) {
      Work w = Work.of(v);
      if (w.task == Work.Task.SHEAR || w.task == Work.Task.MINE) {
         Trips.done(v, w);
      }

      if (w.task == Work.Task.BUILD) {
         // (put off: looked at again another time)
         Smithy.stop(v, w);
      }

      if (w.task == Work.Task.FELL && w.tree != null && w.chop < Workshop.CHOP) {
         // (put off: the tree stands, unmarked, for another time)
         level.destroyBlockProgress(v.getId(), w.tree.base(), -1);
         w.task = Work.Task.CRAFT;
         w.tree = null;
      }

      Workshop.letGo(v);
      Work.of(v).save();
   }
}
