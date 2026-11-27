package com.otectus.immersivesmithing.compat.epicknights;

import net.minecraft.world.item.ItemStack;

/** Epic Knights' loaded crossbows and the like; none without Epic Knights (Fabric 26.2 port). */
public final class LoadedEquipment {
    public static boolean hasPayload(ItemStack stack) { return false; }
    private LoadedEquipment() {}
}
