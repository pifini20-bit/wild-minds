package com.wildminds.port.neoforged.fml.common.asm.enumextension;

import java.util.Arrays;
import java.util.List;

/**
 * NeoForge's enum extension proxy. Fabric can't add enum constants, so a proxy resolves to an existing constant: the
 * last String parameter naming a constant (NeoForge's "fallback" convention, as in {@code ItemDisplayContext}), else
 * the enum's first constant.
 */
public final class EnumProxy<T extends Enum<T>> {
    private final Class<T> enumClass;
    private final List<Object> parameters;
    private T enumValue;

    public EnumProxy(Class<T> enumClass, Object... parameters) {
        this(enumClass, Arrays.asList(parameters));
    }

    public EnumProxy(Class<T> enumClass, List<Object> parameters) {
        this.enumClass = enumClass;
        this.parameters = parameters;
    }

    public Object getParameter(int idx) {
        return parameters.get(idx);
    }

    public T getValue() {
        if (enumValue == null) {
            T[] values = enumClass.getEnumConstants();
            T found = values[0];
            for (int i = parameters.size() - 1; i >= 0; i--) {
                if (parameters.get(i) instanceof String s) {
                    for (T v : values) {
                        if (v.name().equals(s)) { found = v; i = -1; break; }
                    }
                }
            }
            enumValue = found;
        }
        return enumValue;
    }

    public void setValue(T value) {
        this.enumValue = value;
    }
}
