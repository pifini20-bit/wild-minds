package com.wildminds.liveengine.body.anim;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.ExpressionEventClient;
import com.wildminds.liveengine.anim.clip.BoneMemory;
import com.wildminds.liveengine.anim.core.flow.Drive;
import com.wildminds.liveengine.anim.core.flow.DriveSpec;
import com.wildminds.liveengine.anim.core.molang.AnimQueries;
import com.wildminds.liveengine.anim.core.molang.SignalView;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.body.anim.binding.AnimationBindingLoader;
import com.wildminds.liveengine.body.anim.binding.StateSnapshot;
import com.wildminds.liveengine.body.state.FaunaStateContext;
import com.wildminds.liveengine.chassis.FaunaAnimator;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FaunaFlightRotationComponent;
import com.wildminds.liveengine.platform.Logs;

public final class DriveStage {
   private static final double MAX_STEP_TICKS = 4.0;
   private static final Map<Integer, DriveStage.Body> BODIES = new ConcurrentHashMap<>();
   private static final Logger LOG = Logs.get("DRIVELOG");

   private DriveStage() {
   }

   public static void forget(int entityId) {
      BODIES.remove(entityId);
   }

   public static void forgetAll() {
      BODIES.clear();
   }

   private static float pitchRate(FaunaBase body) {
      FaunaFlightRotationComponent rotation = body.componentRegistry.get(FaunaFlightRotationComponent.class);
      return rotation != null && body.inThreeDMedium() ? rotation.getRelRotPitch(1.0F) : 0.0F;
   }

   public static boolean drives(FaunaBase body) {
      return !body.animRig().drive().isEmpty();
   }

   private static Drive of(FaunaBase body) {
      DriveStage.Body b = BODIES.get(body.getId());
      return b == null ? null : b.drive;
   }

   public static double weight(FaunaBase body, String name) {
      Drive d = of(body);
      return d == null ? 0.0 : d.weight(name);
   }

   public static boolean stepsAllowed(FaunaBase body) {
      Drive d = of(body);
      return d != null && d.stepsAllowed();
   }

   public static boolean stepsMoving(FaunaBase body) {
      Drive d = of(body);
      return d != null && d.stepsMoving();
   }

   public static Map<String, Double> gaitWeights(FaunaBase body) {
      Drive d = of(body);
      return d == null ? Map.of() : d.gaitWeights();
   }

   public static boolean clipSteps(FaunaBase body) {
      Drive d = of(body);
      return d != null && d.clipSteps();
   }

   public static Set<String> limbsOff(FaunaBase body) {
      Drive d = of(body);
      return d == null ? Set.of() : d.limbsOff();
   }

   public static Drive.Base base(final BoneMemory memory) {
      return new Drive.Base() {
         @Override
         public void rotation(int bone, float x, float y, float z) {
            memory.wrote(bone, 0, x, y, z);
         }

         @Override
         public void position(int bone, float x, float y, float z) {
            memory.wrote(bone, 1, x, y, z);
         }

         @Override
         public void scale(int bone, float x, float y, float z) {
            memory.wrote(bone, 2, x, y, z);
         }
      };
   }

   public static void apply(FaunaBase body, FaunaAnimator<?> animator, Skeleton skeleton, BoneMemory memory, float partialTick) {
      DriveSpec spec = body.animRig().drive();
      if (!spec.isEmpty() && skeleton != null && memory != null) {
         DriveStage.Body b = BODIES.computeIfAbsent(body.getId(), id -> new DriveStage.Body());
         double now = body.tickCount + partialTick;
         double dt = Double.isNaN(b.time) ? 0.0 : Mth.clamp(now - b.time, 0.0, 4.0);
         b.time = now;
         String prefix = AnimationBindingLoader.get(body.animBindingKey()).speciesPrefix();
         if (b.drive == null || b.drive.spec() != spec || b.animator != animator || b.generation != animator.generation()) {
            b.animator = animator;
            b.generation = animator.generation();
            b.drive = new Drive(
               spec,
               prefix,
               name -> animator.clipFor(body, name),
               body.getRandom()::nextInt,
               event -> ExpressionEventClient.fireLocal(body, body.getId(), event, body.level().getGameTime()),
               woke -> LOG.debug(
                  "[DRIVELOG] {} t={} woke {} transport={} onGround={} speed={} vy={} pitch={} throttle={} pitchRate={}",
                  new Object[]{
                     body.getName().getString(),
                     body.tickCount,
                     woke,
                     body.getTransportMode(),
                     body.onGround(),
                     String.format(Locale.ROOT, "%.3f", (double)body.getHorizontalSpeed()),
                     String.format(Locale.ROOT, "%.3f", body.getDeltaMovement().y),
                     String.format(Locale.ROOT, "%.1f", body.getStateContext().getCalculatedPitch()),
                     String.format(Locale.ROOT, "%.2f", body.getThrottleLevel()),
                     String.format(Locale.ROOT, "%.2f", pitchRate(body))
                  }
               )
            );
         }

         FaunaStateContext context = body.getStateContext();
         StateSnapshot snapshot = context != null && context.getBindingResolver() != null ? context.getBindingResolver().snapshot() : null;
         SignalView previous = AnimQueries.bound();
         if (snapshot != null) {
            AnimQueries.bind(snapshot);
         }

         try {
            b.drive.apply(dt, animator.animTime() / 20.0, skeleton, base(memory));
         } finally {
            if (snapshot != null) {
               AnimQueries.bind(previous);
            }
         }
      }
   }

   private static final class Body {
      double time = Double.NaN;
      Drive drive;
      FaunaAnimator<?> animator;
      int generation;
   }
}
