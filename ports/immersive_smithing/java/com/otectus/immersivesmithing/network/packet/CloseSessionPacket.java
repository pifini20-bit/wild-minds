package com.otectus.immersivesmithing.network.packet;

import com.otectus.immersivesmithing.port.Port;
import com.otectus.immersivesmithing.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import com.otectus.immersivesmithing.port.Dist;
import com.otectus.immersivesmithing.port.DistExecutor;
import com.otectus.immersivesmithing.port.NetworkEvent;

import java.util.function.Supplier;

/** The server ended a session without a result (cancelled, walked away, tool changed...). */
public record CloseSessionPacket(int sessionId, Component reason) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(sessionId);
        Port.writeComponent(buf, reason);
    }

    public static CloseSessionPacket decode(FriendlyByteBuf buf) {
        return new CloseSessionPacket(buf.readVarInt(), Port.readComponent(buf));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.closeSession(this));
    }
}
