package com.otectus.immersivesmithing.compat.epicknights;

import net.minecraft.world.item.ItemStack;

import java.util.Set;

/** Epic Knights has no Fabric 26.2 build, so no mod owns an external workflow here (Fabric 26.2 port). */
public final class ExternalWorkflow {
    public static Set<String> namespaces() { return Set.of(); }
    public static boolean owns(String namespace) { return false; }
    public static boolean owns(ItemStack stack) { return false; }
    public static String reason() { return "EXTERNAL_WORKFLOW: none"; }
    private ExternalWorkflow() {}
}
