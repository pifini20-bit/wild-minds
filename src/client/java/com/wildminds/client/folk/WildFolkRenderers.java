package com.wildminds.client.folk;

import com.wildminds.folk.WildFolk;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.player.PlayerModelType;
import com.mojang.blaze3d.vertex.PoseStack;

/**
 * The Wild Folk's renderer: it keeps two, a slim-armed body and a wide-armed one, and draws each of the folk with the one
 * that suits the skin it wears (Wild Minds' own are slim; a real player's may be either), as the game does for players.
 */
public final class WildFolkRenderers extends EntityRenderer<WildFolk, AvatarRenderState> {
   private final WildFolkRenderer slim;
   private final WildFolkRenderer wide;

   public WildFolkRenderers(EntityRendererProvider.Context context) {
      super(context);
      this.slim = new WildFolkRenderer(context, true);
      this.wide = new WildFolkRenderer(context, false);
   }

   private WildFolkRenderer by(AvatarRenderState state) {
      return state.skin != null && state.skin.model() == PlayerModelType.WIDE ? this.wide : this.slim;
   }

   @Override
   public AvatarRenderState createRenderState() {
      return new AvatarRenderState();
   }

   @Override
   public void extractRenderState(WildFolk folk, AvatarRenderState state, float partialTicks) {
      // (the skin first, to know which body: then that body fills in the rest)
      PlayerModelType model = Skins.of(folk).model();
      (model == PlayerModelType.WIDE ? this.wide : this.slim).extractRenderState(folk, state, partialTicks);
   }

   @Override
   public void submit(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
      this.by(state).submit(state, poseStack, collector, camera);
   }
}
