package com.otectus.immersivesmithing.port.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.20.1's {@code ItemRenderer.renderStatic} and {@code ModelBlockRenderer.renderModel} for the ported renderers: items are
 * submitted to the collector of the renderer being run; block models are written quad by quad into a legacy buffer.
 */
public final class LegacyItems {
    private static final ThreadLocal<SubmitNodeCollector> COLLECTOR = new ThreadLocal<>();
    private static final ThreadLocal<ItemStackRenderState> STATE = ThreadLocal.withInitial(ItemStackRenderState::new);

    static void begin(SubmitNodeCollector collector) {
        COLLECTOR.set(collector);
    }

    static void end() {
        COLLECTOR.remove();
    }

    /** {@code itemRenderer.renderStatic(stack, context, light, overlay, pose, buffers, level, seed)}. */
    public static void renderStatic(ItemStack stack, ItemDisplayContext context, int light, int overlay, PoseStack pose,
                                    MultiBufferSource buffers, Level level, int seed) {
        SubmitNodeCollector collector = COLLECTOR.get();
        if (collector == null || stack.isEmpty()) return;
        ItemStackRenderState state = STATE.get();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, context, level, null, seed);
        state.submit(pose, collector, light, overlay, 0);
    }

    /** {@code renderModel(pose, consumer, state, model, r, g, b, light, overlay)}: every quad, tinted by the colour. */
    public static void renderModel(PoseStack.Pose pose, VertexConsumer consumer, BlockStateModel model, float r, float g, float b,
                                   int light, int overlay) {
        if (model == null) return;
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(42L), parts);
        QuadInstance instance = new QuadInstance();
        instance.setColor(0xFF000000 | Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255));
        instance.setLightCoords(light);
        instance.setOverlayCoords(overlay);
        for (BlockStateModelPart part : parts) {
            for (Direction d : Direction.values()) {
                for (BakedQuad quad : part.getQuads(d)) consumer.putBakedQuad(pose, quad, instance);
            }
            for (BakedQuad quad : part.getQuads(null)) consumer.putBakedQuad(pose, quad, instance);
        }
    }

    private LegacyItems() {}
}
