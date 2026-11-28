package com.wildminds.liveengine.render;

import net.minecraft.world.entity.Entity;
import com.wildminds.liveengine.anim.core.rig.Bone;

public interface FaunaLayer<T extends Entity> {
   default void preRender(RenderContext<T> context) {
   }

   default void render(RenderContext<T> context) {
   }

   default void renderForBone(RenderContext<T> context, Bone bone) {
   }
}
