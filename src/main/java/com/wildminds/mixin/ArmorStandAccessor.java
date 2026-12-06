package com.wildminds.mixin;

import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** An armour stand made a marker (no size, nothing to hit): the unseen seat the Wild Folk sit on (Pastime). */
@Mixin(ArmorStand.class)
public interface ArmorStandAccessor {
   @Invoker("setMarker")
   void wildminds$setMarker(boolean marker);
}
