package com.wildminds.port.forge.eventbus.api;

import java.util.function.Consumer;

/** Forge's IEventBus. See {@link EventBus}. */
public interface IEventBus {
    void register(Object target);

    <T extends Event> void addListener(Consumer<T> consumer);

    <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer);

    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Consumer<T> consumer);

    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClass, Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClass, EventPriority priority, Consumer<T> consumer);

    void unregister(Object target);

    /** @return whether the event was canceled */
    boolean post(Event event);
}
