package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.SkrillEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class SkrillRenderer extends FaunaRenderer<SkrillEntity> {
   public SkrillRenderer(Context context) {
      super(context, DragonType.SKRILL.getSerializedName());
   }
}
