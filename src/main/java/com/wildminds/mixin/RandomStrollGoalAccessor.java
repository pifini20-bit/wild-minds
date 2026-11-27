package com.wildminds.mixin;

import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How fast a mob strolls: its herd strolls at its own pace (a horse slower than a cow). */
@Mixin(RandomStrollGoal.class)
public interface RandomStrollGoalAccessor {
   @Accessor("speedModifier")
   double wildminds$speed();
}
