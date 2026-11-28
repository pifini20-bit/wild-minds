package com.wildminds.port.neoforged.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityAccess {
    @Invoker("unsetRemoved")
    void neoport$unsetRemoved();
}
