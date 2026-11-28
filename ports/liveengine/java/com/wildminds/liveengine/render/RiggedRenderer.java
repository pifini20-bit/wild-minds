package com.wildminds.liveengine.render;

import java.util.List;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.RiggedBody;

public abstract class RiggedRenderer<T extends Entity & RiggedBody> extends SkeletonRenderer<T> {
   private final Matrix4f modelToWorld = new Matrix4f();

   protected RiggedRenderer(Context context) {
      super(context, List.of());
   }

   @Override
   protected void renderRecursively(RenderContext<T> context, Bone bone, boolean isReRender) {
      Skeleton model = context.skeleton();
      if (!isReRender && model.getTopLevelBones().get(0) == bone) {
         this.modelToWorld.set(this.entityRenderTranslations).invert().mul(context.poseStack().last().pose());
         FaunaProceduralAnimator.poseRigOnly(context.animatable(), model, context.partialTick(), this.modelToWorld);
      }

      super.renderRecursively(context, bone, isReRender);
   }
}
