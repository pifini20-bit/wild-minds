package com.wildminds.port.neoforged.compat;

import java.util.Collection;
import net.minecraft.core.NonNullList;

/** NeoForge's NonNullList#copyOf (added by its patch). */
public final class Lists {
    public static <E> NonNullList<E> nonNullCopyOf(Collection<? extends E> elements) {
        NonNullList<E> list = NonNullList.create();
        list.addAll(elements);
        return list;
    }

    private Lists() {}
}
