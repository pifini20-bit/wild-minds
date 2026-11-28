package com.wildminds.liveengine.interop;

import java.util.function.Function;
import net.minecraft.world.entity.LivingEntity;
import com.wildminds.liveengine.ride.render.RiderAnimator;
import com.wildminds.liveengine.ride.touch.TouchEase;

public final class ForeignModels {
   private static boolean looked;

   private ForeignModels() {
   }

   public static void look() {
      if (!looked) {
         looked = true;

         try {
            Class<?> api = Class.forName("traben.entity_model_features.EMFAnimationApi");
            Function<Object, Boolean> posedHere = subject -> subject instanceof LivingEntity entity
               && (RiderAnimator.poses(entity) || TouchEase.weight(entity.getUUID()) > 0.0F);
            api.getMethod("registerPauseCondition", Function.class).invoke(null, posedHere);
         } catch (LinkageError | ReflectiveOperationException var2) {
         }
      }
   }
}
