package com.wildminds.liveengine.attack.client.render.builtin;

import com.wildminds.liveengine.attack.client.render.QuadSink;
import com.wildminds.liveengine.attack.client.render.RenderInput;
import com.wildminds.liveengine.attack.client.render.RenderStrategy;
import com.wildminds.liveengine.render.vfx.LightningBoltRenderer;

public class BeamStrategy implements RenderStrategy {
   public static final BeamStrategy INSTANCE = new BeamStrategy();

   @Override
   public void emit(QuadSink sink, RenderInput in) {
      if (in.beamStart() != null && in.beamEnd() != null) {
         sink.poseStack().pushPose();
         LightningBoltRenderer.renderLightningTargeting(
            in.entityUUID(),
            sink.poseStack(),
            sink.multiBufferSource(),
            in.beamStart(),
            in.beamEnd(),
            in.beamEnd(),
            in.beamInnerColor(),
            in.beamOuterColor(),
            in.gameTime()
         );
         sink.poseStack().popPose();
      }
   }
}
