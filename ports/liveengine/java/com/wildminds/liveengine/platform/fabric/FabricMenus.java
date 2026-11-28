package com.wildminds.liveengine.platform.fabric;

import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import com.wildminds.liveengine.platform.registry.MenuFactory;

/** Menus whose opening carries extra data (Forge's {@code openScreen} with a buffer): Fabric's extended menus, the data as bytes. */
final class FabricMenus implements MenuFactory {
   @Override
   public <T extends AbstractContainerMenu> MenuType<T> type(MenuFactory.Constructor<T> constructor) {
      return new ExtendedMenuType<T, byte[]>(
         (id, inventory, data) -> constructor.create(id, inventory, new FriendlyByteBuf(Unpooled.wrappedBuffer(data))), ByteBufCodecs.BYTE_ARRAY);
   }

   @Override
   public void open(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> extraData) {
      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
      extraData.accept(buf);
      byte[] data = new byte[buf.readableBytes()];
      buf.readBytes(data);
      player.openMenu(new ExtendedMenuProvider<byte[]>() {
         @Override
         public byte[] getScreenOpeningData(ServerPlayer target) {
            return data;
         }

         @Override
         public Component getDisplayName() {
            return provider.getDisplayName();
         }

         @Override
         public AbstractContainerMenu createMenu(int id, Inventory inventory, Player opener) {
            return provider.createMenu(id, inventory, opener);
         }
      });
   }
}
