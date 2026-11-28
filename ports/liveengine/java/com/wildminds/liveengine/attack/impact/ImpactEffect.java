package com.wildminds.liveengine.attack.impact;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.phys.HitResult;
import com.wildminds.liveengine.attack.data.ImpactConfig;
import com.wildminds.liveengine.attack.entity.AttackProjectileEntity;
import com.wildminds.liveengine.attack.impact.builtin.ExplosionEffect;
import com.wildminds.liveengine.attack.impact.builtin.ExtinguishEffect;
import com.wildminds.liveengine.attack.impact.builtin.NoneEffect;
import com.wildminds.liveengine.attack.impact.builtin.SlideEffect;

public interface ImpactEffect {
   Map<String, ImpactEffect> REGISTRY = init();

   boolean apply(AttackProjectileEntity var1, HitResult var2, ImpactConfig var3);

   private static Map<String, ImpactEffect> init() {
      LinkedHashMap<String, ImpactEffect> m = new LinkedHashMap<>();
      m.put("explosion", new ExplosionEffect());
      m.put("extinguish", new ExtinguishEffect());
      m.put("slide", new SlideEffect());
      m.put("none", new NoneEffect());
      return m;
   }

   static ImpactEffect byType(String type) {
      return REGISTRY.get(type);
   }

   static void register(String type, ImpactEffect effect) {
      REGISTRY.put(type, effect);
   }
}
