package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import java.util.List;
import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.MonstrousnightmareEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class MonstrousNightmareRenderer extends FaunaRenderer<MonstrousnightmareEntity> {
   public MonstrousNightmareRenderer(Context context) {
      super(context, DragonType.MONSTROUS_NIGHTMARE.getSerializedName(), List.of(new NightmareImmolationLayer<>()));
   }
}
