package pifini20bit.dominanceambitionbookofdragons.client.render.misc;

import net.minecraft.client.renderer.entity.WanderingTraderRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.HooliganDrifterEntity;

public class HooliganDrifterRenderer extends WanderingTraderRenderer {
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/entity/hooligan_drifter.png"
   );

   public HooliganDrifterRenderer(Context pContext) {
      super(pContext);
   }

   public Identifier getTextureLocation(WanderingTrader pEntity) {
      return pEntity instanceof HooliganDrifterEntity ? TEXTURE : super.getTextureLocation(pEntity);
   }
}
