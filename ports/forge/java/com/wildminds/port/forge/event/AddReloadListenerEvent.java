package com.wildminds.port.forge.event;

import com.wildminds.port.forge.common.crafting.conditions.ICondition;
import com.wildminds.port.forge.eventbus.api.Event;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.packs.resources.PreparableReloadListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's AddReloadListenerEvent. On Fabric listeners are registered once at startup, so the port posts this once and
 * registers what was added with Fabric's resource loader (see ForgePortBootstrap).
 */
public class AddReloadListenerEvent extends Event {
    private final List<PreparableReloadListener> listeners = new ArrayList<>();

    public void addListener(PreparableReloadListener listener) {
        this.listeners.add(listener);
    }

    public List<PreparableReloadListener> getListeners() {
        return this.listeners;
    }

    public ICondition.IContext getConditionContext() {
        return ICondition.IContext.TAGS_INVALID;
    }

    public RegistryAccess getRegistryAccess() {
        return RegistryAccess.EMPTY;
    }
}
