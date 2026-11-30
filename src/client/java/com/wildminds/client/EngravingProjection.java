package com.wildminds.client;

import com.wildminds.smithing.EngravingAnvil;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.SimpleParticleType;
import org.joml.Quaternionf;

/** A single timed projection anchored to the engraving plate. Each layer has its own pivot. */
final class EngravingProjection extends SingleQuadParticle {
   private enum Clip { IDLE, SEAL, FRACTURE }
   private static final float TURN = (float)(2*Math.PI);
   private final Clip clip;
   private final SpriteSet frames;
   private final float initialAngle;

   static void init() {
      register(EngravingAnvil.WISP, Clip.IDLE);
      register(EngravingAnvil.SEAL, Clip.SEAL);
      register(EngravingAnvil.FRACTURE, Clip.FRACTURE);
   }
   private static void register(SimpleParticleType type, Clip clip) {
      ParticleProviderRegistry.getInstance().register(type, frames -> (particle,level,x,y,z,dx,dy,dz,random) ->
         new EngravingProjection(level,x,y,z,frames,clip,random.nextFloat()*TURN));
   }
   private EngravingProjection(ClientLevel level, double x, double y, double z, SpriteSet frames, Clip clip, float angle) {
      super(level,x,y,z,frames.first());
      this.frames = frames;
      this.clip = clip;
      initialAngle = angle;
      lifetime = switch (clip) { case IDLE -> 32; case SEAL -> 40; case FRACTURE -> 26; };
      hasPhysics = false;
      setSize(1.5f,1.3f);
   }
   @Override public void tick() { if (++age >= lifetime) remove(); }
   @Override protected Layer getLayer() { return Layer.TRANSLUCENT; }
   @Override protected int getLightCoords(float tick) { return 0xf000f0; }

   @Override public void extract(QuadParticleRenderState state, Camera camera, float tick) {
      float t = Math.min(1,(age+tick)/lifetime);
      float x0 = (float)(x-camera.position().x()), y0 = (float)(y-camera.position().y()), z0 = (float)(z-camera.position().z());
      var face = camera.rotation();
      if (clip == Clip.IDLE) {
         float angle = initialAngle + t*2.7f;
         float radius = .22f*(1-t);
         draw(state,3,face,x0+radius*cos(angle),y0+.05f+.23f*t,z0+radius*sin(angle),
            .036f,.65f*sin(t*(float)Math.PI));
         return;
      }

      boolean success = clip == Clip.SEAL;
      float opening = ease(t/.22f), release = ease((t-.58f)/.42f);
      float opacity = opening*(1-release);
      float radius = success ? .12f+.34f*opening+.16f*release : (.12f+.29f*opening)*(1-release);
      float height = y0+.045f+.14f*opening;
      if (!success) { rCol=1; gCol=.54f; bCol=.48f; }
      var plane = new Quaternionf().rotationX(-(float)Math.PI/2).rotateZ(t*(success ? 2.4f : -2.4f));
      draw(state,0,plane,x0,height,z0,radius,opacity);
      plane.rotateZ(-t*5);
      draw(state,1,plane,x0,height+.012f,z0,.77f*radius,opacity);

      // The crystal traces a tightening spiral and touches the plate at the release beat.
      float plunge = ease((t-.34f)/.23f);
      float angle = t*TURN*1.35f;
      float orbit = .19f*(1-plunge);
      if (t < .61f) draw(state,2,new Quaternionf(face).rotateZ(.27f*(1-plunge)),
         x0+orbit*cos(angle),y0+.48f-.32f*plunge,z0+orbit*sin(angle),.15f,opening*(1-ease((t-.52f)/.09f)));

      if (t > .54f) {
         float flight = Math.clamp((t-.54f)/.46f,0f,1f);
         for (int i=0; i<6; i++) {
            float a = TURN*i/6+(success ? .55f*flight : -.32f*flight);
            float r = .05f+(success ? .47f : .32f)*flight;
            float lift = success ? .09f+.44f*flight : .08f+.76f*flight*(1-flight)-.07f*flight;
            draw(state,success ? 3 : 4,new Quaternionf(face).rotateZ(a+flight*2),
               x0+r*cos(a),y0+lift,z0+r*sin(a),success ? .052f : .075f,1-ease(flight));
         }
      }
   }

   private void draw(QuadParticleRenderState state, int frame, Quaternionf rotation,
                     float x, float y, float z, float size, float opacity) {
      if (opacity <= .01f) return;
      setSprite(frames.get(frame,4));
      quadSize = size;
      alpha = opacity;
      extractRotatedQuad(state,rotation,x,y,z,0);
   }
   private static float ease(float t) {
      t = Math.clamp(t,0f,1f);
      return t*t*(3-2*t);
   }
   private static float sin(float v) { return (float)Math.sin(v); }
   private static float cos(float v) { return (float)Math.cos(v); }
}
