package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.wildminds.port.neoforged.compat.DamageHooks;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.common.damagesource.DamageContainer;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingFallEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.MobEffectEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge's LivingEntity patch, for the events Tinkers' Construct listens to. The damage pipeline is simplified:
 * one container per {@code hurtServer} call, {@code LivingIncomingDamageEvent} before vanilla's handling,
 * {@code LivingDamageEvent.Pre} after armor and enchantments and {@code Post} once damage was inflicted.
 * Where an event changes arguments the method is called again with them, skipping that event.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityEventsMixin implements DamageHooks {
    @Shadow protected boolean dead;
    @Shadow protected int lastHurtByPlayerMemoryTime;

    @Unique private final Deque<DamageContainer> neoport$damage = new ArrayDeque<>();
    @Unique private boolean neoport$hurtAgain;
    @Unique private boolean neoport$inflicted;
    @Unique private boolean neoport$knockAgain;
    @Unique private boolean neoport$fallAgain;

    @Unique
    private LivingEntity neoport$self() {
        return (LivingEntity) (Object) this;
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void neoport$incomingDamage(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (neoport$hurtAgain) {
            neoport$hurtAgain = false;
            return;
        }
        LivingEntity self = neoport$self();
        if (self.isInvulnerableTo(level, source) || self.isDeadOrDying()
                || source.is(DamageTypeTags.IS_FIRE) && self.hasEffect(MobEffects.FIRE_RESISTANCE)) return;
        DamageContainer container = new DamageContainer(source, amount);
        neoport$damage.push(container);
        boolean inflictedBefore = neoport$inflicted;
        neoport$inflicted = false;
        try {
            if (NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(self, container)).isCanceled()) {
                cir.setReturnValue(false);
                return;
            }
            neoport$hurtAgain = true;
            boolean result;
            try {
                result = self.hurtServer(level, source, container.getNewDamage());
            } finally {
                neoport$hurtAgain = false;
            }
            if (neoport$inflicted) NeoForge.EVENT_BUS.post(new LivingDamageEvent.Post(self, container));
            cir.setReturnValue(result);
        } finally {
            neoport$inflicted = inflictedBefore;
            neoport$damage.pop();
        }
    }

    @Override
    public float neoport$damagePre(DamageSource source, float damage) {
        DamageContainer container = neoport$damage.peek();
        if (container == null) return damage;
        container.setNewDamage(Math.max(0, damage));
        NeoForge.EVENT_BUS.post(new LivingDamageEvent.Pre(neoport$self(), container));
        container.captureInflictedDamage();
        neoport$inflicted = true;
        return container.getNewDamage();
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float neoport$damagePreHook(float damage, ServerLevel level, DamageSource source, float original) {
        return neoport$damagePre(source, damage);
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void neoport$death(DamageSource source, CallbackInfo ci) {
        LivingEntity self = neoport$self();
        // ServerPlayer posts it itself, before its own handling
        if (self instanceof ServerPlayer || self.isRemoved() || dead) return;
        if (NeoForge.EVENT_BUS.post(new LivingDeathEvent(self, source)).isCanceled()) ci.cancel();
    }

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void neoport$captureDrops(ServerLevel level, DamageSource source, CallbackInfo ci) {
        neoport$self().captureDrops(new ArrayList<>());
    }

    @Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
    private void neoport$drops(ServerLevel level, DamageSource source, CallbackInfo ci) {
        LivingEntity self = neoport$self();
        Collection<ItemEntity> drops = self.captureDrops(null);
        if (drops == null) return;
        if (!NeoForge.EVENT_BUS.post(new LivingDropsEvent(self, source, drops, lastHurtByPlayerMemoryTime > 0)).isCanceled()) {
            drops.forEach(level::addFreshEntity);
        }
    }

    @Inject(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V", at = @At("HEAD"), cancellable = true)
    private void neoport$knockback(double power, double xd, double zd, DamageSource source, float f, boolean b, CallbackInfo ci) {
        if (neoport$knockAgain) {
            neoport$knockAgain = false;
            return;
        }
        LivingKnockBackEvent event = NeoForge.EVENT_BUS.post(new LivingKnockBackEvent(neoport$self(), (float) power, xd, zd));
        if (event.isCanceled()) {
            ci.cancel();
        } else if (event.getStrength() != (float) power || event.getRatioX() != xd || event.getRatioZ() != zd) {
            ci.cancel();
            neoport$knockAgain = true;
            try {
                neoport$self().knockback(event.getStrength(), event.getRatioX(), event.getRatioZ(), source, f, b);
            } finally {
                neoport$knockAgain = false;
            }
        }
    }

    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void neoport$fall(double distance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (neoport$fallAgain) {
            neoport$fallAgain = false;
            return;
        }
        LivingFallEvent event = NeoForge.EVENT_BUS.post(new LivingFallEvent(neoport$self(), distance, multiplier));
        if (event.isCanceled()) {
            cir.setReturnValue(false);
        } else if (event.getDistance() != distance || event.getDamageMultiplier() != multiplier) {
            neoport$fallAgain = true;
            try {
                cir.setReturnValue(neoport$self().causeFallDamage(event.getDistance(), event.getDamageMultiplier(), source));
            } finally {
                neoport$fallAgain = false;
            }
        }
    }

    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void neoport$jump(CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(neoport$self()));
    }

    @Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true)
    private void neoport$visibility(@Nullable Entity looking, CallbackInfoReturnable<Double> cir) {
        LivingEvent.LivingVisibilityEvent event = NeoForge.EVENT_BUS.post(new LivingEvent.LivingVisibilityEvent(neoport$self(), looking, cir.getReturnValueD()));
        cir.setReturnValue(Math.max(event.getVisibilityModifier(), 0));
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void neoport$effectAdded(MobEffectInstance effect, @Nullable Entity source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = neoport$self();
        if (!NeoForge.EVENT_BUS.post(new MobEffectEvent.Applicable(self, effect, source)).getApplicationResult()) {
            cir.setReturnValue(false);
            return;
        }
        NeoForge.EVENT_BUS.post(new MobEffectEvent.Added(self, self.getEffect(effect.getEffect()), effect, source));
    }
}
