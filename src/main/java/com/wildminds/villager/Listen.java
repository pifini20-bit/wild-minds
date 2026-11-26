package com.wildminds.villager;

import com.google.common.collect.ImmutableMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;

/**
 * While a player talks with it in chat (ChatTalk): it stands, facing them; asked to, it follows them a while.
 */
public final class Listen extends Behavior<Villager> {
   Listen() {
      super(ImmutableMap.of(), Integer.MAX_VALUE - 1);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
      return ChatTalk.talkingWith(v) != null && !v.isSleeping();
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      return ChatTalk.talkingWith(v) != null && !v.isSleeping() && !v.getBrain().isActive(Activity.PANIC);
   }

   @Override
   protected void tick(ServerLevel level, Villager v, long time) {
      ServerPlayer p = ChatTalk.talkingWith(v);
      if (p == null) {
         return;
      }

      var brain = v.getBrain();
      if (ChatTalk.following(v)) {
         if (v.distanceTo(p) > 3.0) {
            brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(p, 0.6F, 2));
         }
      } else if (!v.isTrading()) {
         brain.eraseMemory(MemoryModuleType.WALK_TARGET);
         brain.eraseMemory(MemoryModuleType.PATH);
         v.getNavigation().stop();
      }

      // (unless it is pointing the way somewhere, ChatTalk.place)
      if (!brain.getMemory(MemoryModuleType.LOOK_TARGET).map(t -> t instanceof net.minecraft.world.entity.ai.behavior.BlockPosTracker).orElse(false)) {
         brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(p, true));
      }
   }
}
