package com.otectus.immersivesmithing.compat.epicknights;

import net.minecraft.world.item.ItemStack;

/** Epic Knights' equipment roles; without Epic Knights (Fabric 26.2 port) every stack is OTHER. */
public final class EpicEquipment {
    public enum Role { WEAPON, RANGED, SHIELD, HORSE_ARMOR, DECORATION, OTHER }
    public static Role role(ItemStack stack) { return Role.OTHER; }
    private EpicEquipment() {}
}
