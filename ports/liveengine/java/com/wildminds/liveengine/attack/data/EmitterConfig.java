package com.wildminds.liveengine.attack.data;

import com.mojang.serialization.Codec;
import com.wildminds.liveengine.attack.data.render.RenderConfig;

public sealed interface EmitterConfig permits ProjectileEmitter, VisualEmitter {
   Codec<EmitterConfig> CODEC = Codec.STRING.<EmitterConfig>dispatch("kind", EmitterConfig::kind, key -> {
      return (com.mojang.serialization.MapCodec<? extends EmitterConfig>) switch (key) {
         case "projectile" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(ProjectileEmitter.CODEC);
         case "visual" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(VisualEmitter.CODEC);
         default -> throw new IllegalArgumentException("Unknown emitter kind: " + key);
      };
   });

   String kind();

   EmissionConfig emission();

   EmitterSim sim();

   RenderConfig render();
}
