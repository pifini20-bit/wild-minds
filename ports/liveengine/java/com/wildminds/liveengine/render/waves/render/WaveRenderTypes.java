package com.wildminds.liveengine.render.waves.render;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** The wake's water surface on 26.2: vanilla's translucent entity type. */
public final class WaveRenderTypes {
   private WaveRenderTypes() {
   }

   public static RenderType surface(Identifier texture) {
      return RenderTypes.entityTranslucent(texture);
   }
}
