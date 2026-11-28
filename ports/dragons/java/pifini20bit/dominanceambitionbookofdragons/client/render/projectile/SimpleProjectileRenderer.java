package pifini20bit.dominanceambitionbookofdragons.client.render.projectile;

import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

public class SimpleProjectileRenderer extends ArrowRenderer<AbstractArrow> {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/entity/nadder_spike.png");

   public SimpleProjectileRenderer(Context pContext) {
      super(pContext);
   }

   public Identifier getTextureLocation(AbstractArrow pEntity) {
      return TEXTURE;
   }
}
