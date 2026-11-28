package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.NightfuryEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class NightfuryRenderer extends FaunaRenderer<NightfuryEntity> {
   public NightfuryRenderer(Context context) {
      super(context, DragonType.NIGHTFURY.getSerializedName());
   }
}
