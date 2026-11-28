package com.wildminds.liveengine.anim.event;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.anim.api.AnimatedBody;
import com.wildminds.liveengine.platform.registry.Regs;

public final class ExpressionPlayer {
   private ExpressionPlayer() {
   }

   public static void play(AnimatedBody body, EventRow row) {
      String clip = row.resolveClip(body.animClipPrefix());
      if (clip != null && body.hasClip(clip)) {
         body.playClip(row.layer(), clip);
      }

      Level level = body.animLevel();
      Vec3 at = body.animPosition();
      if (row.sound() != null) {
         body.playVoice(row.sound());
      }

      if (row.wash() > 0) {
         body.animWash(row.wash());
      }

      if (row.particle() != null) {
         ParticleOptions particle = particleOf(row.particle());
         if (particle != null) {
            boolean placed = false;

            for (String bone : row.bones()) {
               Vec3 spot = body.animBoneSpot(bone);
               if (spot != null) {
                  puff(level, particle, row, spot);
                  placed = true;
               }
            }

            if (!placed) {
               puff(level, particle, row, at);
            }
         }
      }
   }

   private static void puff(Level level, ParticleOptions particle, EventRow row, Vec3 at) {
      double spread = row.particleSpread();

      for (int i = 0; i < row.particleCount(); i++) {
         level.addParticle(
            particle,
            at.x() + (level.getRandom().nextDouble() - 0.5) * spread * 2.0,
            at.y + level.getRandom().nextDouble() * spread * 2.0,
            at.z() + (level.getRandom().nextDouble() - 0.5) * spread * 2.0,
            0.0,
            row.particleRise(),
            0.0
         );
      }
   }

   public static ParticleOptions particleOf(String id) {
      return Regs.particleType(Identifier.tryParse(id)) instanceof ParticleOptions options ? options : null;
   }
}
