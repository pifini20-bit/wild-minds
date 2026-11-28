/*
 * Copyright (c) Forge Development LLC and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.common;

import com.wildminds.port.neoforged.bus.api.BusBuilder;
import com.wildminds.port.neoforged.bus.api.IEventBus;
import com.wildminds.port.neoforged.fml.event.IModBusEvent;

public class NeoForge {
    /**
     * The NeoForge event bus, used for most events.
     * Also known as the "game" bus.
     */
    public static final IEventBus EVENT_BUS = BusBuilder.builder().startShutdown().classChecker(eventType -> {
        if (IModBusEvent.class.isAssignableFrom(eventType)) {
            throw new IllegalArgumentException("IModBusEvent events are not allowed on the common NeoForge bus! Use a mod bus instead.");
        }
    }).build();
}
