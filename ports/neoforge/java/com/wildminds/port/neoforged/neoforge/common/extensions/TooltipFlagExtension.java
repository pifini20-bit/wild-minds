/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.common.extensions;

/// Extension methods for [net.minecraft.world.item.TooltipFlag]
public interface TooltipFlagExtension {
    /// {@return the state of the Control key (as reported by Screen) on the client, or `false` on the server}
    default boolean hasControlDown() {
        return false;
    }

    /// {@return the state of the Shift key (as reported by Screen) on the client, or `false` on the server}
    default boolean hasShiftDown() {
        return false;
    }

    /// {@return the state of the Alt key (as reported by Screen) on the client, or `false` on the server}
    default boolean hasAltDown() {
        return false;
    }
}
