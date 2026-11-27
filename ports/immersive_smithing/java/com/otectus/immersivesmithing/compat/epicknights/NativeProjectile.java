package com.otectus.immersivesmithing.compat.epicknights;

import net.minecraft.world.item.ItemStack;

/** Markers for projectiles of the Epic Knights ecosystem (none on Fabric 26.2; kept for the projectile code). */
public interface NativeProjectile {
    interface DirectDamage {}
    interface ThrownStack { ItemStack immersive_smithing$thrownStack(); }
}
