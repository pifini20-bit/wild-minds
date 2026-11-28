package com.wildminds.liveengine.mixin.fabric;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.wildminds.liveengine.platform.fabric.RegistrationIds;

/** An item made by a Live Engine registrar gets its id on its properties when the game first asks (see RegistrationIds). */
@Mixin(Item.Properties.class)
public abstract class ItemPropertiesIdMixin {
   @Shadow
   private ResourceKey<Item> id;

   @Inject(method = {"itemIdOrThrow", "effectiveDescriptionId"}, at = @At("HEAD"), require = 1)
   private void liveengine$id(CallbackInfoReturnable<?> cir) {
      if (this.id == null) {
         ResourceKey<Item> key = RegistrationIds.current(Registries.ITEM);
         if (key != null) {
            this.id = key;
         }
      }
   }
}
