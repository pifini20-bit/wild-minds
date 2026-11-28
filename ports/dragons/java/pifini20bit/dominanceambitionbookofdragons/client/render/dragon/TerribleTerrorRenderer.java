package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.TerribleTerrorEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class TerribleTerrorRenderer extends FaunaRenderer<TerribleTerrorEntity> {
   public TerribleTerrorRenderer(Context context) {
      super(context, DragonType.TERRIBLE_TERROR.getSerializedName());
   }
}
