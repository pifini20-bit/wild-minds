package com.wildminds.liveengine.attack.runtime;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record AttackContext(
   LivingEntity owner,
   Level level,
   Identifier attackId,
   Supplier<Vec3> origin,
   Supplier<Vec3> direction,
   @Nullable BooleanSupplier tryConsumeStamina,
   @Nullable BooleanSupplier isCrippled,
   @Nullable Runnable onFire
) {
}
