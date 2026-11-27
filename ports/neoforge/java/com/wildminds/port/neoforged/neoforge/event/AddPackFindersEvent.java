/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.event;

import com.wildminds.port.neoforged.bus.api.Event;
import com.wildminds.port.neoforged.fml.event.IModBusEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.slf4j.LoggerFactory;

/**
 * NeoForge's event for adding a mod's bundled packs. The ported mods only bundle optional compat packs; Fabric's
 * built-in packs live under {@code resourcepacks/} instead, so a requested pack is logged and not added.
 */
public class AddPackFindersEvent extends Event implements IModBusEvent {
    private final PackType packType;

    public AddPackFindersEvent(PackType packType) {
        this.packType = packType;
    }

    public PackType getPackType() {
        return packType;
    }

    public void addPackFinders(Identifier packLocation, PackType packType, Component packNameDisplay, PackSource packSource, boolean alwaysActive, Pack.Position packPosition) {
        if (packType == this.packType) {
            LoggerFactory.getLogger("NeoForgePort").info("Bundled pack {} is not added on Fabric", packLocation);
        }
    }
}
