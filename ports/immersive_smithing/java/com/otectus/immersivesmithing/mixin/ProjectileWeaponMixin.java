package com.otectus.immersivesmithing.mixin;

import com.otectus.immersivesmithing.quality.ProjectileEfficacy;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bows and crossbows (1.20.1: BowShotMixin and CrossbowShotMixin): the firing weapon's quality, taken at launch. */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponMixin {
    @Inject(method = "createProjectile", at = @At("RETURN"))
    private void immersive_smithing$snapshot(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit,
                                            CallbackInfoReturnable<Projectile> cir) {
        if (cir.getReturnValue() != null) ProjectileEfficacy.snapshot(cir.getReturnValue(), weapon);
    }
}
