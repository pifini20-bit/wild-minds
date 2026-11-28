package com.wildminds.liveengine.attack.data;

import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.Map;
import com.wildminds.liveengine.attack.data.impact.ExplosionImpact;
import com.wildminds.liveengine.attack.data.impact.ExtinguishImpact;
import com.wildminds.liveengine.attack.data.impact.NoneImpact;
import com.wildminds.liveengine.attack.data.impact.SlideImpact;

public interface ImpactConfig {
   Map<String, Codec<? extends ImpactConfig>> REGISTRY = init();
   Codec<ImpactConfig> CODEC = Codec.STRING.<ImpactConfig>dispatch("type", ImpactConfig::type, key -> {
      Codec<? extends ImpactConfig> c = REGISTRY.get(key);
      if (c == null) {
         throw new IllegalArgumentException("Unknown impact type: " + key);
      } else {
         return com.mojang.serialization.MapCodec.assumeMapUnsafe(c);
      }
   });

   String type();

   private static Map<String, Codec<? extends ImpactConfig>> init() {
      LinkedHashMap<String, Codec<? extends ImpactConfig>> m = new LinkedHashMap<>();
      m.put("explosion", ExplosionImpact.CODEC);
      m.put("extinguish", ExtinguishImpact.CODEC);
      m.put("slide", SlideImpact.CODEC);
      m.put("none", NoneImpact.CODEC);
      return m;
   }

   static void register(String type, Codec<? extends ImpactConfig> codec) {
      REGISTRY.put(type, codec);
   }
}
