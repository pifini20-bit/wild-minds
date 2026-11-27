package com.wildminds.port.forge.common.capabilities;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/** Forge's CapabilityToken: an anonymous subclass names the capability's type. */
public abstract class CapabilityToken<T> {
    protected final String getType() {
        Type t = ((ParameterizedType) getClass().getGenericSuperclass()).getActualTypeArguments()[0];
        return t instanceof ParameterizedType p ? p.getRawType().getTypeName() : t.getTypeName();
    }
}
