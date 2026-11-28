package com.wildminds.liveengine.mixin.fabric;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.wildminds.liveengine.platform.event.CommonEvents;

/** CommonEvents.ADVANCEMENT_EARNED (Forge: AdvancementEarnEvent), when a criterion completes an advancement. */
@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
   @Shadow
   private ServerPlayer player;

   @Shadow
   public abstract net.minecraft.advancements.AdvancementProgress getOrStartProgress(AdvancementHolder advancement);

   @Inject(method = "award", at = @At("RETURN"))
   private void liveengine$earned(AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> cir) {
      if (cir.getReturnValueZ() && this.getOrStartProgress(advancement).isDone()) {
         for (CommonEvents.AdvancementEarned l : CommonEvents.ADVANCEMENT_EARNED.all()) {
            l.onEarned(this.player, advancement.id());
         }
      }
   }
}
