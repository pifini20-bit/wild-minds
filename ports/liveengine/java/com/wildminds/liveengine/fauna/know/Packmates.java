package com.wildminds.liveengine.fauna.know;

import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.RelationType;

public final class Packmates {
   private Packmates() {
   }

   @Nullable
   public static Vec3 centroid(Iterable<Representation> known, Function<Representation, Vec3> estimate, Predicate<UUID> exempt) {
      Vec3 sum = Vec3.ZERO;
      int count = 0;

      for (Representation rep : known) {
         if (rep.relation().type() == RelationType.PACK && !exempt.test(rep.id())) {
            sum = sum.add(estimate.apply(rep));
            count++;
         }
      }

      return count == 0 ? null : sum.scale(1.0 / count);
   }
}
