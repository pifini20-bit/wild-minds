package com.wildminds.port.neoforged.neoforge.network;

import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

/** NeoForge's {@code openMenu(provider, extraDataWriter)} on Fabric: the written data travels as the menu's opening data. */
public record ExtraDataMenuProvider(MenuProvider provider, @Nullable Consumer<RegistryFriendlyByteBuf> writer) implements ExtendedMenuProvider<byte[]> {
    @Override
    public byte[] getScreenOpeningData(ServerPlayer player) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
        if (writer != null) writer.accept(buf);
        byte[] bytes = new byte[buf.readableBytes()];
        buf.readBytes(bytes);
        return bytes;
    }

    @Override
    public Component getDisplayName() {
        return provider.getDisplayName();
    }

    @Override
    @Nullable
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
        return provider.createMenu(windowId, inventory, player);
    }
}
