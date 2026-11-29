package com.wildminds.liveengine.render.cpu;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import com.wildminds.liveengine.compat.ClientFrame;

/** A sprite particle of the engine (render/gpu's CpuSheetParticle on the CPU). */
public abstract class CpuSheetParticle extends CpuParticle {
   protected CpuSheetParticle(ClientLevel level, double x, double y, double z) {
      super(level, x, y, z);
      this.quadSize = 0.1F * (this.random.nextFloat() * 0.5F + 0.5F) * 2.0F;
   }

   protected CpuSheetParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
      super(level, x, y, z, xd, yd, zd);
      this.quadSize = 0.1F * (this.random.nextFloat() * 0.5F + 0.5F) * 2.0F;
   }

   public void pickSprite(SpriteSet sprites) {
      this.setSprite(sprites.get(this.random));
   }

   @Override
   protected void write(CpuParticle.Quad quad) {
      if (this.sprite != null) {
         int light = this.getLightCoords(1.0F);
         quad.move(this.xo, this.yo, this.zo, this.x, this.y, this.z)
            .size(this.getQuadSize(0.0F), this.getQuadSize(1.0F))
            .spin(ClientFrame.billboardRoll(this.oRoll), ClientFrame.billboardRoll(this.roll))
            .color(this.rCol, this.gCol, this.bCol, this.alpha)
            .uv(this.sprite.getU1(), this.sprite.getV0(), this.sprite.getU0(), this.sprite.getV1())
            .light(light & 65535, light >> 16 & 65535)
            .emit();
      }
   }
}
