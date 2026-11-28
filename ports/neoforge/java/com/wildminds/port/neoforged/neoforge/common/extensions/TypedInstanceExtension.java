/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.common.extensions;

import net.minecraft.core.TypedInstance;

public interface TypedInstanceExtension<T> {

    private TypedInstance<T> self() {
        return (TypedInstance<T>) this;
    }
}
