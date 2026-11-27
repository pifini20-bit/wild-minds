/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.data.event;

import com.wildminds.port.neoforged.bus.api.Event;
import com.wildminds.port.neoforged.fml.event.IModBusEvent;

/**
 * NeoForge's data generation event. Data generation isn't ported (the mods ship the data it generated), so this is
 * never posted; the class stays so the mods' listener registrations compile.
 */
public abstract class GatherDataEvent extends Event implements IModBusEvent {
    public static class Server extends GatherDataEvent {}

    public static class Client extends GatherDataEvent {}
}
