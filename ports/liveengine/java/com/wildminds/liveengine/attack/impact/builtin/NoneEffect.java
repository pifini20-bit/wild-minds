package com.wildminds.liveengine.attack.impact.builtin;

import net.minecraft.world.phys.HitResult;
import com.wildminds.liveengine.attack.data.ImpactConfig;
import com.wildminds.liveengine.attack.entity.AttackProjectileEntity;
import com.wildminds.liveengine.attack.impact.ImpactEffect;

public class NoneEffect implements ImpactEffect {
   @Override
   public boolean apply(AttackProjectileEntity projectile, HitResult hit, ImpactConfig config) {
      projectile.discard();
      return true;
   }
}
