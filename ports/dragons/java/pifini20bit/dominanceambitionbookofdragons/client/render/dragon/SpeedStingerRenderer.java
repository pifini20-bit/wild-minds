package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.SpeedStingerEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class SpeedStingerRenderer extends FaunaRenderer<SpeedStingerEntity> {
   public SpeedStingerRenderer(Context context) {
      super(context, DragonType.SPEED_STINGER.getSerializedName());
   }
}
