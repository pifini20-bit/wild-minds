package com.wildminds.liveengine.render.layer;

import java.util.Set;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.render.FaunaLayer;
import com.wildminds.liveengine.render.ModelAssets;
import com.wildminds.liveengine.render.RenderContext;

public class WingMembraneLayer<T extends FaunaBase> implements FaunaLayer<T>, BoneAudience {
   private static final String CANVAS = "canvas";

   static boolean isCanvas(String name) {
      int n = name.length() - "canvas".length();

      for (int i = 0; i <= n; i++) {
         if (name.regionMatches(true, i, "canvas", 0, "canvas".length())) {
            return true;
         }
      }

      return false;
   }

   static boolean drawsOwnMembranes(RenderContext<?> context) {
      Skeleton skeleton = context.skeleton();
      Model compiled = skeleton == null ? null : ModelAssets.modelOf(skeleton.rig());
      return compiled != null && compiled.rangeCount(3) > 0;
   }

   @Override
   public void preRender(RenderContext<T> context) {
      Skeleton model = context.skeleton();
      if (model != null && drawsOwnMembranes(context)) {
         for (String name : BoneNames.matching(model, "canvas", WingMembraneLayer::isCanvas)) {
            Bone bone = model.getBoneOrNull(name);
            if (bone != null && !bone.isHidden()) {
               bone.setHidden(true);
            }
         }
      }
   }

   @Override
   public void wantedBones(RenderContext<?> context, Set<String> into) {
   }

   @Override
   public void renderForBone(RenderContext<T> context, Bone bone) {
   }

   @Override
   public void render(RenderContext<T> context) {
   }
}
