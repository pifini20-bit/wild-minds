package com.wildminds.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A mob's goals, to add the mind's to them. */
@Mixin(Mob.class)
public interface MobAccessor {
   @Accessor("goalSelector")
   GoalSelector wildminds$goals();
}
