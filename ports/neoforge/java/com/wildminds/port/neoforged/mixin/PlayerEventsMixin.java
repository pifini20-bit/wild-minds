package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wildminds.port.neoforged.compat.DamageHooks;
import com.wildminds.port.neoforged.neoforge.common.CommonHooks;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's Player patch: damage (Player overrides actuallyHurt), break speed and critical hits. */
@Mixin(Player.class)
public abstract class PlayerEventsMixin {
    @Unique @Nullable private CriticalHitEvent neoport$crit;

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float neoport$damagePre(float damage, ServerLevel level, DamageSource source, float original) {
        return ((DamageHooks) this).neoport$damagePre(source, damage);
    }

    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void neoport$breakSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        PlayerEvent.BreakSpeed event = NeoForge.EVENT_BUS.post(new PlayerEvent.BreakSpeed((Player) (Object) this, state, cir.getReturnValueF(), DamageHooks.BREAK_POS.get()));
        cir.setReturnValue(event.isCanceled() ? 0 : Math.max(0, event.getNewSpeed()));
    }

    /** NeoForge's {@code CommonHooks.onPlayerAttackTarget}: the attack event, then the held item's own attack (Tinkers' tools attack this way). */
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void neoport$attackTarget(Entity target, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (NeoForge.EVENT_BUS.post(new com.wildminds.port.neoforged.neoforge.event.entity.player.AttackEntityEvent(self, target)).isCanceled()) {
            ci.cancel();
            return;
        }
        net.minecraft.world.item.ItemStack stack = self.getMainHandItem();
        if (!stack.isEmpty() && stack.getItem().onLeftClickEntity(stack, self, target)) ci.cancel();
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;canCriticalAttack(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean neoport$critical(Player self, Entity target, Operation<Boolean> original) {
        boolean vanilla = original.call(self, target);
        neoport$crit = CommonHooks.fireCriticalHit(self, target, vanilla, vanilla ? 1.5F : 1.0F);
        return neoport$crit.isCriticalHit();
    }

    @ModifyConstant(method = "attack", constant = @Constant(floatValue = 1.5F))
    private float neoport$criticalMultiplier(float value) {
        return neoport$crit != null ? neoport$crit.getDamageMultiplier() : value;
    }
}
