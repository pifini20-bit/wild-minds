package com.wildminds.liveengine.mixin.fabric;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.wildminds.liveengine.chassis.FaunaBase;

/**
 * Forge's canRiderInteract(): picking skips the rider's own vehicle unless the vehicle says the rider may interact with
 * it (Forge added "&& !entity.canRiderInteract()" to the same-vehicle test). A body that allows it is picked as any other.
 */
@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilRiderMixin {
   @Redirect(
      method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getRootVehicle()Lnet/minecraft/world/entity/Entity;", ordinal = 0)
   )
   private static Entity liveengine$riderInteract(Entity entity) {
      // a null root never equals the picker's root, so the same-vehicle branch is not taken
      return entity instanceof FaunaBase body && body.canRiderInteract() ? null : entity.getRootVehicle();
   }
}
