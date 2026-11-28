package com.wildminds.port.neoforged.compat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 26.1's ShapeRenderer#renderShape (removed in 26.2): a shape's edges as line vertices. */
public final class ShapeRenderer {
    public static void renderShape(PoseStack poseStack, VertexConsumer consumer, VoxelShape shape, double x, double y, double z, int color, float alpha) {
        PoseStack.Pose pose = poseStack.last();
        int argb = ((int) (alpha * 255) & 255) << 24 | (color & 0xFFFFFF);
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            float dx = (float) (x2 - x1), dy = (float) (y2 - y1), dz = (float) (z2 - z1);
            float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            if (len == 0) return;
            dx /= len; dy /= len; dz /= len;
            consumer.addVertex(pose, (float) (x1 + x), (float) (y1 + y), (float) (z1 + z)).setColor(argb).setNormal(pose, dx, dy, dz).setLineWidth(2.0F);
            consumer.addVertex(pose, (float) (x2 + x), (float) (y2 + y), (float) (z2 + z)).setColor(argb).setNormal(pose, dx, dy, dz).setLineWidth(2.0F);
        });
    }

    private ShapeRenderer() {}
}
