package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.WhisperingDeathEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class WhisperingDeathRenderer extends FaunaRenderer<WhisperingDeathEntity> {
   public WhisperingDeathRenderer(Context context) {
      super(context, DragonType.WHISPERING_DEATH.getSerializedName());
   }
}
