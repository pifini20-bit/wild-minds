package com.wildminds.liveengine.render;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.body.BodyPlan;
import com.wildminds.liveengine.body.PartSpec;
import com.wildminds.liveengine.body.anim.data.PerEntityHeadMatrixExtractor;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FaunaMultipartComponent;
import com.wildminds.liveengine.util.PerfClock;

final class HitboxPass implements RigPass {
   private static final PerfClock.Section CLOCK_PARTS = PerfClock.client("parts.observe");

   @Override
   public String name() {
      return "hitbox";
   }

   @Override
   public void solve(RigFrame frame) {
      extractAndSyncMultipartHitboxes(frame);
   }

   private static void extractAndSyncMultipartHitboxes(RigFrame frame) {
      observeParts((FaunaBase)frame.body, frame.skeleton);
   }

   private static Bone standIn(Skeleton model, BodyPlan plan, String slot) {
      Bone bone = model.getBoneOrNull(slot);
      if (bone != null) {
         return bone;
      } else {
         for (String prefix : plan.prefixes()) {
            if (slot.startsWith(prefix)) {
               String name = slot.substring(prefix.length());

               for (List<String> chain : plan.chains().values()) {
                  int at = chain.indexOf(name);

                  for (int i = at - 1; at >= 0 && i >= 0; i--) {
                     Bone before = model.getBoneOrNull(prefix + chain.get(i));
                     if (before != null) {
                        return before;
                     }
                  }
               }
            }
         }

         return null;
      }
   }

   private static void observeParts(FaunaBase body, Skeleton model) {
      long clock = CLOCK_PARTS.start();

      try {
         observePartsTimed(body, model);
      } finally {
         CLOCK_PARTS.end(clock);
      }
   }

   private static void observePartsTimed(FaunaBase body, Skeleton model) {
      BonePalettes.update(body.getId(), model, FaunaProceduralAnimator.modelToWorld());
      if (body.level().isClientSide()) {
         FaunaMultipartComponent multipart = body.componentRegistry.get(FaunaMultipartComponent.class);
         if (multipart != null && body.isMultipartEntity()) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
               List<String> slots = multipart.plan().reportSlots();
               Vec3[] points = new Vec3[slots.size()];
               Vec3 centre = body.position().add(0.0, body.getBbHeight() * 0.5, 0.0);

               for (int i = 0; i < points.length; i++) {
                  String slot = slots.get(i);
                  if ("muzzle".equals(slot)) {
                     PerEntityHeadMatrixExtractor.HeadPositionData head = PerEntityHeadMatrixExtractor.getHeadPositionData(
                        body.getId(), body.level().getGameTime()
                     );
                     if (head != null && head.mouthOffset != null) {
                        points[i] = head.mouth(body);
                     } else {
                        List<PartSpec> heads = multipart.plan().heads();
                        Bone headBone = heads.isEmpty() ? null : model.getBoneOrNull(heads.get(0).bone());
                        if (headBone == null) {
                           points[i] = centre;
                        } else {
                           Vec3 world = BonePalettes.worldPosition(body.getId(), headBone.getName(), body.position());
                           if (world == null) {
                              return;
                           }

                           points[i] = world;
                        }
                     }
                  } else {
                     Bone bone = standIn(model, multipart.plan(), slot);
                     if (bone == null) {
                        points[i] = centre;
                     } else {
                        Vec3 world = BonePalettes.worldPosition(body.getId(), bone.getName(), body.position());
                        if (world == null) {
                           return;
                        }

                        points[i] = world;
                     }
                  }
               }

               multipart.observe(points, player.getId());
            }
         }
      }
   }
}
