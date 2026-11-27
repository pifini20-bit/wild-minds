/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.network.event;

import com.wildminds.port.neoforged.bus.api.Event;
import com.wildminds.port.neoforged.fml.event.IModBusEvent;
import com.wildminds.port.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Posted on each ported mod's bus once, while the port loads, to register its payloads. */
public class RegisterPayloadHandlersEvent extends Event implements IModBusEvent {
    public PayloadRegistrar registrar(String version) {
        return new PayloadRegistrar(version);
    }
}
