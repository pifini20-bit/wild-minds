package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.GronckleEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class GronckleRenderer extends FaunaRenderer<GronckleEntity> {
   public GronckleRenderer(Context context) {
      super(context, DragonType.GRONCKLE.getSerializedName());
   }
}
