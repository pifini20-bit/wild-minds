package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.DeadlynadderEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class DeadlyNadderRenderer extends FaunaRenderer<DeadlynadderEntity> {
   public DeadlyNadderRenderer(Context context) {
      super(context, DragonType.DEADLY_NADDER.getSerializedName());
   }
}
