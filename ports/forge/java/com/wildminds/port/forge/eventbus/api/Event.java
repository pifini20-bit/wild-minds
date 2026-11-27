package com.wildminds.port.forge.eventbus.api;

/** Forge's Event: cancellation (for {@link Cancelable} events) and a result. */
public class Event {
    public enum Result { DENY, DEFAULT, ALLOW }

    private boolean canceled;
    private Result result = Result.DEFAULT;

    public boolean isCancelable() {
        return getClass().isAnnotationPresent(Cancelable.class) || isCancelableInHierarchy(getClass());
    }

    private static boolean isCancelableInHierarchy(Class<?> c) {
        for (Class<?> k = c; k != null && k != Event.class; k = k.getSuperclass()) {
            if (k.isAnnotationPresent(Cancelable.class)) return true;
        }
        return false;
    }

    public boolean isCanceled() {
        return this.canceled;
    }

    public void setCanceled(boolean cancel) {
        if (cancel && !isCancelable()) throw new UnsupportedOperationException("Not cancelable: " + getClass().getName());
        this.canceled = cancel;
    }

    public boolean hasResult() {
        return true;
    }

    public Result getResult() {
        return this.result;
    }

    public void setResult(Result result) {
        this.result = result;
    }
}
