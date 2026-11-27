package com.wildminds.port.forge.event.entity;

import com.wildminds.port.forge.eventbus.api.Event;
import net.minecraft.world.entity.Entity;

public class EntityEvent extends Event {
    private final Entity entity;

    public EntityEvent(Entity entity) {
        this.entity = entity;
    }

    public Entity getEntity() {
        return this.entity;
    }
}
