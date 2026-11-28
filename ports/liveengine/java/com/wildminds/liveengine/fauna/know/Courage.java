package com.wildminds.liveengine.fauna.know;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.RelationType;
import com.wildminds.liveengine.fauna.identity.Temper;
import com.wildminds.liveengine.fauna.identity.Trait;

public final class Courage {
   private Courage() {
   }

   public static float of(float bravery, float sympathy, int kin) {
      return bravery + (1.0F - bravery) * lift(sympathy, kin);
   }

   public static float withBond(float bravery, float bond) {
      return bravery + (1.0F - bravery) * KnowTuning.COURAGE_LIFT.f() * Mth.clamp(bond, 0.0F, 1.0F);
   }

   public static float lift(float sympathy, int kin) {
      return kin <= 0 ? 0.0F : KnowTuning.COURAGE_LIFT.f() * sympathy * kin / (kin + KnowTuning.COURAGE_HALF_KIN.f());
   }

   public static float calm(float lift) {
      return 1.0F + KnowTuning.COURAGE_CALM.f() * Math.max(0.0F, lift);
   }

   public static float of(Temper temper, Iterable<Representation> known, Vec3 at) {
      return of(temper.get(Trait.BRAVERY), temper.get(Trait.SYMPATHY), kinNear(known, at));
   }

   public static int kinNear(Iterable<Representation> known, Vec3 at) {
      double range = 256.0;
      int kin = 0;

      for (Representation rep : known) {
         if (rep.relation().type() == RelationType.PACK && !rep.isPlayer() && rep.visible() && rep.lastKnownPos().distanceToSqr(at) <= range) {
            kin++;
         }
      }

      return kin;
   }
}
