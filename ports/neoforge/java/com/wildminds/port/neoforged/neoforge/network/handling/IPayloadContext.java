/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.network.handling;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/** NeoForge's payload handling context, reduced to what a play-phase handler uses; backed by Fabric networking. */
public interface IPayloadContext {
    /** The player who sent the payload (server bound) or the local player (client bound). */
    Player player();

    /** Answers on the connection the payload came from. */
    void reply(CustomPacketPayload payload);

    void disconnect(Component reason);

    CompletableFuture<Void> enqueueWork(Runnable task);

    <T> CompletableFuture<T> enqueueWork(Supplier<T> task);

    PacketFlow flow();
}
