package com.wildminds.client.guardian;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** What the guardian's model needs of it in a frame: its pose's animations, whether it sleeps, how bright its eyes are. */
public class RuinGuardianRenderState extends LivingEntityRenderState {
   public final AnimationState wakeState = new AnimationState();
   public final AnimationState attackState = new AnimationState();
   public final AnimationState deathState = new AnimationState();
   public boolean dormant;
   public boolean waking;
   public float eyes;
   public float core;
}
