package com.wildminds.port.forge.event;

import com.wildminds.port.forge.eventbus.api.Event;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.jetbrains.annotations.Nullable;

/** Posted for a joining player, or for everyone (player null) after /reload. */
public class OnDatapackSyncEvent extends Event {
    private final PlayerList playerList;
    @Nullable private final ServerPlayer player;

    public OnDatapackSyncEvent(PlayerList playerList, @Nullable ServerPlayer player) {
        this.playerList = playerList;
        this.player = player;
    }

    public PlayerList getPlayerList() { return this.playerList; }
    @Nullable public ServerPlayer getPlayer() { return this.player; }
}
