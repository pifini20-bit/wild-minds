package com.wildminds.mixin;

import com.wildminds.folk.Champions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No monster of the night's own spawning comes to be where a champion of the Wild Folk keeps watch (Champions). */
@Mixin(Mob.class)
public abstract class MobSpawnMixin {
   @Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
   private void wildminds$guarded(LevelAccessor level, EntitySpawnReason reason, CallbackInfoReturnable<Boolean> cir) {
      if (reason == EntitySpawnReason.NATURAL && (Object)this instanceof Enemy && Champions.guards(level, ((Mob)(Object)this).blockPosition())) {
         cir.setReturnValue(false);
      }
   }
}
