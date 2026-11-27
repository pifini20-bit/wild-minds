package com.wildminds.port.forge.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Forge's ToolAction: a named thing a tool can do (dig with a pickaxe, strip a log...). */
public final class ToolAction {
    private static final Map<String, ToolAction> ACTIONS = new ConcurrentHashMap<>();
    private final String name;

    private ToolAction(String name) {
        this.name = name;
    }

    public static ToolAction get(String name) {
        return ACTIONS.computeIfAbsent(name, ToolAction::new);
    }

    public static java.util.Collection<ToolAction> getActions() {
        return ACTIONS.values();
    }

    public String name() {
        return this.name;
    }

    @Override
    public String toString() {
        return "ToolAction[" + this.name + "]";
    }
}
