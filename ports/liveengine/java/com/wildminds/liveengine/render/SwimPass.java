package com.wildminds.liveengine.render;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.limb.LimbDef;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.anim.rig.SwimSpec;
import com.wildminds.liveengine.anim.rig.SwimStage;
import com.wildminds.liveengine.body.anim.binding.AnimationBindingLoader;
import com.wildminds.liveengine.body.locomotion.WaterDepth;
import com.wildminds.liveengine.body.locomotion.WaterEngine;
import com.wildminds.liveengine.body.stats.FaunaStatSheet;
import com.wildminds.liveengine.chassis.FaunaBase;

final class SwimPass implements RigPass {
   private static final Map<Integer, SwimStage.Stroke> STROKES = new ConcurrentHashMap<>();

   static void forget(int entityId) {
      STROKES.remove(entityId);
   }

   @Override
   public String name() {
      return "swim";
   }

   @Override
   public void solve(RigFrame frame) {
      SwimSpec swim = frame.spec.swim();
      if (!swim.isEmpty() && frame.body instanceof FaunaBase body) {
         SwimStage.Stroke var6 = STROKES.computeIfAbsent(body.getId(), id -> new SwimStage.Stroke());
         Vec3 at = frame.drawnPosition;
         SwimStage.solve(
            new SwimPass.Swimmer(body),
            var6,
            swim,
            new SwimStage.Frame(
               frame.skeleton,
               frame.write,
               frame.spec.chains(),
               frame.spec.prefixes(),
               frame.spec.chain("root"),
               frame.modelToWorld,
               new com.wildminds.liveengine.anim.core.math.Vec3(at.x(), at.y, at.z()),
               frame.spec,
               frame.partialTick
            )
         );
      }
   }

   private record Swimmer(FaunaBase body) implements SwimStage.Body {
      @Override
      public int tick() {
         return this.body.tickCount;
      }

      @Override
      public boolean aquatic() {
         return this.body.isAquatic();
      }

      @Override
      public double speedShare() {
         FaunaStatSheet stats = this.body.getStatSheet();
         double top = stats == null ? 1.0 : Math.max(0.001, (double)WaterEngine.topSpeed(this.body, stats));
         double dx = this.body.getX() - this.body.xo;
         double dy = this.body.getY() - this.body.yo;
         double dz = this.body.getZ() - this.body.zo;
         return Math.sqrt(dx * dx + dy * dy + dz * dz) / top;
      }

      @Override
      public float turn() {
         return Mth.wrapDegrees(this.body.getYRot() - this.body.yRotO);
      }

      @Override
      public double under() {
         return WaterDepth.depth(this.body) - this.body.getBbHeight();
      }

      @Override
      public boolean clips() {
         return this.body.getAnimatorOrNull() != null;
      }

      @Override
      public Clip clip(String name) {
         String prefix = AnimationBindingLoader.get(this.body.animBindingKey()).speciesPrefix();
         return this.body.getAnimatorOrNull().clipFor(this.body, prefix + name);
      }

      @Override
      public List<LimbDef> limbs() {
         return this.body.animSteps().limbs;
      }

      @Override
      public double surface(double x, double y, double z, int reach) {
         return WaterDepth.surface(this.body.level(), x, y, z, reach);
      }
   }
}
