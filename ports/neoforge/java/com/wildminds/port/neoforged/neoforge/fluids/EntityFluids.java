package com.wildminds.port.neoforged.neoforge.fluids;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Stands in for NeoForge's per-entity fluid tracking (a patch on Entity): the height of each fluid type in an
 * entity's bounding box, measured on demand like vanilla's fluid pushing does.
 */
public final class EntityFluids {
    /** Fluid type -> how far up the entity's box it reaches (blocks). */
    public static Map<FluidType, Double> heights(Entity entity) {
        Map<FluidType, Double> heights = new IdentityHashMap<>();
        AABB box = entity.getBoundingBox().deflate(0.001);
        Level level = entity.level();
        int minX = Mth.floor(box.minX), maxX = Mth.ceil(box.maxX), minY = Mth.floor(box.minY), maxY = Mth.ceil(box.maxY);
        int minZ = Mth.floor(box.minZ), maxZ = Mth.ceil(box.maxZ);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x < maxX; x++) {
            for (int y = minY; y < maxY; y++) {
                for (int z = minZ; z < maxZ; z++) {
                    pos.set(x, y, z);
                    FluidState fluid = level.getFluidState(pos);
                    if (fluid.isEmpty()) continue;
                    double top = y + fluid.getHeight(level, pos);
                    if (top >= box.minY) heights.merge(fluid.getFluidType(), top - box.minY, Math::max);
                }
            }
        }
        return heights;
    }

    public static double height(Entity entity, FluidType type) {
        return heights(entity).getOrDefault(type, 0.0);
    }

    public static FluidType maxHeightType(Entity entity) {
        FluidType best = com.wildminds.port.neoforged.neoforge.common.NeoForgeMod.EMPTY_TYPE.value();
        double max = 0;
        for (var e : heights(entity).entrySet()) {
            if (e.getValue() > max) { max = e.getValue(); best = e.getKey(); }
        }
        return best;
    }

    public static boolean matching(Entity entity, InFluidPredicate<Entity> predicate) {
        for (var e : heights(entity).entrySet()) {
            if (predicate.test(entity, e.getKey(), e.getValue())) return true;
        }
        return false;
    }

    @Nullable
    public static FluidType eyeType(Entity entity) {
        BlockPos eye = BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ());
        FluidState fluid = entity.level().getFluidState(eye);
        if (fluid.isEmpty() || eye.getY() + fluid.getHeight(entity.level(), eye) <= entity.getEyeY()) return null;
        return fluid.getFluidType();
    }

    private EntityFluids() {}
}
