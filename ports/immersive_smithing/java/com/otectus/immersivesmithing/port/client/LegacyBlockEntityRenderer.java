package com.otectus.immersivesmithing.port.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.otectus.immersivesmithing.ImmersiveSmithing;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A 1.20.1 block entity renderer on 26.2 (Immersive Smithing port): extraction keeps the block entity and the partial tick,
 * and submission runs the old {@link #render} against {@link LegacyBuffers} and {@link LegacyItems}. A failure is logged
 * once and the station is simply not drawn (the dispatcher would rethrow it as a crash).
 */
public abstract class LegacyBlockEntityRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, LegacyBlockEntityRenderer.State<T>> {
    public static final class State<T> extends BlockEntityRenderState {
        public T blockEntity;
        public float partialTick;
    }

    private boolean failed;

    @Override
    public State<T> createRenderState() {
        return new State<>();
    }

    @Override
    public void extractRenderState(T be, State<T> state, float partialTick, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, crumbling);
        state.blockEntity = be;
        state.partialTick = partialTick;
    }

    @Override
    public void submit(State<T> state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.blockEntity == null) return;
        LegacyBuffers buffers = new LegacyBuffers();
        LegacyItems.begin(collector);
        try {
            render(state.blockEntity, state.partialTick, pose, buffers, state.lightCoords, OverlayTexture.NO_OVERLAY);
            buffers.flush(collector);
        } catch (RuntimeException e) {
            if (!this.failed) {
                this.failed = true;
                ImmersiveSmithing.LOGGER.error("Immersive Smithing: {} failed and is not drawn", getClass().getSimpleName(), e);
            }
        } finally {
            LegacyItems.end();
        }
    }

    /** 1.20.1's {@code BlockEntityRenderer.render}. */
    public abstract void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay);
}
