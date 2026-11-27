package com.wildminds.port.forge.common.capabilities;

import com.wildminds.port.forge.eventbus.api.Event;

/** Forge's RegisterCapabilitiesEvent: capabilities need no registration here. */
public class RegisterCapabilitiesEvent extends Event {
    public <T> void register(Class<T> type) {
        CapabilityManager.get(type);
    }
}
