package com.wildminds.client.guardian;

import com.wildminds.guardian.RuinGuardian;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws the ruin guardian: its stone, and two violet lights, each a layer of its own so they kindle apart: the visor slit
 * (its eyes: the one bright accent once it is awake) and the rune at its core (asleep, an ember breathing slowly, the one
 * light on it; awake, a dull ember under the eyes, flaring as its fists land).
 */
public class RuinGuardianRenderer extends MobRenderer<RuinGuardian, RuinGuardianRenderState, RuinGuardianModel> {
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("wildminds", "textures/entity/ruin_guardian/ruin_guardian.png");
   private static final Identifier EYES = Identifier.fromNamespaceAndPath("wildminds", "textures/entity/ruin_guardian/ruin_guardian_eyes.png");
   private static final Identifier CORE = Identifier.fromNamespaceAndPath("wildminds", "textures/entity/ruin_guardian/ruin_guardian_core.png");
   /** The core's light while it is awake: a dull ember, well under the eyes', so they are the accent. */
   static final float CORE_AWAKE = 0.2F;

   public RuinGuardianRenderer(EntityRendererProvider.Context context) {
      super(context, new RuinGuardianModel(context.bakeLayer(RuinGuardianModel.LAYER)), 0.9F);
      this.addLayer(new LivingEntityEmissiveLayer<>(this, state -> EYES, (state, age) -> state.eyes, new RuinGuardianModel(context.bakeLayer(RuinGuardianModel.LAYER)),
         RenderTypes::eyes, true));
      this.addLayer(new LivingEntityEmissiveLayer<>(this, state -> CORE, (state, age) -> state.core, new RuinGuardianModel(context.bakeLayer(RuinGuardianModel.LAYER)),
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
      float age = g.tickCount + partialTicks;
      if (g.isDeadOrDying()) {
         // (the death blow: both lights flicker; then the eyes dim, out by the time it lies face down, and the core last,
         // as it crumbles)
         float t = g.deathTime + partialTicks;
         boolean flicker = t < 6.0F;
         float on = (int)t % 2 == 0 ? 1.0F : 0.3F;
         state.eyes = flicker ? on : Math.max(0.0F, 0.8F * (1.0F - (t - 6.0F) / 24.0F));
         state.core = flicker ? on * 0.6F : Math.max(0.0F, 0.35F * (1.0F - (t - 6.0F) / 30.0F));
         // (it falls by its own motion, not the game's sideways topple, and as stone, not flushed red)
         state.deathTime = 0.0F;
         state.hasRedOverlay = false;
         return;
      }

      // (asleep: a faint ember in the slit, and the core an ember breathing slowly, the one light on the statue)
      float sleeping = 0.4F + 0.35F * (0.5F + 0.5F * Mth.sin(age * (float)Math.PI * 2.0F / 60.0F));
      if (state.dormant && !state.waking) {
         state.eyes = 0.12F;
         state.core = sleeping;
      } else if (state.waking) {
         // (rising: the eyes flicker on as the head lifts (a quarter second in), then burn up to full; the core brightens
         // as it rises)
         float t = RuinGuardian.WAKE_TICKS - g.wakeTicks + partialTicks;
         state.eyes = t < 5.0F ? 0.12F : t < 10.0F ? ((int)t % 2 == 1 ? 1.0F : 0.25F) : Math.min(1.0F, 0.7F + 0.3F * (t - 10.0F) / 30.0F);
         state.core = Mth.lerp(Math.min(1.0F, t / RuinGuardian.WAKE_TICKS), sleeping, CORE_AWAKE);
      } else {
         state.eyes = 1.0F;
         state.core = CORE_AWAKE;
      }

      if (g.attackTicks > 0) {
         // (the slam: the core gathers as the fists come down, flares as they land, and fades back)
         float since = RuinGuardian.ATTACK_TICKS - g.attackTicks + partialTicks - RuinGuardian.ATTACK_HIT;
         if (since >= -3.0F && since < 0.0F) {
            state.core = Mth.lerp((since + 3.0F) / 3.0F, CORE_AWAKE, 0.75F);
         } else if (since >= 0.0F) {
            state.core = Math.max(CORE_AWAKE, 1.0F - since / 10.0F * (1.0F - CORE_AWAKE));
         }
      }
   }
}
