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

   private static final net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey<Boolean> HOOLIGAN =
      net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey.create(() -> "dominanceambitionbookofdragons:hooligan");

   @Override
   public void extractRenderState(WanderingTrader entity, net.minecraft.client.renderer.entity.state.VillagerRenderState state, float partialTick) {
      super.extractRenderState(entity, state, partialTick);
      state.setData(HOOLIGAN, entity instanceof HooliganDrifterEntity);
   }

   @Override
   public Identifier getTextureLocation(net.minecraft.client.renderer.entity.state.VillagerRenderState state) {
      return Boolean.TRUE.equals(state.getData(HOOLIGAN)) ? TEXTURE : super.getTextureLocation(state);
   }
}
