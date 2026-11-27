package com.wildminds.port.forge.eventbus.api;

import net.jodah.typetools.TypeResolver;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A small Forge-style event bus: listeners by event class (an event reaches listeners of its class and its superclasses),
 * ordered by priority, skipping canceled events unless they ask for them. Lambda listeners find their event type from the
 * lambda's generic signature, as Forge does.
 */
public class EventBus implements IEventBus {
    private record Listener(Class<?> type, EventPriority priority, boolean receiveCanceled, Consumer<Event> consumer, Object owner,
                            Class<?> generic) {}

    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    @Override
    public void register(Object target) {
        boolean statics = target instanceof Class<?>;
        Class<?> type = statics ? (Class<?>) target : target.getClass();
        for (Method m : type.getMethods()) {
            SubscribeEvent sub = m.getAnnotation(SubscribeEvent.class);
            if (sub == null || Modifier.isStatic(m.getModifiers()) != statics || m.getParameterCount() != 1) continue;
            Class<?> eventType = m.getParameterTypes()[0];
            m.setAccessible(true);
            Object instance = statics ? null : target;
            add(new Listener(eventType, sub.priority(), sub.receiveCanceled(), e -> {
                try {
                    m.invoke(instance, e);
                } catch (ReflectiveOperationException ex) {
                    throw new RuntimeException("Event listener " + m + " failed", ex.getCause() != null ? ex.getCause() : ex);
                }
            }, target, null));
        }
    }

    private void add(Listener l) {
        this.listeners.add(l);
        List<Listener> sorted = new ArrayList<>(this.listeners);
        sorted.sort(Comparator.comparing(Listener::priority));
        this.listeners.clear();
        this.listeners.addAll(sorted);
    }

    @SuppressWarnings("unchecked")
    private static Class<?> typeOf(Consumer<?> consumer) {
        Class<?> t = TypeResolver.resolveRawArgument(Consumer.class, consumer.getClass());
        if (t == TypeResolver.Unknown.class) throw new IllegalArgumentException("Cannot tell the event type of " + consumer);
        return t;
    }

    @Override
    public <T extends Event> void addListener(Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, false, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer) {
        addListener(priority, false, consumer);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Consumer<T> consumer) {
        add(new Listener(typeOf(consumer), priority, receiveCanceled, e -> consumer.accept((T) e), consumer, null));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer) {
        add(new Listener(eventType, priority, receiveCanceled, e -> consumer.accept((T) e), consumer, null));
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClass, Consumer<T> consumer) {
        addGenericListener(genericClass, EventPriority.NORMAL, consumer);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> genericClass, EventPriority priority, Consumer<T> consumer) {
        add(new Listener(typeOf(consumer), priority, false, e -> consumer.accept((T) e), consumer, genericClass));
    }

    @Override
    public void unregister(Object target) {
        this.listeners.removeIf(l -> l.owner() == target);
    }

    @Override
    public boolean post(Event event) {
        for (Listener l : this.listeners) {
            if (!l.type().isInstance(event)) continue;
            if (l.generic() != null && (!(event instanceof GenericEvent<?> g) || g.getGenericType() != l.generic())) continue;
            if (event.isCanceled() && !l.receiveCanceled()) continue;
            l.consumer().accept(event);
        }
        return event.isCanceled();
    }
}
