package com.wildminds.client.guardian;

import com.wildminds.guardian.RuinGuardian;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Draws the ruin guardian: its stone, and the violet of its eyes and chest rune, which kindles as it wakes. */
public class RuinGuardianRenderer extends MobRenderer<RuinGuardian, RuinGuardianRenderState, RuinGuardianModel> {
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("wildminds", "textures/entity/ruin_guardian/ruin_guardian.png");
   private static final Identifier GLOW = Identifier.fromNamespaceAndPath("wildminds", "textures/entity/ruin_guardian/ruin_guardian_glow.png");

   public RuinGuardianRenderer(EntityRendererProvider.Context context) {
      super(context, new RuinGuardianModel(context.bakeLayer(RuinGuardianModel.LAYER)), 0.9F);
      this.addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, (state, age) -> state.eyes, new RuinGuardianModel(context.bakeLayer(RuinGuardianModel.LAYER)),
         RenderTypes::eyes, true));
   }

   @Override
   public Identifier getTextureLocation(RuinGuardianRenderState state) {
      return TEXTURE;
   }

   @Override
   public RuinGuardianRenderState createRenderState() {
      return new RuinGuardianRenderState();
   }

   @Override
   public void extractRenderState(RuinGuardian g, RuinGuardianRenderState state, float partialTicks) {
      super.extractRenderState(g, state, partialTicks);
      state.wakeState.copyFrom(g.wakeState);
      state.attackState.copyFrom(g.attackState);
      state.deathState.copyFrom(g.deathState);
      state.dormant = g.isDormant();
      state.waking = g.wakeTicks > 0;
      // (asleep, a faint ember in the eyes; rising, they kindle; awake, alight; falling, they go out)
      float eyes = state.dormant ? 0.12F : state.waking ? 1.0F - (g.wakeTicks - partialTicks) / RuinGuardian.WAKE_TICKS : 1.0F;
      if (g.isDeadOrDying()) {
         // (the death blow: the eyes flicker; then they dim, and are out by the time it lies face down)
         float t = g.deathTime + partialTicks;
         eyes = t < 6.0F ? ((int)t % 2 == 0 ? 1.0F : 0.3F) : Math.max(0.0F, 0.8F * (1.0F - (t - 6.0F) / 16.0F));
         // (it falls by its own motion, not the game's sideways topple, and as stone, not flushed red)
         state.deathTime = 0.0F;
         state.hasRedOverlay = false;
         state.eyes = eyes;
         return;
      }

      state.eyes = Math.max(0.12F, Math.min(1.0F, eyes));
   }
}
