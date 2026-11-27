package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.event.tick.EntityTickEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** NeoForge's ServerLevel patch: {@code EntityTickEvent.Pre} (cancelling skips the tick) and {@code Post}. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelEventsMixin {
    @WrapOperation(method = "tickNonPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V"))
    private void neoport$entityTick(Entity entity, Operation<Void> original) {
        if (NeoForge.EVENT_BUS.post(new EntityTickEvent.Pre(entity)).isCanceled()) return;
        original.call(entity);
        NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(entity));
    }

    @WrapOperation(method = "tickPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;rideTick()V"))
    private void neoport$passengerTick(Entity entity, Operation<Void> original) {
        if (NeoForge.EVENT_BUS.post(new EntityTickEvent.Pre(entity)).isCanceled()) return;
        original.call(entity);
        NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(entity));
    }
}
