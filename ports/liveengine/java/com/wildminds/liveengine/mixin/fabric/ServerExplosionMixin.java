package com.wildminds.liveengine.mixin.fabric;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import com.wildminds.liveengine.platform.event.CommonEvents;

/** CommonEvents.EXPLOSION (Forge: ExplosionEvent.Detonate): the blocks it will break (changeable) and the entities about it. */
@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
   @Shadow
   @Final
   private ServerLevel level;

   @Shadow
   public abstract Vec3 center();

   @Shadow
   public abstract float radius();

   @ModifyExpressionValue(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ServerExplosion;calculateExplodedPositions()Ljava/util/List;"))
   private List<BlockPos> liveengine$detonate(List<BlockPos> blocks) {
      if (CommonEvents.EXPLOSION.all().length == 0) {
         return blocks;
      }
      List<BlockPos> affected = new ArrayList<>(blocks);
      double reach = this.radius() * 2.0;
      List<Entity> entities = this.level.getEntities((Entity) null, new AABB(this.center(), this.center()).inflate(reach + 1.0));
      for (CommonEvents.Detonation l : CommonEvents.EXPLOSION.all()) {
         l.onDetonate(this.level, (ServerExplosion) (Object) this, affected, entities);
      }
      return affected;
   }
}
