package com.wildminds.folk;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.npc.villager.Villager;

/** The Wild Folk's own ways, added to their brain's packages (VillagerGoalPackagesMixin): what a person does with an idle hour. */
public final class Ways {
   private Ways() {
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> core(
      ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> made) {
      return made;
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> meet(
      ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> made) {
      return made;
   }
}
