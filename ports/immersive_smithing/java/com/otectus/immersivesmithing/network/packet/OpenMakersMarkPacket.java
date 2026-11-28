package com.otectus.immersivesmithing.network.packet;

import com.otectus.immersivesmithing.port.Port;
import com.otectus.immersivesmithing.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import com.otectus.immersivesmithing.port.Dist;
import com.otectus.immersivesmithing.port.DistExecutor;
import com.otectus.immersivesmithing.port.NetworkEvent;

import java.util.function.Supplier;

/**
 * Opens the Maker's Mark screen for the piece in the given inventory slot. The stack travels along for display
 * because the inventory update may arrive a tick later; the server re-validates everything on signing.
 */
public record OpenMakersMarkPacket(int slot, ItemStack piece) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(slot);
        Port.writeItem(buf, piece);
    }

    public static OpenMakersMarkPacket decode(FriendlyByteBuf buf) {
        return new OpenMakersMarkPacket(buf.readVarInt(), Port.readItem(buf));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.openMakersMark(this));
    }
}
