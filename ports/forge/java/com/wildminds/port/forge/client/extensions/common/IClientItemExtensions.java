package com.wildminds.port.forge.client.extensions.common;

/**
 * Forge's IClientItemExtensions (custom item renderers, arm poses, fonts). The port's client keeps what an item gives
 * here; renderers are hooked up as 26.2 special item models.
 */
public interface IClientItemExtensions {
    IClientItemExtensions DEFAULT = new IClientItemExtensions() {};

    enum FontContext { ITEM_COUNT, TOOLTIP }

    default net.minecraft.client.gui.Font getFont(net.minecraft.world.item.ItemStack stack, FontContext context) {
        return null;
    }

    static IClientItemExtensions of(net.minecraft.world.item.ItemStack stack) {
        return of(stack.getItem());
    }

    static IClientItemExtensions of(net.minecraft.world.item.Item item) {
        return ClientExtensions.item(item);
    }
}
