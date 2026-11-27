package com.wildminds.port.forge.eventbus.api;

import java.lang.reflect.Type;

public class GenericEvent<T> extends Event {
    private final Class<T> type;

    public GenericEvent(Class<T> type) {
        this.type = type;
    }

    public Type getGenericType() {
        return this.type;
    }
}
