package com.wildminds.port.forge.event.entity.living;

import com.wildminds.port.forge.eventbus.api.Cancelable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

@Cancelable
public class LivingHurtEvent extends LivingEvent {
    private final DamageSource source;
    private float amount;

    public LivingHurtEvent(LivingEntity entity, DamageSource source, float amount) {
        super(entity);
        this.source = source;
        this.amount = amount;
    }

    public DamageSource getSource() { return this.source; }
    public float getAmount() { return this.amount; }
    public void setAmount(float amount) { this.amount = amount; }
}
