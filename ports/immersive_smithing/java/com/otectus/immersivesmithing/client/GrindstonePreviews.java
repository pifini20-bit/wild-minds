package com.otectus.immersivesmithing.client;

import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.quality.GrindstonePreview;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.otectus.immersivesmithing.port.Dist;

import java.util.Optional;

/** Short-lived quote; never show a previous world's, station's or held item's price. */
public final class GrindstonePreviews {
    private static GrindstonePreview latest;
    private static long receivedMs;

    public static void receive(GrindstonePreview preview) {
        latest = preview;
        receivedMs = Util.getMillis();
    }

    public static Optional<GrindstonePreview> current(Level level, BlockPos pos, ItemStack held) {
        return latest != null && Util.getMillis() - receivedMs <= 1500
                && latest.matches(level.dimension().identifier(), pos, held) ? Optional.of(latest) : Optional.empty();
    }

    public static void onLogout() {
        latest = null;
    }

    private GrindstonePreviews() {}
}
