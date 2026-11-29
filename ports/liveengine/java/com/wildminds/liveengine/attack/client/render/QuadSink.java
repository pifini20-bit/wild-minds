package com.wildminds.liveengine.attack.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wildminds.liveengine.compat.client.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;

public interface QuadSink {
   VertexConsumer getBuffer(RenderType var1);

   PoseStack poseStack();

   MultiBufferSource multiBufferSource();
}
