package com.wildminds.liveengine.chassis.component.melee;

import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import com.wildminds.liveengine.chassis.component.ranged.IPrimaryAttackHandler;

public interface IMeleeAttackHandler extends IPrimaryAttackHandler {
   double meleeReach();

   boolean attack(@Nullable LivingEntity var1);

   default boolean shove(LivingEntity victim) {
      return false;
   }

   default boolean ready() {
      return true;
   }

   @Nullable
   LivingEntity committedVictim();
}
