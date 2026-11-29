package com.wildminds.liveengine.attack.client.render;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** The attacks' render types on 26.2 (1.20.1's additive emissive type is vanilla's emissive translucent one here). */
public final class AttackRenderTypes {
   private AttackRenderTypes() {
   }

   public static RenderType additiveEmissive(Identifier texture) {
      return RenderTypes.entityTranslucentEmissive(texture);
   }
}
