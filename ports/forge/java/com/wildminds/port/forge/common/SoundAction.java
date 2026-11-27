package com.wildminds.port.forge.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Forge's SoundAction: a named sound slot of a fluid type (bucket fill, empty...). */
public final class SoundAction {
    private static final Map<String, SoundAction> ACTIONS = new ConcurrentHashMap<>();
    private final String name;

    private SoundAction(String name) {
        this.name = name;
    }

    public static SoundAction get(String name) {
        return ACTIONS.computeIfAbsent(name, SoundAction::new);
    }

    public String name() {
        return this.name;
    }

    @Override
    public String toString() {
        return "SoundAction[" + this.name + "]";
    }
}
