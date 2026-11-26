package com.wildminds.villager;

import com.google.common.collect.ImmutableMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.npc.villager.Villager;

/** Always: their mind takes in what is about them and what they feel about it (People.mind). */
final class Perceive extends Behavior<Villager> {
   Perceive() {
      super(ImmutableMap.of(), Integer.MAX_VALUE - 1);
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      return true;
   }

   @Override
   protected void tick(ServerLevel level, Villager v, long time) {
      var mind = People.mind(v);
      mind.tick();
      com.wildminds.Memories.keep(mind, v);
      Voice.tick(level, v);
   }
}
