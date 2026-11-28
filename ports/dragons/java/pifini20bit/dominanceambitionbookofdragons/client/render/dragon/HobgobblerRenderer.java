package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.HobgobblerEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class HobgobblerRenderer extends FaunaRenderer<HobgobblerEntity> {
   public HobgobblerRenderer(Context context) {
      super(context, DragonType.HOBGOBBLER.getSerializedName());
   }
}
