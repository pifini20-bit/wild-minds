package com.wildminds.mixin;

import net.minecraft.world.entity.ai.goal.PanicGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How fast a mob runs in a panic: it runs as fast when its mind has it flee. */
@Mixin(PanicGoal.class)
public interface PanicGoalAccessor {
   @Accessor("speedModifier")
   double wildminds$speed();
}
