package com.wildminds.liveengine.attack.data.render;

import com.mojang.serialization.Codec;

public sealed interface RenderConfig permits BillboardRender, CubeRender, BeamRender, PixelQuadRender, ModelRender {
   Codec<RenderConfig> CODEC = Codec.STRING.<RenderConfig>dispatch("type", RenderConfig::type, key -> {
      return (com.mojang.serialization.MapCodec<? extends RenderConfig>) switch (key) {
         case "billboard" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(BillboardRender.CODEC);
         case "cube" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(CubeRender.CODEC);
         case "beam" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(BeamRender.CODEC);
         case "pixel_quad" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(PixelQuadRender.CODEC);
         case "model" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(ModelRender.CODEC);
         default -> throw new IllegalArgumentException("Unknown render type: " + key);
      };
   });

   String type();
}
