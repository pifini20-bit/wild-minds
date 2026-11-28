package com.wildminds.liveengine.platform.forge;

import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import com.wildminds.port.forge.common.extensions.IForgeMenuType;
import com.wildminds.port.forge.network.NetworkHooks;
import com.wildminds.liveengine.platform.registry.MenuFactory;

final class ForgeMenus implements MenuFactory {
   @Override
   public <T extends AbstractContainerMenu> MenuType<T> type(MenuFactory.Constructor<T> constructor) {
      return IForgeMenuType.create(constructor::create);
   }

   @Override
   public void open(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> extraData) {
      NetworkHooks.openScreen(player, provider, extraData);
   }
}
