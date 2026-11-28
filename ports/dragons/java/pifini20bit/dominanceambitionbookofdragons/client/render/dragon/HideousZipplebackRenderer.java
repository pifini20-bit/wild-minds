package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.HideousZipplebackEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class HideousZipplebackRenderer extends FaunaRenderer<HideousZipplebackEntity> {
   public HideousZipplebackRenderer(Context context) {
      super(context, DragonType.HIDEOUS_ZIPPLEBACK.getSerializedName());
   }
}
