package com.wildminds.liveengine.mixin.fabric;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.wildminds.liveengine.platform.fabric.RegistrationIds;

/** A block made by a Live Engine registrar gets its id on its properties when the game first asks (see RegistrationIds). */
@Mixin(BlockBehaviour.Properties.class)
public abstract class BlockPropertiesIdMixin {
   @Shadow
   private ResourceKey<Block> id;

   @Inject(method = {"effectiveDrops", "effectiveDescriptionId"}, at = @At("HEAD"), require = 1)
   private void liveengine$id(CallbackInfoReturnable<?> cir) {
      if (this.id == null) {
         ResourceKey<Block> key = RegistrationIds.current(Registries.BLOCK);
         if (key != null) {
            this.id = key;
         }
      }
   }
}
