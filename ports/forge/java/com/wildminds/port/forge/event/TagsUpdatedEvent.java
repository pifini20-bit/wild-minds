package com.wildminds.port.forge.event;

import com.wildminds.port.forge.eventbus.api.Event;
import net.minecraft.core.RegistryAccess;

public class TagsUpdatedEvent extends Event {
    public enum UpdateCause { SERVER_DATA_LOAD, CLIENT_PACKET_RECEIVED }
    private final RegistryAccess registries;
    private final UpdateCause cause;

    public TagsUpdatedEvent(RegistryAccess registries, boolean fromClientPacket) {
        this.registries = registries;
        this.cause = fromClientPacket ? UpdateCause.CLIENT_PACKET_RECEIVED : UpdateCause.SERVER_DATA_LOAD;
    }

    public RegistryAccess getRegistryAccess() { return this.registries; }
    public UpdateCause getUpdateCause() { return this.cause; }
    public boolean shouldUpdateStaticData() { return true; }
}
