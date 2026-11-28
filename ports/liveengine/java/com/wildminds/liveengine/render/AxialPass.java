package com.wildminds.liveengine.render;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;
import com.wildminds.liveengine.anim.core.axial.stage.AxialBody;
import com.wildminds.liveengine.anim.core.axial.stage.AxialBranches;
import com.wildminds.liveengine.anim.core.axial.stage.AxialStage;
import com.wildminds.liveengine.anim.core.axial.stage.ChainForce;
import com.wildminds.liveengine.anim.core.axial.stage.ChainStatus;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.anim.rig.RigSpec;
import com.wildminds.liveengine.body.BodyPlan;
import com.wildminds.liveengine.chassis.FaunaBase;

final class AxialPass implements RigPass {
   private static final Map<Integer, AxialPass.Entry> BODIES = new ConcurrentHashMap<>();

   static void forget(int entityId) {
      BODIES.remove(entityId);
      ChainWatch.forget(entityId);
   }

   static void forgetAll() {
      BODIES.clear();
   }

   static Map<String, ChainStatus> snapshot(int entityId) {
      AxialPass.Entry e = BODIES.get(entityId);
      return (Map<String, ChainStatus>)(e == null ? new LinkedHashMap<>() : e.st.status());
   }

   @Override
   public String name() {
      return "axial";
   }

   @Override
   public void solve(RigFrame frame) {
      Entity self = frame.body.animEntity();
      if (self != null && frame.skeleton != null) {
         FaunaBase body = self instanceof FaunaBase fauna ? fauna : null;
         BodyPlan plan = body == null ? null : body.bodyPlan();
         AxialPass.Entry e = BODIES.computeIfAbsent(self.getId(), id -> new AxialPass.Entry());
         AxialGame host = e.host.bind(frame, self, body, plan);
         if (e.skeleton != frame.skeleton || e.spec != frame.spec || e.plan != plan) {
            RigSpec spec = frame.spec;
            e.skeleton = frame.skeleton;
            e.spec = spec;
            e.plan = plan;
            AxialBranches.resolve(
               e.st,
               frame.skeleton,
               spec.axial(),
               name -> plan == null ? spec.chain(name) : plan.chain(name),
               plan == null ? spec.prefixes() : plan.prefixes(),
               spec.prefixes(),
               RigGeometry::farEnd,
               host::blocks
            );
         }

         RigLod.Rung rung = RigLod.of(self);
         ChainForce force = ChainForceSwitch.get();
         boolean chains = rung.chainActive() && force != ChainForce.OFF && !frame.spec.axial().chains().isEmpty();
         List<String> roots = frame.spec.chain("root");
         AxialStage.solve(
            host,
            e.st,
            frame.skeleton,
            frame.write,
            frame.spec.axial(),
            frame.partialTick,
            frame.modelToWorld,
            AxialGame.fromGame(frame.drawnPosition),
            roots.isEmpty() ? null : roots.get(0),
            chains,
            force,
            RigLod.due(self.tickCount, rung.chainCadence(), self.getId()),
            2 * RigLod.Rung.QUARTER.chainCadence()
         );
      }
   }

   private static final class Entry {
      final AxialBody st = new AxialBody();
      final AxialGame host = new AxialGame();
      Skeleton skeleton;
      RigSpec spec;
      BodyPlan plan;
   }
}
