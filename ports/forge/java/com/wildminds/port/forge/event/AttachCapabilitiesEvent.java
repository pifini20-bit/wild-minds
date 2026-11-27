package com.wildminds.port.forge.event;

import com.wildminds.port.forge.common.capabilities.ICapabilityProvider;
import com.wildminds.port.forge.eventbus.api.GenericEvent;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Forge's AttachCapabilitiesEvent (posted for item stacks by the port's capability lookup). */
public class AttachCapabilitiesEvent<T> extends GenericEvent<T> {
    private final T object;
    private final Map<Identifier, ICapabilityProvider> caps = new LinkedHashMap<>();
    private final java.util.List<Runnable> listeners = new java.util.ArrayList<>();

    public AttachCapabilitiesEvent(Class<T> type, T object) {
        super(type);
        this.object = object;
    }

    public T getObject() { return this.object; }
    public void addCapability(Identifier key, ICapabilityProvider cap) { this.caps.put(key, cap); }
    public Map<Identifier, ICapabilityProvider> getCapabilities() { return Collections.unmodifiableMap(this.caps); }
    public void addListener(Runnable listener) { this.listeners.add(listener); }
}
