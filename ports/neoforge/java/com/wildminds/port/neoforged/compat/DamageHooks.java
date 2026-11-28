package com.wildminds.port.neoforged.compat;

import net.minecraft.world.damagesource.DamageSource;

/** Implemented on {@code LivingEntity} by the port's mixin: NeoForge's damage container stack, shared with {@code Player}'s override. */
public interface DamageHooks {
    /** {@code LivingDamageEvent.Pre}: called with vanilla's damage after armor and enchantments, returns the damage to inflict. */
    float neoport$damagePre(DamageSource source, float damage);

    /** The position whose destroy speed is being asked, if known (NeoForge passes it to {@code BreakSpeed}). */
    ThreadLocal<net.minecraft.core.BlockPos> BREAK_POS = new ThreadLocal<>();
}
