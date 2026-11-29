package com.wildminds.liveengine.render.cpu;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * An engine particle drawn by 26.2's particle renderer: it writes its quad the way it wrote it for the engine's GPU
 * particles (render/gpu, not ported) — where it was and is, its size and spin then and now, colour, uv, light, whether it
 * lies flat — and the quad is added, interpolated, to the frame's particle state, facing the camera unless flat.
 */
public abstract class CpuParticle extends SingleQuadParticle {
   private final Quad quad = new Quad();

   protected CpuParticle(ClientLevel level, double x, double y, double z) {
      super(level, x, y, z, null);
   }

   protected CpuParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
      super(level, x, y, z, xd, yd, zd, null);
   }

   /** Writes this frame's quad (or nothing). */
   protected abstract void write(Quad quad);

   @Override
   protected Layer getLayer() {
      return Layer.TRANSLUCENT;
   }

   @Override
   public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
      this.quad.begin(state, camera, partialTick, this.getLayer());
      this.write(this.quad);
   }

   /** One frame's quad, written in the engine's GPU-particle terms. */
   public static final class Quad {
      private QuadParticleRenderState state;
      private Camera camera;
      private float partialTick;
      private Layer layer;
      private double px, py, pz, x, y, z;
      private float size0, size1, spin0, spin1, r = 1, g = 1, b = 1, a = 1, u0, v0, u1 = 1, v1 = 1;
      private int lightU, lightV;
      private boolean flat;
      private float showFrom;

      void begin(QuadParticleRenderState state, Camera camera, float partialTick, Layer layer) {
         this.state = state;
         this.camera = camera;
         this.partialTick = partialTick;
         this.layer = layer;
         this.flat = false;
         this.showFrom = 0.0F;
      }

      public Quad move(double px, double py, double pz, double x, double y, double z) {
         this.px = px; this.py = py; this.pz = pz; this.x = x; this.y = y; this.z = z;
         return this;
      }

      public Quad size(float then, float now) {
         this.size0 = then; this.size1 = now;
         return this;
      }

      public Quad spin(float then, float now) {
         this.spin0 = then; this.spin1 = now;
         return this;
      }

      public Quad color(float r, float g, float b, float a) {
         this.r = r; this.g = g; this.b = b; this.a = a;
         return this;
      }

      public Quad uv(float u0, float v0, float u1, float v1) {
         this.u0 = u0; this.v0 = v0; this.u1 = u1; this.v1 = v1;
         return this;
      }

      public Quad light(int u, int v) {
         this.lightU = u; this.lightV = v;
         return this;
      }

      public Quad level(boolean flat) {
         this.flat = flat;
         return this;
      }

      public Quad showFrom(float fraction) {
         this.showFrom = fraction;
         return this;
      }

      public void emit() {
         this.put(false);
      }

      public void emitBack() {
         this.put(true);
      }

      private void put(boolean back) {
         if (this.state == null || this.partialTick < this.showFrom) {
            return;
         }
         Vec3 cam = this.camera.position();
         float t = this.partialTick;
         float cx = (float) (Mth.lerp(t, this.px, this.x) - cam.x());
         float cy = (float) (Mth.lerp(t, this.py, this.y) - cam.y());
         float cz = (float) (Mth.lerp(t, this.pz, this.z) - cam.z());
         Quaternionf rot = new Quaternionf();
         if (this.flat) {
            rot.rotateX(back ? Mth.HALF_PI : -Mth.HALF_PI);
         } else {
            rot.set(this.camera.rotation());
         }
         rot.rotateZ(Mth.lerp(t, this.spin0, this.spin1));
         float size = Mth.lerp(t, this.size0, this.size1);
         this.state.add(this.layer, cx, cy, cz, rot.x, rot.y, rot.z, rot.w, size, this.u0, this.u1, this.v0, this.v1, ARGB.colorFromFloat(this.a, this.r, this.g, this.b),
            this.lightV << 16 | this.lightU);
      }
   }
}
