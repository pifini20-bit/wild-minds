package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.event.EventHooks;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's projectile patches: {@code ProjectileImpactEvent} before a hit is handled; cancelling ignores it. */
@Mixin(Projectile.class)
public abstract class ProjectileEventsMixin {
    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
    private void neoport$impact(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
        if (hit.getType() != HitResult.Type.MISS && EventHooks.onProjectileImpact((Projectile) (Object) this, hit)) {
            cir.setReturnValue(ProjectileDeflection.NONE);
        }
    }
}
