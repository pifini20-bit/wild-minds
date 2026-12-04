package pifini20bit.dominanceambitionbookofdragons.client.render.projectile;

import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

public class SimpleProjectileRenderer extends ArrowRenderer<AbstractArrow, net.minecraft.client.renderer.entity.state.ArrowRenderState> {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/entity/nadder_spike.png");

   public SimpleProjectileRenderer(Context pContext) {
      super(pContext);
   }

   @Override
   protected Identifier getTextureLocation(net.minecraft.client.renderer.entity.state.ArrowRenderState state) {
      return TEXTURE;
   }

   @Override
   public net.minecraft.client.renderer.entity.state.ArrowRenderState createRenderState() {
      return new net.minecraft.client.renderer.entity.state.ArrowRenderState();
   }
}
